package com.portalblox.mapper;

import com.portalblox.bling.BlingProduto;
import com.portalblox.dto.ProdutoAtualizacaoRequestDto;
import com.portalblox.dto.ProdutoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Refeito em B4: o produto passa a ser montado a partir do detalhe do Bling,
 * do saldo do deposito padrao e do minimo global. Em B5 tambem monta os corpos
 * de escrita do Portal para o Bling (A.4).
 */
public class ProdutoMapper {

	private static final String UNIDADE_PADRAO = "UN";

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

	/** Corpo do POST /produtos: tipo simples, formato simples e situação ativa (R2). */
	public static Map<String, Object> toBlingCreate(ProdutoRequestDto dto) {
		Map<String, Object> corpo = new LinkedHashMap<>();
		corpo.put("nome", dto.getNome());
		corpo.put("codigo", dto.getSku());
		corpo.put("tipo", "P");
		corpo.put("formato", "S");
		corpo.put("situacao", "A");
		if (dto.getPreco() != null) {
			corpo.put("preco", dto.getPreco());
		}
		corpo.put("unidade", textoOuPadrao(dto.getUnidade(), UNIDADE_PADRAO));
		if (dto.getMarca() != null) {
			corpo.put("marca", dto.getMarca());
		}
		if (dto.getDescricao() != null) {
			corpo.put("descricaoCurta", dto.getDescricao());
		}

		Map<String, Object> estoque = new LinkedHashMap<>();
		estoque.put("minimo", dto.getEstoqueMinimo() == null ? 0 : dto.getEstoqueMinimo());
		if (dto.getLocalizacao() != null) {
			estoque.put("localizacao", dto.getLocalizacao());
		}
		corpo.put("estoque", estoque);

		if (textoOuNulo(dto.getFotoUrl()) != null) {
			corpo.put("midia", midia(dto.getFotoUrl()));
		}
		return corpo;
	}

	/** Corpo do PATCH /produtos/{id}: somente os campos que vieram no corpo (R4). */
	public static Map<String, Object> toBlingPatch(ProdutoAtualizacaoRequestDto dto) {
		Map<String, Object> corpo = new LinkedHashMap<>();
		Map<String, Object> estoque = new LinkedHashMap<>();
		boolean temEstoque = false;

		if (dto.informou("sku")) {
			corpo.put("codigo", dto.getSku());
		}
		if (dto.informou("nome")) {
			corpo.put("nome", dto.getNome());
		}
		if (dto.informou("preco")) {
			corpo.put("preco", dto.getPreco());
		}
		if (dto.informou("descricao")) {
			corpo.put("descricaoCurta", textoOuVazio(dto.getDescricao()));
		}
		if (dto.informou("marca")) {
			corpo.put("marca", textoOuVazio(dto.getMarca()));
		}
		if (dto.informou("unidade")) {
			corpo.put("unidade", textoOuVazio(dto.getUnidade()));
		}
		if (dto.informou("localizacao")) {
			estoque.put("localizacao", textoOuVazio(dto.getLocalizacao()));
			temEstoque = true;
		}
		if (dto.informou("estoqueMinimo")) {
			// Nulo no Portal volta ao mínimo global: o Bling recebe 0 (R4).
			estoque.put("minimo", dto.getEstoqueMinimo() == null ? 0 : dto.getEstoqueMinimo());
			temEstoque = true;
		}
		if (temEstoque) {
			corpo.put("estoque", estoque);
		}
		if (dto.informou("fotoUrl")) {
			corpo.put("midia", midia(dto.getFotoUrl()));
		}
		return corpo;
	}

	private static Map<String, Object> midia(String fotoUrl) {
		Map<String, Object> imagens = new LinkedHashMap<>();
		imagens.put("imagensURL", textoOuNulo(fotoUrl) == null
				? List.of()
				: List.of(Map.of("link", fotoUrl)));
		Map<String, Object> midia = new LinkedHashMap<>();
		midia.put("imagens", imagens);
		return midia;
	}

	private static String textoOuPadrao(String valor, String padrao) {
		return textoOuNulo(valor) == null ? padrao : valor;
	}

	private static String textoOuVazio(String valor) {
		return valor == null ? "" : valor;
	}

	private static String textoOuNulo(String valor) {
		return valor == null || valor.isBlank() ? null : valor;
	}

}
