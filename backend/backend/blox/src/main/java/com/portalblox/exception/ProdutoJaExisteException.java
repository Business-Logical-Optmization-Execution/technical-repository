package com.portalblox.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(code = HttpStatus.CONFLICT)
public class ProdutoJaExisteException extends RuntimeException {

	public ProdutoJaExisteException() {
		this(null);
	}

	public ProdutoJaExisteException(String codigo) {
		super(codigo == null || codigo.isBlank()
				? "Já existe um produto com este código."
				: "Já existe um produto com o código " + codigo + ".");
	}

}
