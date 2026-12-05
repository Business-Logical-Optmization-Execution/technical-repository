package com.portalblox.bling;

import java.util.List;

public class BlingException extends RuntimeException {

	public enum Tipo {
		VALIDACAO,
		AUTENTICACAO,
		NAO_ENCONTRADO,
		COTA,
		INDISPONIVEL,
		SEM_CONFIRMACAO,
		ERRO
	}

	private final Tipo tipo;

	private final List<Campo> campos;

	public BlingException(Tipo tipo, String mensagem) {
		this(tipo, mensagem, List.of());
	}

	public BlingException(Tipo tipo, String mensagem, List<Campo> campos) {
		super(mensagem);
		this.tipo = tipo;
		this.campos = campos == null ? List.of() : List.copyOf(campos);
	}

	public Tipo getTipo() { return tipo; }

	public List<Campo> getCampos() { return campos; }

	public record Campo(String campo, String mensagem) {
	}

}
