package com.portalblox.service.movimentacao;

import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.SaldoCalculado;

/**
 * Lancamento que o Bling confirmou, com o saldo calculado, pronto para ser registrado no historico.
 */
public record LancamentoConfirmado(ProdutoCopia produto, SaldoCalculado saldo, Long blingLancamentoId) {
}
