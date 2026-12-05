package com.portalblox.dto;

import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.exception.ValidacaoException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Filtros de GET /movimentacoes ja convertidos. Os parametros chegam como texto para
 * que todos os invalidos sejam reunidos em uma unica resposta 400.
 */
public record MovimentacaoFiltro(
		Long produtoId,
		Integer usuarioId,
		TipoMovimentacao tipo,
		LocalDate de,
		LocalDate ate,
		Integer limite) {

	private static final Set<TipoMovimentacao> TIPOS_FILTRO = EnumSet.of(
			TipoMovimentacao.SALDO_INICIAL, TipoMovimentacao.ENTRADA,
			TipoMovimentacao.SAIDA, TipoMovimentacao.AJUSTE);

	public static MovimentacaoFiltro validar(MovimentacaoConsulta consulta) {
		LeitorDeParametros leitor = new LeitorDeParametros();
		MovimentacaoFiltro filtro = new MovimentacaoFiltro(
				leitor.longPositivo(new Parametro("produtoId", consulta.produtoId())),
				leitor.identificadorInteiro(new Parametro("usuarioId", consulta.usuarioId())),
				leitor.tipo(consulta.tipo()),
				leitor.data(new Parametro("de", consulta.de())),
				leitor.data(new Parametro("ate", consulta.ate())),
				leitor.inteiroPositivo(new Parametro("limite", consulta.limite())));
		leitor.lancarSeHouverErros();
		return filtro;
	}

	private record Parametro(String nome, String valor) {
	}

	/**
	 * Converte cada parametro e guarda o erro do campo. Os erros saem juntos em lancarSeHouverErros.
	 */
	private static final class LeitorDeParametros {

		private static final String MENSAGEM_IDENTIFICADOR = "Use um identificador numérico.";

		private static final String MENSAGEM_INTEIRO = "Use um inteiro maior que zero.";

		private static final String MENSAGEM_TIPO = "Use SALDO_INICIAL, ENTRADA, SAIDA ou AJUSTE.";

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

		TipoMovimentacao tipo(String valor) {
			if (valor == null) {
				return null;
			}
			try {
				TipoMovimentacao tipo = TipoMovimentacao.valueOf(valor.trim().toUpperCase(Locale.ROOT));
				return TIPOS_FILTRO.contains(tipo) ? tipo : recusar("tipo", MENSAGEM_TIPO);
			}
			catch (IllegalArgumentException excecao) {
				return recusar("tipo", MENSAGEM_TIPO);
			}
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

		private Integer inteiroPositivo(Parametro parametro, String mensagem) {
			Long numero = numeroPositivo(parametro, mensagem);
			if (numero == null) {
				return null;
			}
			if (numero > Integer.MAX_VALUE) {
				return recusar(parametro.nome(), mensagem);
			}
			return numero.intValue();
		}

		private <T> T recusar(String campo, String mensagem) {
			erros.put(campo, mensagem);
			return null;
		}

	}

}
