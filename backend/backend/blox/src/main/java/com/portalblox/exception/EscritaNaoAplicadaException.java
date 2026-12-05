package com.portalblox.exception;

/**
 * Recusa antes de qualquer efeito no Bling: a causa diz o status e a mensagem da
 * resposta, e o handler acrescenta resultado NAO_APLICADO.
 */
public class EscritaNaoAplicadaException extends RuntimeException {

	private final RuntimeException causa;

	public EscritaNaoAplicadaException(RuntimeException causa) {
		super(causa.getMessage(), causa);
		this.causa = causa;
	}

	public RuntimeException getCausa() {
		return causa;
	}

}
