package com.portalblox.controller;

import com.portalblox.controller.docs.UsuarioApi;
import com.portalblox.dto.AlterarSenhaRequestDto;
import com.portalblox.dto.UsuarioAtualizacaoRequestDto;
import com.portalblox.dto.UsuarioCriacaoRequestDto;
import com.portalblox.dto.UsuarioResponseDto;
import com.portalblox.entity.Usuario;
import com.portalblox.mapper.UsuarioMapper;
import com.portalblox.service.AutorDaAcao;
import com.portalblox.service.UsuarioService;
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
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController implements UsuarioApi {

	private final UsuarioService usuarioService;

	private final AutorDaAcao autorDaAcao;

	public UsuarioController(UsuarioService usuarioService, AutorDaAcao autorDaAcao) {
		this.usuarioService = usuarioService;
		this.autorDaAcao = autorDaAcao;
	}

	@GetMapping
	public ResponseEntity<List<UsuarioResponseDto>> listar(
			@RequestParam(defaultValue = "false") boolean incluirInativos) {
		return ResponseEntity.ok(UsuarioMapper.toResponseDto(usuarioService.listar(incluirInativos)));
	}

	@GetMapping("/{id}")
	public ResponseEntity<UsuarioResponseDto> buscarPorId(@PathVariable Integer id) {
		return ResponseEntity.ok(UsuarioMapper.toResponseDto(usuarioService.buscarPorId(id)));
	}

	@PostMapping
	public ResponseEntity<UsuarioResponseDto> cadastrar(@Valid @RequestBody UsuarioCriacaoRequestDto dto,
			@RequestHeader(value = "X-Usuario-Id", required = false) String autor) {
		Usuario salvo = usuarioService.cadastrar(UsuarioMapper.toNovoUsuario(dto), autorDaAcao.exigir(autor));
		return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioMapper.toResponseDto(salvo));
	}

	@PutMapping("/{id}")
	public ResponseEntity<UsuarioResponseDto> atualizar(@PathVariable Integer id,
			@Valid @RequestBody UsuarioAtualizacaoRequestDto dto,
			@RequestHeader(value = "X-Usuario-Id", required = false) String autor) {
		Usuario atualizado = usuarioService.atualizar(UsuarioMapper.toAlteracao(id, dto), autorDaAcao.exigir(autor));
		return ResponseEntity.ok(UsuarioMapper.toResponseDto(atualizado));
	}

	@PatchMapping("/{id}/senha")
	public ResponseEntity<Void> alterarSenha(@PathVariable Integer id, @Valid @RequestBody AlterarSenhaRequestDto dto,
			@RequestHeader(value = "X-Usuario-Id", required = false) String autor) {
		usuarioService.alterarSenha(UsuarioMapper.toTrocaDeSenha(id, dto), autorDaAcao.exigir(autor));
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> inativar(@PathVariable Integer id,
			@RequestHeader(value = "X-Usuario-Id", required = false) String autor) {
		usuarioService.inativar(id, autorDaAcao.exigir(autor));
		return ResponseEntity.noContent().build();
	}

}
