package com.portalblox.controller.docs;

import com.portalblox.dto.ConfiguracaoRequestDto;
import com.portalblox.dto.ConfiguracaoResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Configurações", description = "Parâmetros globais da loja")
public interface ConfiguracaoApi {

	@Operation(summary = "Consultar configuração da loja",
			description = "Devolve o estoque mínimo global, a preferência de exibição de fotos e "
					+ "a quantidade de produtos ativos com mínimo próprio. Quando não há configuração "
					+ "persistida, devolve os padrões 5 e true.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Configuração retornada",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "configuracaoPadrao",
									value = """
										{
										  "estoqueMinimoGlobal": 5,
										  "exibirFotos": true,
										  "produtosComMinimoProprio": 4
										}
										""")))
	})
	ResponseEntity<ConfiguracaoResponseDto> obter();

	@Operation(summary = "Alterar configuração da loja",
			description = "Grava o estoque mínimo global e a exibição de fotos, ambos obrigatórios, criando a linha "
					+ "única quando ela não existe. O mínimo global passa a valer para os produtos sem mínimo próprio.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Configuração alterada",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "configuracaoAlterada",
									value = """
										{
										  "estoqueMinimoGlobal": 5,
										  "exibirFotos": true,
										  "produtosComMinimoProprio": 4
										}
										"""))),
			@ApiResponse(responseCode = "400", description = "Campo ausente ou inválido, ou X-Usuario-Id ausente, inválido ou de usuário inexistente",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "minimoInvalido",
									value = """
										{
										  "status": 400,
										  "mensagem": "Confira os campos destacados.",
										  "erros": [
										    { "campo": "estoqueMinimoGlobal", "mensagem": "Use um número inteiro igual ou maior que zero." }
										  ]
										}
										"""))),
			@ApiResponse(responseCode = "422", description = "Autor da ação inativo")
	})
	ResponseEntity<ConfiguracaoResponseDto> atualizar(ConfiguracaoRequestDto dto,
			@Parameter(in = ParameterIn.HEADER, name = "X-Usuario-Id", required = true,
					description = "Usuário que faz a ação; fica registrado na auditoria.", example = "1")
			String autor);

}
