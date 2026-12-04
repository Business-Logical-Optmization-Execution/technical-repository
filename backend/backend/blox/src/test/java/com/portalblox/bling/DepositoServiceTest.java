package com.portalblox.bling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.portalblox.exception.DepositoPadraoNaoConfiguradoException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DepositoServiceTest {

	@Mock
	private BlingClient blingClient;

	@InjectMocks
	private DepositoService depositoService;

	@Test
	void escolheODepositoComPadraoVerdadeiro() {
		given(blingClient.listarDepositos(1)).willReturn(List.of(
				new BlingDeposito(1L, "Depósito Geral", 1, true, false),
				new BlingDeposito(2L, "Depósito Loja 2", 1, false, false)));

		BlingDeposito padrao = depositoService.depositoPadrao();

		assertEquals(1L, padrao.id());
		assertEquals("Depósito Geral", padrao.descricao());
	}

	@Test
	void consultaOBlingUmaVezSoNasChamadasSeguintes() {
		given(blingClient.listarDepositos(1)).willReturn(List.of(
				new BlingDeposito(1L, "Depósito Geral", 1, true, false)));

		depositoService.depositoPadrao();
		depositoService.depositoPadrao();

		verify(blingClient, times(1)).listarDepositos(1);
	}

	@Test
	void lancaErroQuandoNaoHaDepositoPadrao() {
		given(blingClient.listarDepositos(1)).willReturn(List.of(
				new BlingDeposito(1L, "Depósito Geral", 1, false, false),
				new BlingDeposito(2L, "Depósito Loja 2", 1, false, false)));

		DepositoPadraoNaoConfiguradoException excecao = assertThrows(
				DepositoPadraoNaoConfiguradoException.class, () -> depositoService.depositoPadrao());

		assertEquals("Nenhum depósito padrão configurado no Bling.", excecao.getMessage());
	}

	@Test
	void atualizacaoBemSucedidaSubstituiOValorGuardado() {
		given(blingClient.listarDepositos(1))
				.willReturn(List.of(new BlingDeposito(1L, "Depósito Geral", 1, true, false)))
				.willReturn(List.of(new BlingDeposito(2L, "Depósito Loja 2", 1, true, false)));

		BlingDeposito inicial = depositoService.depositoPadrao();
		BlingDeposito atualizado = depositoService.atualizarDepositoPadrao();

		assertEquals(1L, inicial.id());
		assertEquals(2L, atualizado.id());
		assertEquals(2L, depositoService.depositoPadrao().id());
		verify(blingClient, times(2)).listarDepositos(1);
	}

	@Test
	void indisponibilidadeNaoEUsadaComoFallbackDoValorGuardado() {
		given(blingClient.listarDepositos(1))
				.willReturn(List.of(new BlingDeposito(1L, "Depósito Geral", 1, true, false)))
				.willThrow(new BlingException(BlingException.Tipo.INDISPONIVEL,
						"Não foi possível falar com o Bling. Tente de novo."));

		depositoService.depositoPadrao();

		BlingException excecao = assertThrows(BlingException.class,
				() -> depositoService.atualizarDepositoPadrao());

		assertEquals(BlingException.Tipo.INDISPONIVEL, excecao.getTipo());
		verify(blingClient, times(2)).listarDepositos(1);
	}

}
