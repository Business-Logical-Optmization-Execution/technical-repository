package com.portalblox.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Parametros de GET /movimentacoes. Chegam como texto para que a validacao reuna todos os erros.
 */
public record MovimentacaoConsulta(
		@Schema(description = "Filtra por produto", example = "6423817762")
		String produtoId,
		@Schema(description = "Filtra por usuário autor", example = "3")
		String usuarioId,
		@Schema(description = "Filtra por tipo", example = "ENTRADA")
		String tipo,
		@Schema(description = "Data inicial inclusiva (AAAA-MM-DD)", example = "2026-10-01")
		String de,
		@Schema(description = "Data final inclusiva (AAAA-MM-DD)", example = "2026-10-31")
		String ate,
		@Schema(description = "Máximo de itens retornados", example = "10")
		String limite) {
}
