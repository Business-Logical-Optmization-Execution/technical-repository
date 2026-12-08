package com.portalblox.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(code = HttpStatus.UNPROCESSABLE_ENTITY)
public class ProdutoJaInativoException extends RuntimeException {

	public ProdutoJaInativoException() {
		this(null);
	}

	public ProdutoJaInativoException(String nome) {
		super(nome == null || nome.isBlank()
				? "Produto já está inativo."
				: nome + " já está inativa.");
	}

}
