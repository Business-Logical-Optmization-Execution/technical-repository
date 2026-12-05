package com.portalblox.entity;

/**
 * Dados completos de uma movimentacao antes da gravacao. Agrupa os valores que
 * a entidade recebe para que o construtor nao tenha argumentos soltos.
 */
public record DadosMovimentacao(
		ProdutoCopia produto,
		Usuario usuario,
		TipoMovimentacao tipo,
		int quantidade,
		SaldoCalculado saldo,
		MotivoMovimentacao motivo,
		String observacao,
		String documento,
		Long blingLancamentoId) {
}
