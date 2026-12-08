package com.portalblox.service.movimentacao;

/**
 * Identifica o que uma movimentacao trava: um produto em um deposito.
 */
public record ChaveTrava(Long depositoId, Long produtoId) {
}
