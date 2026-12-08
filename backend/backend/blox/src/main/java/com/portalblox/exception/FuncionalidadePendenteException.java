package com.portalblox.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Funcionalidade que depende do Bling e ainda nao foi refeita. Responde 501 com
 * a mensagem indicando o exercicio que a entrega.
 *
 * <p>A anotacao usa {@code code =}: o GlobalExceptionHandler le o atributo
 * {@code code()} por reflexao simples, entao a forma {@code @ResponseStatus(HttpStatus...)},
 * que preenche {@code value}, resultaria em 500.
 */
@ResponseStatus(code = HttpStatus.NOT_IMPLEMENTED)
public class FuncionalidadePendenteException extends RuntimeException {

	public FuncionalidadePendenteException(String exercicio) {
		super("Disponível após o exercício " + exercicio + ".");
	}

}
