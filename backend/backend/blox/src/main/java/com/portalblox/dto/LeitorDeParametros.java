package com.portalblox.dto;

import com.portalblox.exception.ValidacaoException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Converte parametros de consulta e guarda o erro de cada campo. Os erros saem juntos em
 * lancarSeHouverErros. Cada filtro le os proprios enums.
 */
final class LeitorDeParametros {

	record Parametro(String nome, String valor) {
	}

	private static final String MENSAGEM_IDENTIFICADOR = "Use um identificador numérico.";

	private static final String MENSAGEM_INTEIRO = "Use um inteiro maior que zero.";

	private static final String MENSAGEM_DATA = "Use uma data no formato AAAA-MM-DD.";

	private final Map<String, String> erros = new LinkedHashMap<>();

	// O ID do produto e o do Bling (ate 64 bits, como 6423817753): nao cabe em Integer.
	Long longPositivo(Parametro parametro) {
		return numeroPositivo(parametro, MENSAGEM_IDENTIFICADOR);
	}

	Integer identificadorInteiro(Parametro parametro) {
		return inteiroPositivo(parametro, MENSAGEM_IDENTIFICADOR);
	}

	Integer inteiroPositivo(Parametro parametro) {
		return inteiroPositivo(parametro, MENSAGEM_INTEIRO);
	}

	LocalDate data(Parametro parametro) {
		if (parametro.valor() == null) {
			return null;
		}
		try {
			return LocalDate.parse(parametro.valor());
		}
		catch (DateTimeParseException excecao) {
			return recusar(parametro.nome(), MENSAGEM_DATA);
		}
	}

	void lancarSeHouverErros() {
		if (erros.isEmpty()) {
			return;
		}
		throw new ValidacaoException("Confira os filtros informados.", erros);
	}

	private Long numeroPositivo(Parametro parametro, String mensagem) {
		if (parametro.valor() == null) {
			return null;
		}
		if (!parametro.valor().matches("\\d+")) {
			return recusar(parametro.nome(), mensagem);
		}
		try {
			long numero = Long.parseLong(parametro.valor());
			return numero > 0 ? numero : recusar(parametro.nome(), mensagem);
		}
		catch (NumberFormatException excecao) {
			return recusar(parametro.nome(), mensagem);
		}
	}

	Integer inteiroPositivo(Parametro parametro, String mensagem) {
		Long numero = numeroPositivo(parametro, mensagem);
		if (numero == null) {
			return null;
		}
		if (numero > Integer.MAX_VALUE) {
			return recusar(parametro.nome(), mensagem);
		}
		return numero.intValue();
	}

	<T> T recusar(String campo, String mensagem) {
		erros.put(campo, mensagem);
		return null;
	}

}
