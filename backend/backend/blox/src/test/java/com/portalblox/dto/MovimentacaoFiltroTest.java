package com.portalblox.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.exception.ValidacaoException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MovimentacaoFiltroTest {

	@Test
	void aceitaOIdGrandeDoBling() {
		MovimentacaoFiltro filtro = MovimentacaoFiltro.validar(consulta("6423817753", null, null, null, null, null));

		assertEquals(6423817753L, filtro.produtoId());
	}

	@Test
	void semParametrosNaoFiltra() {
		MovimentacaoFiltro filtro = MovimentacaoFiltro.validar(consulta(null, null, null, null, null, null));

		assertNull(filtro.produtoId());
		assertNull(filtro.usuarioId());
		assertNull(filtro.tipo());
		assertNull(filtro.de());
		assertNull(filtro.ate());
		assertNull(filtro.limite());
	}

	@Test
	void converteTodosOsParametros() {
		MovimentacaoFiltro filtro = MovimentacaoFiltro.validar(
				consulta("7", "3", "entrada", "2026-10-01", "2026-10-31", "10"));

		assertEquals(7L, filtro.produtoId());
		assertEquals(3, filtro.usuarioId());
		assertEquals(TipoMovimentacao.ENTRADA, filtro.tipo());
		assertEquals(LocalDate.of(2026, 10, 1), filtro.de());
		assertEquals(LocalDate.of(2026, 10, 31), filtro.ate());
		assertEquals(10, filtro.limite());
	}

	@Test
	void recusaProdutoIdNaoNumericoComErroNoCampo() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar(consulta("abc", null, null, null, null, null)));

		assertEquals("Use um identificador numérico.", erro.getErros().get("produtoId"));
	}

	@Test
	void recusaValorMaiorQueLongMaxValueComErroNoCampo() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar(consulta("9223372036854775808", null, null, null, null, null)));

		assertTrue(erro.getErros().containsKey("produtoId"));
	}

	@Test
	void recusaProdutoIdZero() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar(consulta("0", null, null, null, null, null)));

		assertTrue(erro.getErros().containsKey("produtoId"));
	}

	@Test
	void recusaUsuarioNaoNumericoComAMensagemDeIdentificador() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar(consulta(null, "x", null, null, null, null)));

		assertEquals("Use um identificador numérico.", erro.getErros().get("usuarioId"));
	}

	@Test
	void recusaLimiteZeroComAMensagemDeInteiro() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar(consulta(null, null, null, null, null, "0")));

		assertEquals("Use um inteiro maior que zero.", erro.getErros().get("limite"));
	}

	@Test
	void recusaTipoForaDosFiltros() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar(consulta(null, null, "DEVOLUCAO", null, null, null)));

		assertEquals("Use SALDO_INICIAL, ENTRADA, SAIDA ou AJUSTE.", erro.getErros().get("tipo"));
	}

	@Test
	void recusaDataEmOutroFormatoComAMensagemDeData() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar(consulta(null, null, null, "31/10/2026", null, null)));

		assertEquals("Use uma data no formato AAAA-MM-DD.", erro.getErros().get("de"));
	}

	@Test
	void variosParametrosInvalidosSaemJuntosNumaSoResposta() {
		ValidacaoException erro = assertThrows(ValidacaoException.class,
				() -> MovimentacaoFiltro.validar(consulta("abc", "x", "NADA", "ontem", "amanhã", "-1")));

		assertEquals("Confira os filtros informados.", erro.getMessage());
		assertEquals(6, erro.getErros().size());
		assertTrue(erro.getErros().containsKey("produtoId"));
		assertTrue(erro.getErros().containsKey("usuarioId"));
		assertTrue(erro.getErros().containsKey("limite"));
		assertTrue(erro.getErros().containsKey("tipo"));
		assertTrue(erro.getErros().containsKey("de"));
		assertTrue(erro.getErros().containsKey("ate"));
	}

	private static MovimentacaoConsulta consulta(String produtoId, String usuarioId, String tipo,
			String de, String ate, String limite) {
		return new MovimentacaoConsulta(produtoId, usuarioId, tipo, de, ate, limite);
	}

}
