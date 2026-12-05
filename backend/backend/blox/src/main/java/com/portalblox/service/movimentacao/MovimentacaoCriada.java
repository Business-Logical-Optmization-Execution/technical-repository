package com.portalblox.service.movimentacao;

import com.portalblox.dto.ResultadoEscrita;
import com.portalblox.entity.DadosMovimentacao;
import com.portalblox.entity.MovimentacaoEstoque;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Resultado de uma movimentacao criada: gravada no historico, ou confirmada no Bling
 * mas nao gravada (aviso PARCIAL, D10).
 */
public record MovimentacaoCriada(
		MovimentacaoEstoque gravada,
		DadosMovimentacao naoGravada,
		LocalDateTime criadoEm,
		ResultadoEscrita aviso) {

	public static MovimentacaoCriada registrada(MovimentacaoEstoque gravada) {
		return new MovimentacaoCriada(gravada, null, gravada.getCriadoEm(), null);
	}

	public static MovimentacaoCriada parcial(DadosMovimentacao naoGravada) {
		return new MovimentacaoCriada(null, naoGravada,
				LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), ResultadoEscrita.PARCIAL);
	}

}
