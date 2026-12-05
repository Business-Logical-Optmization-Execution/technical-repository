package com.portalblox.dto;

import com.portalblox.dto.LeitorDeParametros.Parametro;
import com.portalblox.entity.TipoMovimentacao;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Locale;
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

	private static final String MENSAGEM_TIPO = "Use SALDO_INICIAL, ENTRADA, SAIDA ou AJUSTE.";

	public static MovimentacaoFiltro validar(MovimentacaoConsulta consulta) {
		LeitorDeParametros leitor = new LeitorDeParametros();
		MovimentacaoFiltro filtro = new MovimentacaoFiltro(
				leitor.longPositivo(new Parametro("produtoId", consulta.produtoId())),
				leitor.identificadorInteiro(new Parametro("usuarioId", consulta.usuarioId())),
				tipo(leitor, consulta.tipo()),
				leitor.data(new Parametro("de", consulta.de())),
				leitor.data(new Parametro("ate", consulta.ate())),
				leitor.inteiroPositivo(new Parametro("limite", consulta.limite())));
		leitor.lancarSeHouverErros();
		return filtro;
	}

	private static TipoMovimentacao tipo(LeitorDeParametros leitor, String valor) {
		if (valor == null) {
			return null;
		}
		try {
			TipoMovimentacao tipo = TipoMovimentacao.valueOf(valor.trim().toUpperCase(Locale.ROOT));
			return TIPOS_FILTRO.contains(tipo) ? tipo : leitor.recusar("tipo", MENSAGEM_TIPO);
		}
		catch (IllegalArgumentException excecao) {
			return leitor.recusar("tipo", MENSAGEM_TIPO);
		}
	}

}
