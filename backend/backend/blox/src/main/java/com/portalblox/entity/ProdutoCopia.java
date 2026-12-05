package com.portalblox.entity;

/**
 * Copia do produto no momento da operacao: ID do Bling, codigo e nome.
 * Gravada na movimentacao para que o historico nao mude se o produto for renomeado.
 */
public record ProdutoCopia(Long id, String sku, String nome) {
}
