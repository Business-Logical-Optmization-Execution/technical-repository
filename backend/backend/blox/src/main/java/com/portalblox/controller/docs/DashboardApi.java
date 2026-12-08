package com.portalblox.controller.docs;

import com.portalblox.dto.DashboardResumoResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

@Tag(name = "Dashboard", description = "Indicadores de estoque e movimentações já calculados")
public interface DashboardApi {

	@Operation(summary = "Consultar resumo do dashboard",
			description = "Devolve todos os indicadores em uma única chamada. Considera só produtos ativos nas "
					+ "contagens: baixo estoque é 0 < quantidade <= mínimo efetivo, zerado é quantidade == 0 "
					+ "e negativo é quantidade < 0. "
					+ "A série tem sempre 7 dias, do mais antigo até hoje, com entradas e saídas positivas, "
					+ "calculadas pelo sinal da variação de qualquer tipo de movimentação. Mais movimentados "
					+ "soma o valor absoluto das variações de todo o histórico, com até 5 produtos. "
					+ "O exemplo usa o snapshot do seed de demonstração, cuja única movimentação é a "
					+ "entrada de 2 unidades do Nível de Alumínio em 2026-10-28.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Resumo calculado",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "resumo",
									value = """
										{
										  "totalProdutosAtivos": 9,
										  "produtosBaixoEstoque": 5,
										  "produtosZerados": 2,
										  "produtosNegativos": 1,
										  "movimentacoesHoje": 1,
										  "entradasSaidas7Dias": [
										    { "data": "2026-10-22", "entradas": 0, "saidas": 0 },
										    { "data": "2026-10-23", "entradas": 0, "saidas": 0 },
										    { "data": "2026-10-24", "entradas": 0, "saidas": 0 },
										    { "data": "2026-10-25", "entradas": 0, "saidas": 0 },
										    { "data": "2026-10-26", "entradas": 0, "saidas": 0 },
										    { "data": "2026-10-27", "entradas": 0, "saidas": 0 },
										    { "data": "2026-10-28", "entradas": 2, "saidas": 0 }
										  ],
										  "maisMovimentados": [
										    { "produto": { "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm" }, "totalMovimentado": 2 }
										  ]
										}
										"""))),
			@ApiResponse(responseCode = "429", description = "O Bling atingiu o limite de requisições"),
			@ApiResponse(responseCode = "502", description = "A integração com o Bling não está configurada corretamente"),
			@ApiResponse(responseCode = "503", description = "Não foi possível falar com o Bling")
	})
	ResponseEntity<DashboardResumoResponseDto> obterResumo();

}
