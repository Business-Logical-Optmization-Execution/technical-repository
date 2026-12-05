package com.portalblox.service.movimentacao;

import com.portalblox.entity.MotivoMovimentacao;
import com.portalblox.entity.SaldoCalculado;
import com.portalblox.entity.TipoMovimentacao;

/**
 * Pedido depois da validacao: tipo convertido, quantidade garantida e observacao normalizada.
 */
public record PedidoValidado(
		Long produtoId,
		Integer usuarioId,
		TipoMovimentacao tipo,
		int quantidade,
		MotivoMovimentacao motivo,
		String observacao,
		String documento) {

	public OperacaoEstoque operacao() {
		return OperacaoEstoque.de(tipo);
	}

	/** Saldo depois desta movimentacao a partir do saldo fisico lido antes do lancamento (D4). */
	public SaldoCalculado calcularSaldo(int antes) {
		return operacao().calcularSaldo(antes, quantidade);
	}

}
