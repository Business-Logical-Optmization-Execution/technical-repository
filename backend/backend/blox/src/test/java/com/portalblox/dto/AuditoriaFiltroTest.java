package com.portalblox.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.exception.ValidacaoException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AuditoriaFiltroTest {

	@Test
	void semParametrosUsaOLimitePadrao() {
		AuditoriaFiltro filtro = AuditoriaFiltro.validar(consulta(null, null, null, null, null));

		assertNull(filtro.usuarioId());
		assertNull(filtro.acao());
		assertNull(filtro.de());
		assertNull(filtro.ate());
		assertEquals(25, filtro.limite());
	}

	@Test
	void converteTodosOsParametros() {
		AuditoriaFiltro filtro = AuditoriaFiltro.validar(
				consulta("1", "usuario_desativado", "2026-12-01", "2026-12-05", "100"));

		assertEquals(1, filtro.usuarioId());
		assertEquals(AcaoAuditoria.USUARIO_DESATIVADO, filtro.acao());
		assertEquals(LocalDate.of(2026, 12, 1), filtro.de());
		assertEquals(LocalDate.of(2026, 12, 5), filtro.ate());
		assertEquals(100, filtro.limite());
	}

	@Test
	void recusaAcaoDesconhecida() {
		ValidacaoException erro = recusa(consulta(null, "PRODUTO_APAGADO", null, null, null));

		assertTrue(erro.getErros().get("acao").startsWith("Use PRODUTO_CRIADO"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"0", "101", "abc", "99999999999999999999"})
	void recusaLimiteForaDe1A100(String limite) {
		ValidacaoException erro = recusa(consulta(null, null, null, null, limite));

		assertEquals("Use um inteiro de 1 a 100.", erro.getErros().get("limite"));
	}

	@Test
	void variosParametrosInvalidosSaemJuntos() {
		ValidacaoException erro = recusa(consulta("x", null, "ontem", null, "0"));

		assertEquals(3, erro.getErros().size());
		assertTrue(erro.getErros().containsKey("usuarioId"));
		assertTrue(erro.getErros().containsKey("de"));
		assertTrue(erro.getErros().containsKey("limite"));
	}

	private static ValidacaoException recusa(AuditoriaConsulta consulta) {
		return assertThrows(ValidacaoException.class, () -> AuditoriaFiltro.validar(consulta));
	}

	private static AuditoriaConsulta consulta(String usuarioId, String acao, String de, String ate, String limite) {
		return new AuditoriaConsulta(usuarioId, acao, de, ate, limite);
	}

}
