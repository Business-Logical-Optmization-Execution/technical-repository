package com.portalblox.dto;

import com.portalblox.entity.SituacaoEstoque;

/**
 * Item da análise: o Produto completo do A.4 mais a situação de estoque.
 */
public class ItemAnaliseResponseDto extends ProdutoResponseDto {

	private SituacaoEstoque situacao;

	public SituacaoEstoque getSituacao() {
		return situacao;
	}

	public void setSituacao(SituacaoEstoque situacao) {
		this.situacao = situacao;
	}

	public static ItemAnaliseResponseDto de(ProdutoResponseDto produto, SituacaoEstoque situacao) {
		ItemAnaliseResponseDto item = new ItemAnaliseResponseDto();
		item.setId(produto.getId());
		item.setSku(produto.getSku());
		item.setNome(produto.getNome());
		item.setPreco(produto.getPreco());
		item.setDescricao(produto.getDescricao());
		item.setMarca(produto.getMarca());
		item.setUnidade(produto.getUnidade());
		item.setFotoUrl(produto.getFotoUrl());
		item.setLocalizacao(produto.getLocalizacao());
		item.setEstoqueMinimo(produto.getEstoqueMinimo());
		item.setEstoqueMinimoEfetivo(produto.getEstoqueMinimoEfetivo());
		item.setQuantidade(produto.getQuantidade());
		item.setAtivo(produto.getAtivo());
		item.setSituacao(situacao);
		return item;
	}

}
