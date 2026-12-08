package com.portalblox.controller.docs;

import com.portalblox.dto.ItemAnaliseResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

@Tag(name = "Análise de estoque", description = "Produtos ativos com saldo negativo, zerado ou abaixo do mínimo")
public interface AnaliseEstoqueApi {

	@Operation(summary = "Listar produtos que exigem atenção",
			description = "Percorre o catálogo ativo do Bling e classifica cada produto em NEGATIVO "
					+ "(quantidade < 0), ZERADO (quantidade = 0) ou BAIXO (0 < quantidade <= mínimo efetivo). "
					+ "A ordem é negativos, zerados e baixos da menor para a maior proporção em relação ao "
					+ "mínimo; empates são desfeitos pelo nome normalizado e depois pelo ID.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Análise retornada",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "analise",
									value = """
										[
										  {
										    "id": 6423817753,
										    "sku": "000103",
										    "nome": "Broca Aço Rápido 5 mm",
										    "preco": 17.9,
										    "descricao": "Broca para metal",
										    "marca": "Ferragens Óttimos",
										    "unidade": "UN",
										    "fotoUrl": null,
										    "localizacao": "A3",
										    "estoqueMinimo": 10,
										    "estoqueMinimoEfetivo": 10,
										    "quantidade": -1,
										    "ativo": true,
										    "situacao": "NEGATIVO"
										  }
										]
										"""))),
			@ApiResponse(responseCode = "400", description = "Situação inválida"),
			@ApiResponse(responseCode = "429", description = "O Bling atingiu o limite de requisições"),
			@ApiResponse(responseCode = "502", description = "A integração com o Bling não está configurada corretamente"),
			@ApiResponse(responseCode = "503", description = "Não foi possível falar com o Bling")
	})
	ResponseEntity<List<ItemAnaliseResponseDto>> listar(
			@Parameter(description = "Lista separada por vírgula: NEGATIVO, ZERADO e/ou BAIXO",
					example = "NEGATIVO,ZERADO")
			String situacao);

}
