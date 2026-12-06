package com.portalblox.service.movimentacao;

import com.portalblox.dto.MovimentacaoRequestDto;

/**
 * Pedido de movimentacao como chegou da API, ainda sem conversao de tipo e motivo.
 * usuarioCabecalho e o texto de X-Usuario-Id quando o cabecalho veio; nulo quando ausente.
 * Chega como texto para que um valor nao numerico vire erro de campo com resultado NAO_APLICADO.
 */
public record PedidoMovimentacao(
		Long produtoId,
		Integer usuarioId,
		String usuarioCabecalho,
		String tipo,
		Integer quantidade,
		String motivo,
		String observacao,
		String documento) {

	public static PedidoMovimentacao de(MovimentacaoRequestDto dto, String usuarioCabecalho) {
		return new PedidoMovimentacao(dto.getProdutoId(), dto.getUsuarioId(), usuarioCabecalho,
				dto.getTipo(), dto.getQuantidade(), dto.getMotivo(), dto.getObservacao(), dto.getDocumento());
	}

}
