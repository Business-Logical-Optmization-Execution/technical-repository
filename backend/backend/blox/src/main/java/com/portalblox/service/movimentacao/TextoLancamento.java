package com.portalblox.service.movimentacao;

import com.portalblox.entity.MotivoMovimentacao;
import com.portalblox.entity.TipoMovimentacao;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Texto de observacoes enviado ao Bling no lancamento de estoque (D7).
 * Formato: Portal Óttimos · usuario · rotulo · observacao · documento, sem partes vazias e com no maximo 255 caracteres.
 */
public final class TextoLancamento {

	private static final String PREFIXO = "Portal Óttimos";

	private static final String SEPARADOR = " · ";

	private static final int LIMITE = 255;

	private TextoLancamento() {
	}

	public static String montar(PedidoValidado pedido, String nomeUsuario) {
		return cortarEm255(juntarSemVazios(Arrays.asList(
				PREFIXO, nomeUsuario, rotulo(pedido), pedido.observacao(), pedido.documento())));
	}

	private static String juntarSemVazios(List<String> partes) {
		return partes.stream()
				.filter(parte -> parte != null && !parte.isBlank())
				.map(String::trim)
				.collect(Collectors.joining(SEPARADOR));
	}

	private static String cortarEm255(String texto) {
		if (texto.length() <= LIMITE) {
			return texto;
		}
		return texto.substring(0, LIMITE);
	}

	private static String rotulo(PedidoValidado pedido) {
		if (pedido.tipo() == TipoMovimentacao.SAIDA && pedido.motivo() != null) {
			return rotuloDoMotivo(pedido.motivo());
		}
		return rotuloDoTipo(pedido.tipo());
	}

	private static String rotuloDoMotivo(MotivoMovimentacao motivo) {
		return switch (motivo) {
			case AVARIA -> "Avaria";
			case OUTRO -> "Outro";
		};
	}

	private static String rotuloDoTipo(TipoMovimentacao tipo) {
		return switch (tipo) {
			case ENTRADA -> "Entrada";
			case SAIDA -> "Saída";
			case AJUSTE -> "Ajuste";
			case SALDO_INICIAL -> "Saldo inicial";
		};
	}

}
