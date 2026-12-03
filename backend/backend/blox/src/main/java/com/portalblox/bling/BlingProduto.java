package com.portalblox.bling;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BlingProduto(
		Long id,
		String codigo,
		String nome,
		BigDecimal preco,
		String situacao,
		String descricaoCurta,
		String imagemURL,
		String marca,
		String unidade,
		Estoque estoque) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Estoque(Integer minimo, String localizacao, Integer saldoVirtualTotal) {
	}

}
