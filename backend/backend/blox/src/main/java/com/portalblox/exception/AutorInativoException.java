package com.portalblox.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Mesmo status do autor inativo de uma movimentacao. */
@ResponseStatus(code = HttpStatus.UNPROCESSABLE_ENTITY)
public class AutorInativoException extends RuntimeException {

	public AutorInativoException() {
		super("O usuário que fez a ação está inativo.");
	}

}
