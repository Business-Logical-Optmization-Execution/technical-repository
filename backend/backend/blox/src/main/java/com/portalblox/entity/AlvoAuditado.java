package com.portalblox.entity;

/**
 * Sobre o que a acao foi feita. O ID e Long porque o de produto vem do Bling;
 * a configuracao da loja nao tem ID.
 */
public record AlvoAuditado(AlvoAuditoria tipo, Long id, String descricao) {

	private static final String DESCRICAO_CONFIGURACAO = "Configurações";

	public static AlvoAuditado usuario(Usuario usuario) {
		return new AlvoAuditado(AlvoAuditoria.USUARIO, usuario.getId().longValue(), usuario.getNome());
	}

	public static AlvoAuditado configuracao() {
		return new AlvoAuditado(AlvoAuditoria.CONFIGURACAO, null, DESCRICAO_CONFIGURACAO);
	}

	public static AlvoAuditado produto(ProdutoCopia produto) {
		String descricao = produto.sku() + " – " + produto.nome();
		return new AlvoAuditado(AlvoAuditoria.PRODUTO, produto.id(), descricao);
	}

}
