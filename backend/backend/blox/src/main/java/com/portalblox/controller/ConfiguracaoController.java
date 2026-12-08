package com.portalblox.controller;

import com.portalblox.controller.docs.ConfiguracaoApi;
import com.portalblox.dto.ConfiguracaoRequestDto;
import com.portalblox.dto.ConfiguracaoResponseDto;
import com.portalblox.entity.Usuario;
import com.portalblox.mapper.ConfiguracaoMapper;
import com.portalblox.service.AutorDaAcao;
import com.portalblox.service.ConfiguracaoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/configuracoes")
public class ConfiguracaoController implements ConfiguracaoApi {

	private final ConfiguracaoService configuracaoService;

	private final AutorDaAcao autorDaAcao;

	public ConfiguracaoController(ConfiguracaoService configuracaoService, AutorDaAcao autorDaAcao) {
		this.configuracaoService = configuracaoService;
		this.autorDaAcao = autorDaAcao;
	}

	@GetMapping
	public ResponseEntity<ConfiguracaoResponseDto> obter() {
		return ResponseEntity.ok(ConfiguracaoMapper.toResponseDto(
				configuracaoService.obterConfiguracao(),
				configuracaoService.contarProdutosComMinimoProprio()));
	}

	@PutMapping
	public ResponseEntity<ConfiguracaoResponseDto> atualizar(@Valid @RequestBody ConfiguracaoRequestDto dto,
			@RequestHeader(value = "X-Usuario-Id", required = false) String cabecalho) {
		// O autor vem antes de tudo: sem ele nao se consulta o Bling nem se grava.
		Usuario autor = autorDaAcao.exigir(cabecalho);
		// Conta antes de gravar: se o Bling falhar, nada foi salvo e o erro é seguro de repetir (A.1).
		Long produtosComMinimoProprio = configuracaoService.contarProdutosComMinimoProprio();
		return ResponseEntity.ok(ConfiguracaoMapper.toResponseDto(
				configuracaoService.atualizar(ConfiguracaoMapper.toEntity(dto), autor),
				produtosComMinimoProprio));
	}

}
