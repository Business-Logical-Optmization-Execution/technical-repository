package com.portalblox.bling;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BlingDeposito(
		Long id,
		String descricao,
		Integer situacao,
		Boolean padrao,
		Boolean desconsiderarSaldo) {
}
