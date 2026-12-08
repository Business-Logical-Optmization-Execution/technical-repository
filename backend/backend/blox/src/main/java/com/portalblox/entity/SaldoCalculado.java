package com.portalblox.entity;

/**
 * Saldo antes e depois de uma operacao de estoque. A variacao e derivada e assinada.
 */
public record SaldoCalculado(int antes, int depois) {

	public int variacao() {
		return depois - antes;
	}

}
