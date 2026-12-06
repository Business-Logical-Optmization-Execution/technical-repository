package com.portalblox.service.auditoria;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Monta o detalhe da auditoria de uma edicao: so os campos que mudaram. */
public class DetalheAlteracao {

	private final List<String> linhas = new ArrayList<>();

	public record Campo(String nome, Object antes, Object depois) {
	}

	public DetalheAlteracao comparar(Campo campo) {
		if (!Objects.equals(campo.antes(), campo.depois())) {
			linhas.add(campo.nome() + ": " + campo.antes() + " → " + campo.depois());
		}
		return this;
	}

	/** Nulo quando nada mudou. */
	public String texto() {
		return linhas.isEmpty() ? null : String.join("; ", linhas);
	}

}
