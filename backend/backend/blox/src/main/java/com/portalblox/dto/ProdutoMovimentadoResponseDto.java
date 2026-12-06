package com.portalblox.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ProdutoMovimentado",
		description = "Produto que tem pelo menos uma movimentação registrada")
public record ProdutoMovimentadoResponseDto(
		@Schema(description = "ID do produto no Bling", example = "6423817762")
		Long id,
		@Schema(description = "Código do produto", example = "000402")
		String sku,
		@Schema(description = "Nome do produto", example = "Nível de Alumínio 60 cm")
		String nome) {
}
