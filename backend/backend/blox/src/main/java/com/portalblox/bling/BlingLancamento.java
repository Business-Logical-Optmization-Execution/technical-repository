package com.portalblox.bling;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Resposta de POST /estoques: { "data": { "id": ... } }.
 * O corpo enviado é montado pelo próprio {@link BlingClient}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BlingLancamento(Long id) {
}
