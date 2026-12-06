package com.portalblox.service.usuario;

import com.portalblox.entity.Usuario;

/** `dados` traz so os campos editaveis; senha e estado ativo sao preservados. */
public record AlteracaoUsuario(Integer id, Usuario dados, Integer perfilAcessoId) {
}
