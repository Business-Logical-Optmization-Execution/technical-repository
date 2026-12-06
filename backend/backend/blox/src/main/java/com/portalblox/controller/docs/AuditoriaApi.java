package com.portalblox.controller.docs;

import com.portalblox.dto.AuditoriaConsulta;
import com.portalblox.dto.AuditoriaResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;

@Tag(name = "Auditoria", description = "Registro das ações que não são movimentação de estoque")
public interface AuditoriaApi {

	@Operation(summary = "Consultar auditoria",
			description = "Do mais recente para o mais antigo. Todos os filtros são opcionais; "
					+ "sem limite, devolve no máximo 25 entradas.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Entradas encontradas",
					content = @Content(mediaType = "application/json",
							array = @ArraySchema(schema = @Schema(implementation = AuditoriaResponseDto.class)),
							examples = @ExampleObject(name = "produtoEditado",
									value = """
										[
										  {
										    "id": 4,
										    "acao": "PRODUTO_EDITADO",
										    "dataHora": "2026-11-28T16:10:00",
										    "usuario": { "id": 1, "nome": "Márcia" },
										    "alvo": { "tipo": "PRODUTO", "id": 6423817762, "descricao": "000402 – Nível de Alumínio 60 cm" },
										    "detalhe": "Estoque mínimo: 3 → 1"
										  }
										]
										"""))),
			@ApiResponse(responseCode = "400", description = "Filtro inválido",
					content = @Content(mediaType = "application/json",
							examples = @ExampleObject(name = "filtrosInvalidos",
									value = """
										{
										  "status": 400,
										  "mensagem": "Confira os filtros informados.",
										  "erros": [
										    { "campo": "usuarioId", "mensagem": "Use um identificador numérico." },
										    { "campo": "limite", "mensagem": "Use um inteiro de 1 a 100." }
										  ]
										}
										""")))
	})
	ResponseEntity<List<AuditoriaResponseDto>> listar(AuditoriaConsulta consulta);

}
