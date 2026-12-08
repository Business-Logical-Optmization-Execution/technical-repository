package com.portalblox.service.movimentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class TravaMovimentacaoTest {

	private final TravaMovimentacao trava = new TravaMovimentacao();

	@Test
	void mesmaChaveExecutaUmDeCadaVez() throws Exception {
		ChaveTrava chave = new ChaveTrava(1L, 6423817762L);
		AtomicInteger ativos = new AtomicInteger();
		AtomicInteger maximoSimultaneo = new AtomicInteger();
		ExecutorService pool = Executors.newFixedThreadPool(4);
		try {
			List<Future<Integer>> futuros = new ArrayList<>();
			for (int i = 0; i < 4; i++) {
				futuros.add(pool.submit(() -> trava.executar(chave, () -> {
					maximoSimultaneo.accumulateAndGet(ativos.incrementAndGet(), Math::max);
					pausa(30);
					ativos.decrementAndGet();
					return 1;
				})));
			}
			for (Future<Integer> futuro : futuros) {
				futuro.get(10, TimeUnit.SECONDS);
			}
		} finally {
			pool.shutdownNow();
		}

		assertEquals(1, maximoSimultaneo.get());
	}

	@Test
	void chavesDiferentesNaoSeBloqueiam() throws Exception {
		CountDownLatch segundaEntrou = new CountDownLatch(1);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			Future<Boolean> primeira = pool.submit(() -> trava.executar(
					new ChaveTrava(1L, 6423817762L), () -> aguardar(segundaEntrou)));
			Future<Boolean> segunda = pool.submit(() -> trava.executar(
					new ChaveTrava(1L, 6423817753L), () -> {
						segundaEntrou.countDown();
						return true;
					}));

			assertTrue(segunda.get(10, TimeUnit.SECONDS));
			assertTrue(primeira.get(10, TimeUnit.SECONDS));
		} finally {
			pool.shutdownNow();
		}
	}

	@Test
	void excecaoNaOperacaoLiberaATrava() {
		ChaveTrava chave = new ChaveTrava(1L, 6423817762L);

		assertThrows(IllegalStateException.class, () -> trava.executar(chave, () -> {
			throw new IllegalStateException("falha no Bling");
		}));

		assertEquals(1, trava.executar(chave, () -> 1));
	}

	private static boolean aguardar(CountDownLatch latch) {
		try {
			return latch.await(5, TimeUnit.SECONDS);
		} catch (InterruptedException excecao) {
			Thread.currentThread().interrupt();
			return false;
		}
	}

	private static void pausa(long milissegundos) {
		try {
			Thread.sleep(milissegundos);
		} catch (InterruptedException excecao) {
			Thread.currentThread().interrupt();
		}
	}

}
