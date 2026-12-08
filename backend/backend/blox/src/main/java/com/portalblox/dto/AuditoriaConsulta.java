package com.portalblox.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Parametros de GET /auditoria. Chegam como texto para que a validacao reuna todos os erros.
 */
public record AuditoriaConsulta(
		@Schema(description = "Filtra pelo usuário autor", example = "1")
		String usuarioId,
		@Schema(description = "Filtra pela ação", example = "USUARIO_DESATIVADO")
		String acao,
		@Schema(description = "Data inicial inclusiva (AAAA-MM-DD)", example = "2026-12-01")
		String de,
		@Schema(description = "Data final inclusiva (AAAA-MM-DD)", example = "2026-12-05")
		String ate,
		@Schema(description = "Máximo de itens, de 1 a 100 (padrão 25)", example = "25")
		String limite) {
}
