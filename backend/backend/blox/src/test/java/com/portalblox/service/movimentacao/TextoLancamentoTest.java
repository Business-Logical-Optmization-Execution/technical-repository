package com.portalblox.service.movimentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portalblox.entity.MotivoMovimentacao;
import com.portalblox.entity.TipoMovimentacao;
import org.junit.jupiter.api.Test;

class TextoLancamentoTest {

	@Test
	void saidaPorAvariaMostraOMotivoEAObservacao() {
		PedidoValidado pedido = new PedidoValidado(6423817762L, 3, TipoMovimentacao.SAIDA, 1,
				MotivoMovimentacao.AVARIA, "Bolha trincada", null);

		assertEquals("Portal Óttimos · Ronaldo · Avaria · Bolha trincada",
				TextoLancamento.montar(pedido, "Ronaldo"));
	}

	@Test
	void saidaPorOutroMostraOOutro() {
		PedidoValidado pedido = new PedidoValidado(6423817762L, 3, TipoMovimentacao.SAIDA, 1,
				MotivoMovimentacao.OUTRO, "Extraviado na loja", null);

		assertEquals("Portal Óttimos · Ronaldo · Outro · Extraviado na loja",
				TextoLancamento.montar(pedido, "Ronaldo"));
	}

	@Test
	void entradaSoComDocumentoMostraOTipoEODocumento() {
		PedidoValidado pedido = new PedidoValidado(6423817762L, 3, TipoMovimentacao.ENTRADA, 5,
				null, null, "NF 1234");

		assertEquals("Portal Óttimos · Ronaldo · Entrada · NF 1234",
				TextoLancamento.montar(pedido, "Ronaldo"));
	}

	@Test
	void partesVaziasOuEmBrancoSaoOmitidas() {
		PedidoValidado pedido = new PedidoValidado(6423817762L, 3, TipoMovimentacao.ENTRADA, 5,
				null, null, "   ");

		assertEquals("Portal Óttimos · Ronaldo · Entrada", TextoLancamento.montar(pedido, "Ronaldo"));
	}

	@Test
	void nomeDeUsuarioNuloEhOmitido() {
		PedidoValidado pedido = new PedidoValidado(6423817762L, 3, TipoMovimentacao.AJUSTE, 3,
				null, "Contagem de conferência", null);

		assertEquals("Portal Óttimos · Ajuste · Contagem de conferência", TextoLancamento.montar(pedido, null));
	}

	@Test
	void textoAcimaDe255CaracteresEhCortado() {
		String observacao = "x".repeat(400);
		PedidoValidado pedido = new PedidoValidado(6423817762L, 3, TipoMovimentacao.AJUSTE, 3,
				null, observacao, null);

		String texto = TextoLancamento.montar(pedido, "Ronaldo");

		assertEquals(255, texto.length());
		assertTrue(texto.startsWith("Portal Óttimos · Ronaldo · Ajuste · "));
	}

	@Test
	void ajusteUsaORotuloAjuste() {
		PedidoValidado pedido = new PedidoValidado(6423817762L, 3, TipoMovimentacao.AJUSTE, 3,
				null, "Contagem de conferência", null);

		assertEquals("Portal Óttimos · Ronaldo · Ajuste · Contagem de conferência",
				TextoLancamento.montar(pedido, "Ronaldo"));
	}

}
