package com.portalblox.mapper;

import com.portalblox.dto.MovimentacaoResponseDto;
import com.portalblox.dto.ProdutoMovimentadoResponseDto;
import com.portalblox.dto.ResultadoEscrita;
import com.portalblox.entity.DadosMovimentacao;
import com.portalblox.entity.MovimentacaoEstoque;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.Usuario;
import com.portalblox.service.movimentacao.MovimentacaoCriada;
import java.util.List;

public class MovimentacaoMapper {

	private static final String MENSAGEM_PARCIAL =
			"Lançado no Bling, mas o histórico do Portal não foi gravado. Não registre de novo.";

	public static MovimentacaoResponseDto toResponseDto(MovimentacaoEstoque entity) {
		if (entity == null) {
			return null;
		}
		MovimentacaoResponseDto dto = new MovimentacaoResponseDto();
		dto.setId(entity.getId());
		dto.setTipo(entity.getTipo());
		dto.setQuantidade(entity.getVariacao());
		dto.setQuantidadeAntes(entity.getQuantidadeAntes());
		dto.setQuantidadeDepois(entity.getQuantidadeDepois());
		dto.setMotivo(entity.getMotivo());
		dto.setObservacao(entity.getObservacao());
		dto.setDocumento(entity.getDocumento());
		dto.setDataMov(entity.getCriadoEm());
		dto.setBlingLancamentoId(entity.getBlingLancamentoId());

		// O produto vem da copia gravada na movimentacao, sem consultar o Bling.
		MovimentacaoResponseDto.ProdutoResumoResponseDto produto =
				new MovimentacaoResponseDto.ProdutoResumoResponseDto();
		produto.setId(entity.getProdutoId());
		produto.setSku(entity.getProdutoSku());
		produto.setNome(entity.getProdutoNome());
		dto.setProduto(produto);

		if (entity.getUsuario() != null) {
			MovimentacaoResponseDto.UsuarioResumoResponseDto usuario =
					new MovimentacaoResponseDto.UsuarioResumoResponseDto();
			usuario.setId(entity.getUsuario().getId());
			usuario.setNome(entity.getUsuario().getNome());
			dto.setUsuario(usuario);
		}

		return dto;
	}

	public static MovimentacaoResponseDto toResponseDto(MovimentacaoCriada criada) {
		if (criada.gravada() != null) {
			return toResponseDto(criada.gravada());
		}
		return daNaoGravada(criada);
	}

	public static List<MovimentacaoResponseDto> toResponseDto(List<MovimentacaoEstoque> entities) {
		return entities.stream()
				.map(MovimentacaoMapper::toResponseDto)
				.toList();
	}

	public static List<ProdutoMovimentadoResponseDto> toProdutoMovimentadoDto(List<ProdutoCopia> produtos) {
		return produtos.stream()
				.map(produto -> new ProdutoMovimentadoResponseDto(produto.id(), produto.sku(), produto.nome()))
				.toList();
	}

	private static MovimentacaoResponseDto daNaoGravada(MovimentacaoCriada criada) {
		DadosMovimentacao dados = criada.naoGravada();
		MovimentacaoResponseDto dto = new MovimentacaoResponseDto();
		dto.setTipo(dados.tipo());
		dto.setQuantidade(dados.saldo().variacao());
		dto.setQuantidadeAntes(dados.saldo().antes());
		dto.setQuantidadeDepois(dados.saldo().depois());
		dto.setMotivo(dados.motivo());
		dto.setObservacao(dados.observacao());
		dto.setDocumento(dados.documento());
		dto.setDataMov(criada.criadoEm());
		dto.setBlingLancamentoId(dados.blingLancamentoId());
		dto.setProduto(produtoResumo(dados.produto()));
		dto.setUsuario(usuarioResumo(dados.usuario()));
		dto.setAviso(aviso(criada.aviso()));
		return dto;
	}

	private static MovimentacaoResponseDto.ProdutoResumoResponseDto produtoResumo(ProdutoCopia copia) {
		MovimentacaoResponseDto.ProdutoResumoResponseDto produto =
				new MovimentacaoResponseDto.ProdutoResumoResponseDto();
		produto.setId(copia.id());
		produto.setSku(copia.sku());
		produto.setNome(copia.nome());
		return produto;
	}

	private static MovimentacaoResponseDto.UsuarioResumoResponseDto usuarioResumo(Usuario usuario) {
		MovimentacaoResponseDto.UsuarioResumoResponseDto resumo =
				new MovimentacaoResponseDto.UsuarioResumoResponseDto();
		resumo.setId(usuario.getId());
		resumo.setNome(usuario.getNome());
		return resumo;
	}

	private static MovimentacaoResponseDto.AvisoResponseDto aviso(ResultadoEscrita resultado) {
		MovimentacaoResponseDto.AvisoResponseDto aviso = new MovimentacaoResponseDto.AvisoResponseDto();
		aviso.setResultado(resultado);
		aviso.setMensagem(MENSAGEM_PARCIAL);
		return aviso;
	}

}
