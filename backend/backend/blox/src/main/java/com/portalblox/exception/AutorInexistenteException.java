package com.portalblox.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** 400, e nao 404, para nao confundir o autor com o recurso da rota. */
@ResponseStatus(code = HttpStatus.BAD_REQUEST)
public class AutorInexistenteException extends RuntimeException {

	public AutorInexistenteException() {
		super("O usuário que fez a ação não existe.");
	}

}
