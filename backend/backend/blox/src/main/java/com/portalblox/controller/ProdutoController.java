package com.portalblox.controller;

import com.portalblox.controller.docs.ProdutoApi;
import com.portalblox.dto.ProdutoAtualizacaoRequestDto;
import com.portalblox.dto.ProdutoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.entity.Usuario;
import com.portalblox.service.AutorDaAcao;
import com.portalblox.service.ProdutoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Produto sobre o Bling: B4 le e B5 escreve. As rotas PUT /{id},
 * PATCH /{id}/quantidade e DELETE /{id} sairam no B5 (Apendice A.13).
 */
@RestController
@RequestMapping("/produtos")
public class ProdutoController implements ProdutoApi {

	private final ProdutoService produtoService;

	private final AutorDaAcao autorDaAcao;

	public ProdutoController(ProdutoService produtoService, AutorDaAcao autorDaAcao) {
		this.produtoService = produtoService;
		this.autorDaAcao = autorDaAcao;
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
	public ResponseEntity<ProdutoResponseDto> cadastrar(@Valid @RequestBody ProdutoRequestDto dto,
			@RequestHeader(value = "X-Usuario-Id", required = false) String cabecalho) {
		// A autoria e exigida antes de qualquer efeito no Bling (A.2).
		Usuario autor = autorDaAcao.exigir(cabecalho);
		return ResponseEntity.status(HttpStatus.CREATED).body(produtoService.cadastrar(dto, autor));
	}

	@PatchMapping("/{id}")
	public ResponseEntity<ProdutoResponseDto> atualizar(@PathVariable Long id,
			@Valid @RequestBody ProdutoAtualizacaoRequestDto dto,
			@RequestHeader(value = "X-Usuario-Id", required = false) String cabecalho) {
		Usuario autor = autorDaAcao.exigir(cabecalho);
		return ResponseEntity.ok(produtoService.atualizar(id, dto, autor));
	}

	@PostMapping("/{id}/inativar")
	public ResponseEntity<ProdutoResponseDto> inativar(@PathVariable Long id,
			@RequestHeader(value = "X-Usuario-Id", required = false) String cabecalho) {
		Usuario autor = autorDaAcao.exigir(cabecalho);
		ProdutoResponseDto parcial = produtoService.inativar(id, autor);
		if (parcial == null) {
			return ResponseEntity.noContent().build();
		}
		return ResponseEntity.ok(parcial);
	}

}
