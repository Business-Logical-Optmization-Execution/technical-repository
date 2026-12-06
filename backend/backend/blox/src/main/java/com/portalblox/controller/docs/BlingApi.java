package com.portalblox.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Bling", description = "Status da integração e depósito padrão usado nas operações de estoque")
public interface BlingApi {

	@Operation(summary = "Consultar status da integração",
			description = "Consulta o Bling a cada chamada e devolve se a conexão está funcionando e "
					+ "qual é o depósito padrão usado nas movimentações e no cadastro de produtos. "
					+ "Não reaproveita o valor guardado quando o Bling falha.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Integração disponível",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "conectado",
									value = """
										{
										  "conectado": true,
										  "depositoPadrao": {
										    "id": 1,
										    "descricao": "Depósito Geral"
										  }
										}
										"""))),
			@ApiResponse(responseCode = "429", description = "O Bling atingiu o limite de requisições"),
			@ApiResponse(responseCode = "502", description = "Integração não configurada ou sem depósito padrão no Bling"),
			@ApiResponse(responseCode = "503", description = "Não foi possível falar com o Bling")
	})
	ResponseEntity<BlingStatusResponse> status();

	@Schema(name = "BlingStatusResponse", description = "Resultado da consulta de status do Bling")
	record BlingStatusResponse(
			@Schema(description = "Indica se o Bling respondeu à consulta", example = "true")
			boolean conectado,
			@Schema(description = "Depósito padrão configurado no Bling")
			DepositoPadraoResponse depositoPadrao) {
	}

	@Schema(name = "DepositoPadraoResponse", description = "Depósito padrão do Bling")
	record DepositoPadraoResponse(
			@Schema(description = "Identificador do depósito no Bling", example = "1")
			Long id,
			@Schema(description = "Descrição do depósito", example = "Depósito Geral")
			String descricao) {
	}

}
