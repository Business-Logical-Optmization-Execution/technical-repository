package com.portalblox.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portalblox.exception.ValidacaoException;
import org.junit.jupiter.api.Test;

class MovimentacaoFiltroTest {

	@Test
	void aceitaOIdGrandeDoBling() {
		MovimentacaoFiltro filtro = MovimentacaoFiltro.validar("6423817753", null, null, null, null, null);

		assertEquals(6423817753L, filtro.getProdutoId());
	}

	@Test
	void semProdutoIdNaoFiltraPorProduto() {
		MovimentacaoFiltro filtro = MovimentacaoFiltro.validar(null, null, null, null, null, null);

		assertNull(filtro.getProdutoId());
	}

	@Test
	void recusaProdutoIdNaoNumericoComErroNoCampo() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar("abc", null, null, null, null, null));

		assertTrue(erro.getErros().containsKey("produtoId"));
	}

	@Test
	void recusaValorMaiorQueLongMaxValueComErroNoCampo() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar("9223372036854775808", null, null, null, null, null));

		assertTrue(erro.getErros().containsKey("produtoId"));
	}

	@Test
	void recusaProdutoIdZero() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar("0", null, null, null, null, null));

		assertTrue(erro.getErros().containsKey("produtoId"));
	}

}
