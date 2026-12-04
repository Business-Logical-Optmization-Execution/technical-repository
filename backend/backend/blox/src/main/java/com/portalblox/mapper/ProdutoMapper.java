package com.portalblox.mapper;

import com.portalblox.bling.BlingProduto;
import com.portalblox.dto.ProdutoResponseDto;

/**
 * Refeito em B4: o produto passa a ser montado a partir do detalhe do Bling,
 * do saldo do deposito padrao e do minimo global. Os metodos que dependiam da
 * entidade local `Produto` sairam no B3.
 */
public class ProdutoMapper {

	public static ProdutoResponseDto toResponseDto(BlingProduto produto, Integer quantidade,
			int estoqueMinimoGlobal) {
		ProdutoResponseDto dto = new ProdutoResponseDto();
		dto.setId(produto.id());
		dto.setSku(produto.codigo());
		dto.setNome(produto.nome());
		dto.setPreco(produto.preco());
		dto.setDescricao(produto.descricaoCurta());
		dto.setMarca(produto.marca());
		dto.setUnidade(produto.unidade());
		dto.setFotoUrl(textoOuNulo(produto.imagemURL()));

		BlingProduto.Estoque estoque = produto.estoque();
		Integer estoqueMinimo = estoque == null || estoque.minimo() == null || estoque.minimo() == 0
				? null
				: estoque.minimo();
		dto.setLocalizacao(estoque == null ? null : textoOuNulo(estoque.localizacao()));
		dto.setEstoqueMinimo(estoqueMinimo);
		dto.setEstoqueMinimoEfetivo(estoqueMinimo == null ? estoqueMinimoGlobal : estoqueMinimo);
		dto.setQuantidade(quantidade == null ? 0 : quantidade);
		dto.setAtivo("A".equals(produto.situacao()));
		return dto;
	}

	private static String textoOuNulo(String valor) {
		return valor == null || valor.isBlank() ? null : valor;
	}

}
