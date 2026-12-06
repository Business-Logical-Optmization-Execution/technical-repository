package com.portalblox.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portalblox.bling.BlingProduto;
import com.portalblox.dto.ProdutoResponseDto;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ProdutoMapperTest {

	@Test
	void mapeiaTodosOsCamposDoDetalheDoBling() {
		BlingProduto produto = new BlingProduto(6423817762L, "000402", "Nível de Alumínio 60 cm",
				new BigDecimal("49.9"), "A", "Nível com três bolhas",
				"https://exemplo.local/nivel.jpg", "Ferragens Óttimos", "UN",
				new BlingProduto.Estoque(3, "D2", 99));

		ProdutoResponseDto dto = ProdutoMapper.toResponseDto(produto, 2, 5);

		assertEquals(6423817762L, dto.getId());
		assertEquals("000402", dto.getSku());
		assertEquals("Nível de Alumínio 60 cm", dto.getNome());
		assertEquals(new BigDecimal("49.9"), dto.getPreco());
		assertEquals("Nível com três bolhas", dto.getDescricao());
		assertEquals("Ferragens Óttimos", dto.getMarca());
		assertEquals("UN", dto.getUnidade());
		assertEquals("https://exemplo.local/nivel.jpg", dto.getFotoUrl());
		assertEquals("D2", dto.getLocalizacao());
		assertEquals(3, dto.getEstoqueMinimo());
		assertEquals(3, dto.getEstoqueMinimoEfetivo());
		assertEquals(2, dto.getQuantidade());
		assertTrue(dto.getAtivo());
	}

	@Test
	void preservaOsZerosIniciaisDoSku() {
		BlingProduto produto = new BlingProduto(1L, "000402", "Produto", BigDecimal.ONE, "A",
				null, null, null, "UN", new BlingProduto.Estoque(1, "A1", 0));

		ProdutoResponseDto dto = ProdutoMapper.toResponseDto(produto, 0, 5);

		assertEquals("000402", dto.getSku());
	}

	@Test
	void camposVaziosViramNuloEMinimoZeroUsaOMinimoGlobal() {
		BlingProduto produto = new BlingProduto(2L, "000105", "Broca 8 mm", BigDecimal.TEN, "I",
				null, "", null, "UN", new BlingProduto.Estoque(0, "", 0));

		ProdutoResponseDto dto = ProdutoMapper.toResponseDto(produto, 0, 5);

		assertNull(dto.getFotoUrl());
		assertNull(dto.getLocalizacao());
		assertNull(dto.getEstoqueMinimo());
		assertEquals(5, dto.getEstoqueMinimoEfetivo());
		assertEquals(0, dto.getQuantidade());
		assertFalse(dto.getAtivo());
	}

	@Test
	void estoqueAusenteNaoQuebraEAplicaOMinimoGlobal() {
		BlingProduto produto = new BlingProduto(3L, "000203", "Arruela Lisa 1/4", BigDecimal.ONE, null,
				null, null, null, "UN", null);

		ProdutoResponseDto dto = ProdutoMapper.toResponseDto(produto, 20, 7);

		assertNull(dto.getLocalizacao());
		assertNull(dto.getEstoqueMinimo());
		assertEquals(7, dto.getEstoqueMinimoEfetivo());
		assertFalse(dto.getAtivo());
	}

	@Test
	void quantidadeAusenteViraZero() {
		BlingProduto produto = new BlingProduto(4L, "000106", "Produto", BigDecimal.ONE, "A",
				null, null, null, "UN", new BlingProduto.Estoque(null, null, 0));

		ProdutoResponseDto dto = ProdutoMapper.toResponseDto(produto, null, 5);

		assertEquals(0, dto.getQuantidade());
		assertEquals(5, dto.getEstoqueMinimoEfetivo());
	}

}
