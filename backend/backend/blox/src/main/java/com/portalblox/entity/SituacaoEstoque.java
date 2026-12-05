package com.portalblox.entity;

/**
 * Situação de estoque de um produto, calculada a partir do saldo físico e do
 * mínimo efetivo. As classes são exclusivas: cada produto cai em exatamente uma.
 */
public enum SituacaoEstoque {

	NEGATIVO(0),
	ZERADO(1),
	BAIXO(2),
	OK(3);

	private final int ordem;

	SituacaoEstoque(int ordem) {
		this.ordem = ordem;
	}

	public int getOrdem() {
		return ordem;
	}

	/** OK não entra na análise: a lista mostra só o que exige atenção. */
	public boolean entraNaAnalise() {
		return this != OK;
	}

	/**
	 * Classificação única usada pela análise, pelo Dashboard e pelas Configurações.
	 * Quantidade igual ao mínimo é BAIXO.
	 */
	public static SituacaoEstoque classificar(int quantidade, int estoqueMinimoEfetivo) {
		if (quantidade < 0) {
			return NEGATIVO;
		}
		if (quantidade == 0) {
			return ZERADO;
		}
		if (quantidade <= estoqueMinimoEfetivo) {
			return BAIXO;
		}
		return OK;
	}

}
