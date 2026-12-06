package com.portalblox.exception;

/**
 * O pedido de escrita saiu para o Bling e nao houve confirmacao: nao se sabe se
 * foi aplicado. Nunca deve ser repetido automaticamente.
 */
public class EscritaBlingIncertaException extends RuntimeException {

	private final Long produtoId;

	public EscritaBlingIncertaException(Long produtoId) {
		super("O Bling não confirmou o lançamento.");
		this.produtoId = produtoId;
	}

	public Long getProdutoId() {
		return produtoId;
	}

}
