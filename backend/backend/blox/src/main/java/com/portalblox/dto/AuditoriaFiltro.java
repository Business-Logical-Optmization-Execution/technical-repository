package com.portalblox.dto;

import com.portalblox.dto.LeitorDeParametros.Parametro;
import com.portalblox.entity.AcaoAuditoria;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** Filtros de GET /auditoria ja convertidos (Apendice A.11). */
public record AuditoriaFiltro(
		Integer usuarioId,
		AcaoAuditoria acao,
		LocalDate de,
		LocalDate ate,
		int limite) {

	private static final int LIMITE_PADRAO = 25;

	private static final int LIMITE_MAXIMO = 100;

	private static final String MENSAGEM_LIMITE = "Use um inteiro de 1 a " + LIMITE_MAXIMO + ".";

	private static final String MENSAGEM_ACAO = "Use " + Arrays.stream(AcaoAuditoria.values())
			.map(Enum::name)
			.collect(Collectors.joining(", ")) + ".";

	public static AuditoriaFiltro validar(AuditoriaConsulta consulta) {
		LeitorDeParametros leitor = new LeitorDeParametros();
		AuditoriaFiltro filtro = new AuditoriaFiltro(
				leitor.identificadorInteiro(new Parametro("usuarioId", consulta.usuarioId())),
				acao(leitor, consulta.acao()),
				leitor.data(new Parametro("de", consulta.de())),
				leitor.data(new Parametro("ate", consulta.ate())),
				limite(leitor, consulta.limite()));
		leitor.lancarSeHouverErros();
		return filtro;
	}

	private static AcaoAuditoria acao(LeitorDeParametros leitor, String valor) {
		if (valor == null) {
			return null;
		}
		try {
			return AcaoAuditoria.valueOf(valor.trim().toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException excecao) {
			return leitor.recusar("acao", MENSAGEM_ACAO);
		}
	}

	/** Um limite invalido ja fica registrado no leitor; o valor devolvido nao chega a ser usado. */
	private static int limite(LeitorDeParametros leitor, String valor) {
		Integer limite = leitor.inteiroPositivo(new Parametro("limite", valor), MENSAGEM_LIMITE);
		if (limite == null) {
			return LIMITE_PADRAO;
		}
		if (limite > LIMITE_MAXIMO) {
			leitor.recusar("limite", MENSAGEM_LIMITE);
		}
		return limite;
	}

}
