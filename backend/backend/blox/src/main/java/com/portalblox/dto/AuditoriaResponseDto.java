package com.portalblox.dto;

import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditoria;
import java.time.LocalDateTime;

/** Entrada de auditoria no formato do Apendice A.11. */
public record AuditoriaResponseDto(
		Integer id,
		AcaoAuditoria acao,
		LocalDateTime dataHora,
		Autor usuario,
		Alvo alvo,
		String detalhe) {

	public record Autor(Integer id, String nome) {
	}

	public record Alvo(AlvoAuditoria tipo, Long id, String descricao) {
	}

}
