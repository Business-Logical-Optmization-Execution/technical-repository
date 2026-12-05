package com.portalblox.service.movimentacao;

import com.portalblox.entity.SaldoCalculado;
import com.portalblox.entity.TipoMovimentacao;

/**
 * Operacao de estoque no Bling: codigo enviado em POST /estoques e calculo do saldo depois.
 */
public enum OperacaoEstoque {

	ENTRADA("E") {
		@Override
		int calcularDepois(int antes, int quantidade) {
			return antes + quantidade;
		}
	},

	SAIDA("S") {
		@Override
		int calcularDepois(int antes, int quantidade) {
			return antes - quantidade;
		}
	},

	BALANCO("B") {
		@Override
		int calcularDepois(int antes, int quantidade) {
			return quantidade;
		}
	};

	private final String codigoBling;

	OperacaoEstoque(String codigoBling) {
		this.codigoBling = codigoBling;
	}

	public String codigoBling() {
		return codigoBling;
	}

	public SaldoCalculado calcularSaldo(int antes, int quantidade) {
		return new SaldoCalculado(antes, calcularDepois(antes, quantidade));
	}

	abstract int calcularDepois(int antes, int quantidade);

	public static OperacaoEstoque de(TipoMovimentacao tipo) {
		return switch (tipo) {
			case ENTRADA -> ENTRADA;
			case SAIDA -> SAIDA;
			case AJUSTE -> BALANCO;
			case SALDO_INICIAL -> throw new IllegalArgumentException(
					"SALDO_INICIAL não é lançado no Bling; use o registro de saldo inicial.");
		};
	}

}
