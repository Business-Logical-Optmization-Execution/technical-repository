package com.portalblox.service.movimentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.portalblox.entity.SaldoCalculado;
import com.portalblox.entity.TipoMovimentacao;
import org.junit.jupiter.api.Test;

class OperacaoEstoqueTest {

	@Test
	void entradaSomaAQuantidadeAoSaldo() {
		SaldoCalculado saldo = pedido(TipoMovimentacao.ENTRADA, 5).calcularSaldo(2);

		assertEquals(7, saldo.depois());
		assertEquals(5, saldo.variacao());
	}

	@Test
	void saidaSubtraiAQuantidadeDoSaldo() {
		SaldoCalculado saldo = pedido(TipoMovimentacao.SAIDA, 1).calcularSaldo(2);

		assertEquals(1, saldo.depois());
		assertEquals(-1, saldo.variacao());
	}

	@Test
	void balancoSubstituiOSaldoPelaQuantidadeContada() {
		SaldoCalculado saldo = pedido(TipoMovimentacao.AJUSTE, 0).calcularSaldo(-1);

		assertEquals(0, saldo.depois());
		assertEquals(1, saldo.variacao());
	}

	@Test
	void cadaOperacaoTemOCodigoDoBling() {
		assertEquals("E", OperacaoEstoque.de(TipoMovimentacao.ENTRADA).codigoBling());
		assertEquals("S", OperacaoEstoque.de(TipoMovimentacao.SAIDA).codigoBling());
		assertEquals("B", OperacaoEstoque.de(TipoMovimentacao.AJUSTE).codigoBling());
	}

	@Test
	void saldoInicialNaoEhLancadoNoBling() {
		assertThrows(IllegalArgumentException.class,
				() -> OperacaoEstoque.de(TipoMovimentacao.SALDO_INICIAL));
	}

	private PedidoValidado pedido(TipoMovimentacao tipo, int quantidade) {
		return new PedidoValidado(6423817762L, 3, tipo, quantidade, null, null, null);
	}

}
