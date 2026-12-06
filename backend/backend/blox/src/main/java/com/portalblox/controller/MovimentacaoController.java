package com.portalblox.controller;

import com.portalblox.controller.docs.MovimentacaoApi;
import com.portalblox.dto.MovimentacaoConsulta;
import com.portalblox.dto.MovimentacaoFiltro;
import com.portalblox.dto.MovimentacaoRequestDto;
import com.portalblox.dto.MovimentacaoResponseDto;
import com.portalblox.dto.ProdutoMovimentadoResponseDto;
import com.portalblox.mapper.MovimentacaoMapper;
import com.portalblox.service.MovimentacaoService;
import com.portalblox.service.movimentacao.MovimentacaoCriada;
import com.portalblox.service.movimentacao.PedidoMovimentacao;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/movimentacoes")
public class MovimentacaoController implements MovimentacaoApi {

	private final MovimentacaoService movimentacaoService;

	public MovimentacaoController(MovimentacaoService movimentacaoService) {
		this.movimentacaoService = movimentacaoService;
	}

	@PostMapping
	public ResponseEntity<MovimentacaoResponseDto> criar(
			@RequestBody MovimentacaoRequestDto dto,
			@RequestHeader(value = "X-Usuario-Id", required = false) String usuarioCabecalho) {
		MovimentacaoCriada criada = movimentacaoService.criar(PedidoMovimentacao.de(dto, usuarioCabecalho));
		return ResponseEntity.status(HttpStatus.CREATED).body(MovimentacaoMapper.toResponseDto(criada));
	}

	@GetMapping("/produtos")
	public ResponseEntity<List<ProdutoMovimentadoResponseDto>> listarProdutosMovimentados() {
		return ResponseEntity.ok(
				MovimentacaoMapper.toProdutoMovimentadoDto(movimentacaoService.listarProdutosMovimentados()));
	}

	@GetMapping
	public ResponseEntity<List<MovimentacaoResponseDto>> listar(
			@ParameterObject @ModelAttribute MovimentacaoConsulta consulta) {
		MovimentacaoFiltro filtro = MovimentacaoFiltro.validar(consulta);
		return ResponseEntity.ok(MovimentacaoMapper.toResponseDto(movimentacaoService.listar(filtro)));
	}

}
