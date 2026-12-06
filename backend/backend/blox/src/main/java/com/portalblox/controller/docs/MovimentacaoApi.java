package com.portalblox.controller.docs;

import com.portalblox.dto.MovimentacaoConsulta;
import com.portalblox.dto.MovimentacaoRequestDto;
import com.portalblox.dto.MovimentacaoResponseDto;
import com.portalblox.dto.ProdutoMovimentadoResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;

@Tag(name = "Movimentações", description = "Registro e consulta das movimentações de estoque")
public interface MovimentacaoApi {

	@Operation(summary = "Registrar movimentação",
			description = "Registra ENTRADA (soma), SAIDA (subtrai) ou AJUSTE (substitui o saldo) no estoque "
					+ "do depósito padrão do Bling. O lançamento é feito no Bling antes da gravação no histórico. "
					+ "Saldos e variação vêm do saldo físico do Bling. Respostas de erro com `resultado` "
					+ "NAO_APLICADO não lançaram nada no Bling; `INCERTO` significa que o Bling pode ter "
					+ "aplicado o lançamento e não deve ser repetido sem conferência.")
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Movimentação registrada. Com `aviso` PARCIAL, "
					+ "o Bling confirmou o lançamento mas o histórico não foi gravado: `id` vem nulo e "
					+ "não reenvie a movimentação.",
					content = @Content(mediaType = "application/json",
							examples = {
									@ExampleObject(name = "entradaRegistrada",
											value = """
												{
												  "id": 2,
												  "tipo": "ENTRADA",
												  "quantidade": 5,
												  "quantidadeAntes": 2,
												  "quantidadeDepois": 7,
												  "motivo": null,
												  "observacao": null,
												  "documento": "NF 12345",
												  "blingLancamentoId": 1,
												  "dataMov": "2026-11-05T10:00:00",
												  "produto": {
												    "id": 6423817762,
												    "sku": "000402",
												    "nome": "Nível de Alumínio 60 cm"
												  },
												  "usuario": {
												    "id": 3,
												    "nome": "Ronaldo"
												  }
												}
												"""),
									@ExampleObject(name = "entradaComAviso",
											value = """
												{
												  "id": null,
												  "tipo": "ENTRADA",
												  "quantidade": 5,
												  "quantidadeAntes": 2,
												  "quantidadeDepois": 7,
												  "motivo": null,
												  "observacao": null,
												  "documento": "NF 12345",
												  "blingLancamentoId": 1,
												  "dataMov": "2026-11-05T10:00:00",
												  "produto": {
												    "id": 6423817762,
												    "sku": "000402",
												    "nome": "Nível de Alumínio 60 cm"
												  },
												  "usuario": {
												    "id": 3,
												    "nome": "Ronaldo"
												  },
												  "aviso": {
												    "resultado": "PARCIAL",
												    "mensagem": "Lançado no Bling, mas o histórico do Portal não foi gravado. Não registre de novo."
												  }
												}
												""")
							})),
			@ApiResponse(responseCode = "400", description = "Payload inválido ou regra de campo violada. "
					+ "Todos os campos inválidos vêm juntos. `resultado` NAO_APLICADO.",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "erroDeCampo",
									value = """
										{
										  "status": 400,
										  "mensagem": "Confira os campos destacados.",
										  "erros": [
										    {
										      "campo": "quantidade",
										      "mensagem": "Use um inteiro maior que zero."
										    }
										  ],
										  "resultado": "NAO_APLICADO"
										}
										"""))),
			@ApiResponse(responseCode = "404", description = "Produto ou usuário não encontrado. "
					+ "`resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "422", description = "Produto/usuário inativo ou saldo insuficiente. "
					+ "`resultado` NAO_APLICADO.",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "saldoInsuficiente",
									value = """
										{
										  "status": 422,
										  "mensagem": "Não dá para tirar 100 un.: a quantidade atual é 2 un.",
										  "erros": [],
										  "resultado": "NAO_APLICADO"
										}
										"""))),
			@ApiResponse(responseCode = "429", description = "Cota do Bling atingida. `resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "502", description = "Falha de integração com o Bling. "
					+ "`resultado` NAO_APLICADO."),
			@ApiResponse(responseCode = "503", description = "Bling indisponível (`resultado` NAO_APLICADO) "
					+ "ou tempo esgotado depois do envio (`resultado` INCERTO, com `produtoId`).",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "lancamentoIncerto",
									value = """
										{
										  "status": 503,
										  "mensagem": "O Bling não confirmou o lançamento. Confira a quantidade antes de registrar de novo.",
										  "erros": [],
										  "resultado": "INCERTO",
										  "produtoId": 6423817762
										}
										""")))
	})
	@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Dados da movimentação",
			required = true,
			content = @Content(mediaType = "application/json",
					examples = @ExampleObject(name = "entrada",
							value = """
								{
								  "produtoId": 6423817762,
								  "usuarioId": 3,
								  "tipo": "ENTRADA",
								  "quantidade": 5,
								  "motivo": null,
								  "observacao": null,
								  "documento": "NF 12345"
								}
								""")))
	ResponseEntity<MovimentacaoResponseDto> criar(
			MovimentacaoRequestDto dto,
			@Parameter(in = ParameterIn.HEADER, name = "X-Usuario-Id", required = false,
					description = "Usuário autor da requisição. Se informado, precisa ser igual a usuarioId.",
					example = "3")
			String usuarioCabecalho);

	@Operation(summary = "Listar produtos movimentados",
			description = "Produtos com pelo menos uma movimentação, em ordem de nome. "
					+ "Alimenta o filtro de produto da tela de histórico.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Lista de produtos movimentados",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "produtosMovimentados",
									value = """
										[
										  {
										    "id": 6423817762,
										    "sku": "000402",
										    "nome": "Nível de Alumínio 60 cm"
										  }
										]
										""")))
	})
	ResponseEntity<List<ProdutoMovimentadoResponseDto>> listarProdutosMovimentados();

	@Operation(summary = "Listar movimentações",
			description = "Lista da mais recente para a mais antiga. Filtros opcionais: produtoId, "
					+ "usuarioId, tipo (SALDO_INICIAL, ENTRADA, SAIDA ou AJUSTE), de/ate (datas "
					+ "inclusivas no formato AAAA-MM-DD) e limite. Parâmetros inválidos respondem 400.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Lista de movimentações",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "entradaDoSeed",
									value = """
										[
										  {
										    "id": 1,
										    "tipo": "ENTRADA",
										    "quantidade": 2,
										    "quantidadeAntes": 0,
										    "quantidadeDepois": 2,
										    "motivo": null,
										    "observacao": null,
										    "documento": "NF 12345",
										    "blingLancamentoId": null,
										    "dataMov": "2026-10-28T09:12:00",
										    "produto": {
										      "id": 6423817762,
										      "sku": "000402",
										      "nome": "Nível de Alumínio 60 cm"
										    },
										    "usuario": {
										      "id": 3,
										      "nome": "Ronaldo"
										    }
										  }
										]
										"""))),
			@ApiResponse(responseCode = "400", description = "Parâmetro de consulta inválido",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "filtroInvalido",
									value = """
										{
										  "status": 400,
										  "mensagem": "Confira os filtros informados.",
										  "erros": [
										    {
										      "campo": "limite",
										      "mensagem": "Use um inteiro maior que zero."
										    }
										  ]
										}
										""")))
	})
	ResponseEntity<List<MovimentacaoResponseDto>> listar(
			@ParameterObject MovimentacaoConsulta consulta);

}
