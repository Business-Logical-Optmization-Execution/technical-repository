package com.portalblox.dto;

/**
 * Resultado de uma escrita que fala com o Bling (A.1).
 * NAO_APLICADO: nada foi feito; INCERTO: o pedido saiu e nao houve confirmacao;
 * PARCIAL: o Bling confirmou, mas um passo seguinte do Portal falhou.
 */
public enum ResultadoEscrita {
	NAO_APLICADO,
	INCERTO,
	PARCIAL
}
