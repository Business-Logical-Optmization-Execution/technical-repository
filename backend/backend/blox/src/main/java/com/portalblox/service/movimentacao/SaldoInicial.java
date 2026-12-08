package com.portalblox.service.movimentacao;

import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.Usuario;

/**
 * Saldo inicial confirmado pelo Bling no cadastro de um produto.
 */
public record SaldoInicial(ProdutoCopia produto, Usuario usuario, Integer quantidade, Long blingLancamentoId) {
}
