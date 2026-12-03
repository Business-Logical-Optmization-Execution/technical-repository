package com.portalblox.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Não há depósito ativo marcado como padrão no Bling. Nunca escolhemos outro
 * depósito como substituto.
 */
@ResponseStatus(code = HttpStatus.BAD_GATEWAY)
public class DepositoPadraoNaoConfiguradoException extends RuntimeException {

	public DepositoPadraoNaoConfiguradoException() {
		super("Nenhum depósito padrão configurado no Bling.");
	}

}
