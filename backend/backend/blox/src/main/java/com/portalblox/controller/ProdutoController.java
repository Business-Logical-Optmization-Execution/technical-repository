package com.portalblox.controller;

import com.portalblox.controller.docs.ProdutoApi;
import com.portalblox.dto.ProdutoAtualizacaoRequestDto;
import com.portalblox.dto.ProdutoQuantidadeRequestDto;
import com.portalblox.dto.ProdutoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.service.ProdutoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Todas as rotas respondem 501 ate B4/B5 refazerem o produto sobre o Bling.
 * As rotas PUT, PATCH /quantidade e DELETE saem no B5 (Apendice A.13).
 */
@RestController
@RequestMapping("/produtos")
public class ProdutoController implements ProdutoApi {

	private final ProdutoService produtoService;

	public ProdutoController(ProdutoService produtoService) {
		this.produtoService = produtoService;
	}

	@GetMapping
	public ResponseEntity<List<ProdutoResponseDto>> listar(
			@RequestParam(required = false) String termo,
			@RequestParam(defaultValue = "ATIVOS") String situacao,
			@RequestParam(defaultValue = "1") Integer pagina,
			@RequestParam(defaultValue = "25") Integer limite) {
		return ResponseEntity.ok(produtoService.listar(termo, situacao, pagina, limite));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ProdutoResponseDto> buscarPorId(@PathVariable Long id) {
		return ResponseEntity.ok(produtoService.buscarPorId(id));
	}

	@PostMapping
	public ResponseEntity<ProdutoResponseDto> cadastrar(@Valid @RequestBody ProdutoRequestDto dto) {
		return ResponseEntity.status(HttpStatus.CREATED).body(produtoService.cadastrar(dto));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ProdutoResponseDto> atualizar(@PathVariable Long id,
			@Valid @RequestBody ProdutoAtualizacaoRequestDto dto) {
		return ResponseEntity.ok(produtoService.atualizar(id, dto));
	}

	@PatchMapping("/{id}/quantidade")
	public ResponseEntity<ProdutoResponseDto> ajustarQuantidade(@PathVariable Long id,
			@Valid @RequestBody ProdutoQuantidadeRequestDto dto) {
		return ResponseEntity.ok(produtoService.ajustarQuantidade(id, dto));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> inativar(@PathVariable Long id) {
		produtoService.inativar(id);
		return ResponseEntity.noContent().build();
	}

}
