package com.portalblox.entity;

/** O que foi feito, sobre qual alvo e o que mudou (detalhe nulo quando nao se aplica). */
public record EventoAuditoria(AcaoAuditoria acao, AlvoAuditado alvo, String detalhe) {
}
