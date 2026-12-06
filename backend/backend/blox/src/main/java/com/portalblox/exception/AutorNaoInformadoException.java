package com.portalblox.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Acao auditada sem um X-Usuario-Id utilizavel (A.2). */
@ResponseStatus(code = HttpStatus.BAD_REQUEST)
public class AutorNaoInformadoException extends RuntimeException {

	public AutorNaoInformadoException() {
		super("Informe o usuário que fez a ação.");
	}

}
