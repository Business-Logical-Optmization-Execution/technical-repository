package com.portalblox.exception;

/**
 * Tempo esgotado depois de enviar a criação do produto ao Bling. O cadastro
 * pode ter sido aplicado, então a resposta é 503 INCERTO com o SKU (A.1).
 */
public class EscritaBlingIncertaComSkuException extends RuntimeException {

	private final String sku;

	public EscritaBlingIncertaComSkuException(String sku) {
		super("O Bling não confirmou o cadastro. Confira o código antes de cadastrar de novo.");
		this.sku = sku;
	}

	public String getSku() {
		return sku;
	}

}
