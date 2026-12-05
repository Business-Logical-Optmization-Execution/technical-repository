package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.portalblox.entity.MovimentacaoEstoque;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.DadosInvalidosException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.repository.MovimentacaoEstoqueRepository;
import com.portalblox.service.movimentacao.SaldoInicial;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class MovimentacaoEstoqueServiceTest {

	@Mock
	private MovimentacaoEstoqueRepository repositorio;

	@InjectMocks
	private MovimentacaoEstoqueService service;

	@Test
	void saldoInicialRegistraAntesZeroEDepoisIgualAQuantidade() {
		given(repositorio.saveAndFlush(any())).willAnswer(invocacao -> invocacao.getArgument(0));

		service.registrarSaldoInicial(saldoInicial(70));

		MovimentacaoEstoque gravada = capturarGravada();
		assertEquals(TipoMovimentacao.SALDO_INICIAL, gravada.getTipo());
		assertEquals(0, gravada.getQuantidadeAntes());
		assertEquals(70, gravada.getQuantidadeDepois());
		assertEquals(70, gravada.getVariacao());
		assertEquals(70, gravada.getQuantidade());
	}

	@Test
	void saldoInicialNaoTemMotivoETemObservacaoFixa() {
		given(repositorio.saveAndFlush(any())).willAnswer(invocacao -> invocacao.getArgument(0));

		service.registrarSaldoInicial(saldoInicial(70));

		MovimentacaoEstoque gravada = capturarGravada();
		assertNull(gravada.getMotivo());
		assertEquals("Saldo inicial no cadastro do produto.", gravada.getObservacao());
	}

	@Test
	void saldoInicialCopiaProdutoEGuardaOIdDoLancamento() {
		given(repositorio.saveAndFlush(any())).willAnswer(invocacao -> invocacao.getArgument(0));

		service.registrarSaldoInicial(saldoInicial(70));

		MovimentacaoEstoque gravada = capturarGravada();
		assertEquals(6423817762L, gravada.getProdutoId());
		assertEquals("000402", gravada.getProdutoSku());
		assertEquals("Nível de Alumínio 60 cm", gravada.getProdutoNome());
		assertEquals(9011L, gravada.getBlingLancamentoId());
	}

	@Test
	void saldoInicialSemQuantidadeERecusado() {
		ValidacaoException excecao = assertThrows(ValidacaoException.class,
				() -> service.registrarSaldoInicial(saldoInicial(null)));

		assertEquals("Informe uma quantidade inicial maior que zero.", excecao.getErros().get("quantidade"));
		verify(repositorio, never()).saveAndFlush(any());
	}

	@ParameterizedTest
	@ValueSource(ints = {0, -1})
	void saldoInicialComQuantidadeNaoPositivaERecusado(int quantidade) {
		assertThrows(ValidacaoException.class,
				() -> service.registrarSaldoInicial(saldoInicial(quantidade)));

		verify(repositorio, never()).saveAndFlush(any());
	}

	@Test
	void violacaoDeIntegridadeViraDadosInvalidos() {
		given(repositorio.saveAndFlush(any())).willThrow(new DataIntegrityViolationException("falha"));

		assertThrows(DadosInvalidosException.class,
				() -> service.registrarSaldoInicial(saldoInicial(70)));
	}

	private MovimentacaoEstoque capturarGravada() {
		ArgumentCaptor<MovimentacaoEstoque> captor = ArgumentCaptor.forClass(MovimentacaoEstoque.class);
		verify(repositorio).saveAndFlush(captor.capture());
		return captor.getValue();
	}

	private SaldoInicial saldoInicial(Integer quantidade) {
		Usuario usuario = new Usuario();
		usuario.setId(3);
		usuario.setNome("Ronaldo");
		return new SaldoInicial(
				new ProdutoCopia(6423817762L, "000402", "Nível de Alumínio 60 cm"),
				usuario, quantidade, 9011L);
	}

}
