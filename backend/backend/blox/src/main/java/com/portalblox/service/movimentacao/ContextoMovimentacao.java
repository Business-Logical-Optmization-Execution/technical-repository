package com.portalblox.service.movimentacao;

import com.portalblox.entity.Usuario;

/**
 * Valores que a movimentacao usa depois da validacao e da leitura do usuario e do deposito.
 */
public record ContextoMovimentacao(PedidoValidado pedido, Usuario usuario, Long depositoId) {
}
