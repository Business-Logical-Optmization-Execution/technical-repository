package com.portalblox.controller;

import com.portalblox.controller.docs.AnaliseEstoqueApi;
import com.portalblox.dto.ItemAnaliseResponseDto;
import com.portalblox.service.AnaliseEstoqueService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/analise-estoque")
public class AnaliseEstoqueController implements AnaliseEstoqueApi {

	private final AnaliseEstoqueService analiseEstoqueService;

	public AnaliseEstoqueController(AnaliseEstoqueService analiseEstoqueService) {
		this.analiseEstoqueService = analiseEstoqueService;
	}

	@GetMapping
	public ResponseEntity<List<ItemAnaliseResponseDto>> listar(
			@RequestParam(required = false) String situacao) {
		return ResponseEntity.ok(analiseEstoqueService.listar(situacao));
	}

}
