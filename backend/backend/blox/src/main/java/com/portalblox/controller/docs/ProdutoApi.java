package com.portalblox.controller.docs;

import com.portalblox.dto.ProdutoAtualizacaoRequestDto;
import com.portalblox.dto.ProdutoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

@Tag(name = "Produtos", description = "Catálogo do Bling: consulta, cadastro, edição e inativação")
public interface ProdutoApi {

	@Operation(summary = "Listar produtos",
			description = "Retorna uma página do catálogo do Bling. Por padrão lista somente produtos "
					+ "ativos; aceita busca por termo, situação, página e limite.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Lista de produtos retornada",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "produtoDaPagina",
									value = """
										[
										  {
										    "id": 6423817762,
										    "sku": "000402",
										    "nome": "Nível de Alumínio 60 cm",
										    "preco": 49.9,
										    "descricao": "Nível com três bolhas",
										    "marca": "Ferragens Óttimos",
										    "unidade": "UN",
										    "fotoUrl": null,
										    "localizacao": "D2",
										    "estoqueMinimo": 3,
										    "estoqueMinimoEfetivo": 3,
										    "quantidade": 2,
										    "ativo": true
										  }
										]
										"""))),
			@ApiResponse(responseCode = "400", description = "Filtros inválidos"),
			@ApiResponse(responseCode = "429", description = "O Bling atingiu o limite de requisições"),
			@ApiResponse(responseCode = "502", description = "A integração com o Bling não está configurada corretamente"),
			@ApiResponse(responseCode = "503", description = "Não foi possível falar com o Bling")
	})
	ResponseEntity<List<ProdutoResponseDto>> listar(
			@Parameter(description = "Busca por nome, SKU ou localização", example = "broca")
			String termo,
			@Parameter(description = "Situação do produto", example = "ATIVOS")
			String situacao,
			@Parameter(description = "Página a partir de 1", example = "1")
			Integer pagina,
			@Parameter(description = "Itens por página, de 1 a 100", example = "25")
			Integer limite);

	@Operation(summary = "Buscar produto por id",
			description = "Retorna o produto do Bling, inclusive quando estiver inativo.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Produto encontrado",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "produtoSemMinimoProprio",
									value = """
										{
										  "id": 6423817762,
										  "sku": "000402",
										  "nome": "Nível de Alumínio 60 cm",
										  "preco": 49.9,
										  "descricao": "Nível com três bolhas",
										  "marca": "Ferragens Óttimos",
										  "unidade": "UN",
										  "fotoUrl": null,
										  "localizacao": "D2",
										  "estoqueMinimo": 3,
										  "estoqueMinimoEfetivo": 3,
										  "quantidade": 2,
										  "ativo": true
										}
										"""))),
			@ApiResponse(responseCode = "404", description = "Produto não encontrado"),
			@ApiResponse(responseCode = "429", description = "O Bling atingiu o limite de requisições"),
			@ApiResponse(responseCode = "502", description = "A integração com o Bling não está configurada corretamente"),
			@ApiResponse(responseCode = "503", description = "Não foi possível falar com o Bling")
	})
	ResponseEntity<ProdutoResponseDto> buscarPorId(
			@Parameter(description = "Identificador do produto no Bling", example = "6423817762")
			Long id);

	@Operation(summary = "Cadastrar produto",
			description = "Confere o SKU nos três filtros de saldo, cria no Bling como produto simples "
					+ "ativo e, quando `quantidadeInicial` é maior que zero, lança um balanço e registra "
					+ "o SALDO_INICIAL. Exige X-Usuario-Id. Se o balanço falhar, responde 201 com `aviso` "
					+ "PARCIAL e não repete o cadastro; tempo esgotado depois do envio é 503 INCERTO com o `sku`.")
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Produto criado (com `aviso` quando o saldo inicial não foi lançado ou confirmado)",
					content = @Content(mediaType = "application/json",
							examples = {
									@ExampleObject(name = "produtoCriado",
											value = """
												{
												  "id": 6423817770,
												  "sku": "000403",
												  "nome": "Trena 3 m",
												  "preco": 24.9,
												  "descricao": "Trena com trava",
												  "marca": "Ferragens Óttimos",
												  "unidade": "UN",
												  "fotoUrl": null,
												  "localizacao": "D3",
												  "estoqueMinimo": null,
												  "estoqueMinimoEfetivo": 5,
												  "quantidade": 4,
												  "ativo": true
												}
												"""),
									@ExampleObject(name = "cadastroParcial",
											value = """
												{
												  "id": 6423817770,
												  "sku": "000403",
												  "nome": "Trena 3 m",
												  "quantidade": 0,
												  "ativo": true,
												  "aviso": {
												    "resultado": "PARCIAL",
												    "mensagem": "Produto cadastrado; saldo inicial não lançado."
												  }
												}
												""")})),
			@ApiResponse(responseCode = "400", description = "Payload inválido, X-Usuario-Id ausente ou de usuário inexistente. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "409", description = "SKU já cadastrado. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "422", description = "Autor da ação inativo. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "429", description = "Cota do Bling atingida. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "502", description = "Falha de integração com o Bling. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "503", description = "Bling indisponível (`NAO_APLICADO`) ou sem confirmação do cadastro (`INCERTO`, com `sku`).",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "cadastroIncerto",
									value = """
										{
										  "status": 503,
										  "mensagem": "O Bling não confirmou o cadastro. Confira o código antes de cadastrar de novo.",
										  "erros": [],
										  "resultado": "INCERTO",
										  "sku": "000403"
										}
										""")))})
	@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Dados do novo produto",
			required = true,
			content = @Content(mediaType = "application/json",
					examples = @ExampleObject(name = "cadastroComSaldoInicial",
							value = """
								{
								  "sku": "000403",
								  "nome": "Trena 3 m",
								  "preco": 24.9,
								  "descricao": "Trena com trava",
								  "marca": "Ferragens Óttimos",
								  "unidade": "UN",
								  "localizacao": "D3",
								  "estoqueMinimo": null,
								  "fotoUrl": "https://exemplo.local/imagens/trena.jpg",
								  "quantidadeInicial": 4
								}
								""")))
	ResponseEntity<ProdutoResponseDto> cadastrar(
			ProdutoRequestDto dto,
			@Parameter(in = ParameterIn.HEADER, name = "X-Usuario-Id", required = true,
					description = "Usuário que faz a ação; fica registrado na auditoria.", example = "1")
			String autor);

	@Operation(summary = "Editar produto",
			description = "Envia ao Bling somente os campos recebidos. `estoqueMinimo: null` volta ao mínimo "
					+ "global. Produto inativo responde 422; SKU de outro produto responde 409. Exige X-Usuario-Id.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Produto atualizado",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "produtoAtualizado",
									value = """
										{
										  "id": 6423817762,
										  "sku": "000402",
										  "nome": "Nível de Alumínio 60 cm",
										  "preco": 49.9,
										  "descricao": "Nível com três bolhas",
										  "marca": "Ferragens Óttimos",
										  "unidade": "UN",
										  "fotoUrl": null,
										  "localizacao": "D2",
										  "estoqueMinimo": 6,
										  "estoqueMinimoEfetivo": 6,
										  "quantidade": 2,
										  "ativo": true
										}
										"""))),
			@ApiResponse(responseCode = "400", description = "Payload inválido, X-Usuario-Id ausente ou de usuário inexistente. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "404", description = "Produto não encontrado. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "409", description = "SKU já cadastrado a outro produto. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "422", description = "Produto ou autor inativo. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "429", description = "Cota do Bling atingida. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "502", description = "Falha de integração com o Bling. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "503", description = "Bling indisponível (`NAO_APLICADO`) ou sem confirmação da edição (`INCERTO`, com `produtoId`).")
	})
	@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Campos a alterar",
			required = true,
			content = @Content(mediaType = "application/json",
					examples = @ExampleObject(name = "editarMinimo",
							value = """
								{
								  "estoqueMinimo": 6
								}
								""")))
	ResponseEntity<ProdutoResponseDto> atualizar(
			@Parameter(description = "Identificador do produto", example = "6423817762") Long id,
			ProdutoAtualizacaoRequestDto dto,
			@Parameter(in = ParameterIn.HEADER, name = "X-Usuario-Id", required = true,
					description = "Usuário que faz a ação; fica registrado na auditoria.", example = "1")
			String autor);

	@Operation(summary = "Inativar produto",
			description = "Altera a situação para \"I\" no Bling. Já inativo responde 422. Exige X-Usuario-Id.")
	@ApiResponses({
			@ApiResponse(responseCode = "204", description = "Produto inativado"),
			@ApiResponse(responseCode = "200", description = "Inativação confirmada, mas a auditoria não foi registrada. Corpo `Produto` com `aviso` PARCIAL."),
			@ApiResponse(responseCode = "400", description = "X-Usuario-Id ausente ou de usuário inexistente. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "404", description = "Produto não encontrado. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "422", description = "Produto já inativo ou autor inativo. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "429", description = "Cota do Bling atingida. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "502", description = "Falha de integração com o Bling. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "503", description = "Bling indisponível (`NAO_APLICADO`) ou sem confirmação da inativação (`INCERTO`, com `produtoId`).")
	})
	ResponseEntity<ProdutoResponseDto> inativar(
			@Parameter(description = "Identificador do produto", example = "6423817762") Long id,
			@Parameter(in = ParameterIn.HEADER, name = "X-Usuario-Id", required = true,
					description = "Usuário que faz a ação; fica registrado na auditoria.", example = "1")
			String autor);

}
