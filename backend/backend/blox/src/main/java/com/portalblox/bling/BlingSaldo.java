package com.portalblox.bling;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BlingSaldo(
		Produto produto,
		Integer saldoFisicoTotal,
		Integer saldoVirtualTotal) {

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Produto(Long id, String codigo) {
	}

}
