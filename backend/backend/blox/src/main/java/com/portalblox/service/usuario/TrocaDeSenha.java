package com.portalblox.service.usuario;

/** Sem `senhaAtual` a senha e redefinida sem conferencia. */
public record TrocaDeSenha(Integer id, String senhaAtual, String novaSenha) {

	@Override
	public String toString() {
		return "TrocaDeSenha[id=" + id + "]";
	}

}
