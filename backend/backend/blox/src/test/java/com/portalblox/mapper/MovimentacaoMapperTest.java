package com.portalblox.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.portalblox.dto.MovimentacaoResponseDto;
import com.portalblox.dto.ResultadoEscrita;
import com.portalblox.entity.DadosMovimentacao;
import com.portalblox.entity.MovimentacaoEstoque;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.SaldoCalculado;
import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.entity.Usuario;
import com.portalblox.service.movimentacao.MovimentacaoCriada;
import org.junit.jupiter.api.Test;

class MovimentacaoMapperTest {

	@Test
	void montaOProdutoAPartirDaCopiaGravadaComIdGrandeESaldoNegativo() {
		Usuario usuario = new Usuario();
		usuario.setId(3);
		usuario.setNome("Ronaldo");
		MovimentacaoEstoque movimentacao = new MovimentacaoEstoque(new DadosMovimentacao(
				new ProdutoCopia(6423817753L, "000103", "Broca Aço Rápido 5 mm"), usuario,
				TipoMovimentacao.AJUSTE, 0, new SaldoCalculado(-1, 0),
				null, "Contagem de conferência do saldo", null, 9011L));

		MovimentacaoResponseDto dto = MovimentacaoMapper.toResponseDto(movimentacao);

		assertNotNull(dto.getProduto());
		assertEquals(6423817753L, dto.getProduto().getId());
		assertEquals("000103", dto.getProduto().getSku());
		assertEquals("Broca Aço Rápido 5 mm", dto.getProduto().getNome());
		assertEquals(-1, dto.getQuantidadeAntes());
		assertEquals(0, dto.getQuantidadeDepois());
		assertEquals(1, dto.getQuantidade());
		assertEquals(TipoMovimentacao.AJUSTE, dto.getTipo());
		assertEquals(3, dto.getUsuario().getId());
		assertEquals("Ronaldo", dto.getUsuario().getNome());
	}

	@Test
	void respostaGravadaTrazOBlingLancamentoIdEMaisNenhumAviso() {
		MovimentacaoEstoque movimentacao = new MovimentacaoEstoque(new DadosMovimentacao(
				new ProdutoCopia(6423817762L, "000402", "Nível de Alumínio 60 cm"), usuarioRonaldo(),
				TipoMovimentacao.ENTRADA, 5, new SaldoCalculado(2, 7),
				null, null, null, 9011L));

		MovimentacaoResponseDto dto = MovimentacaoMapper.toResponseDto(
				MovimentacaoCriada.registrada(movimentacao));

		assertEquals(9011L, dto.getBlingLancamentoId());
		assertNull(dto.getAviso());
	}

	@Test
	void parcialTrazIdNuloBlingLancamentoIdEAvisoPorque() {
		DadosMovimentacao naoGravada = new DadosMovimentacao(
				new ProdutoCopia(6423817762L, "000402", "Nível de Alumínio 60 cm"), usuarioRonaldo(),
				TipoMovimentacao.ENTRADA, 5, new SaldoCalculado(2, 7),
				null, null, null, 9011L);

		MovimentacaoResponseDto dto = MovimentacaoMapper.toResponseDto(MovimentacaoCriada.parcial(naoGravada));

		assertNull(dto.getId());
		assertEquals(9011L, dto.getBlingLancamentoId());
		assertEquals(2, dto.getQuantidadeAntes());
		assertEquals(7, dto.getQuantidadeDepois());
		assertEquals(5, dto.getQuantidade());
		assertEquals(6423817762L, dto.getProduto().getId());
		assertEquals("Ronaldo", dto.getUsuario().getNome());
		assertEquals(ResultadoEscrita.PARCIAL, dto.getAviso().getResultado());
		assertEquals("Lançado no Bling, mas o histórico do Portal não foi gravado. Não registre de novo.",
				dto.getAviso().getMensagem());
	}

	private static Usuario usuarioRonaldo() {
		Usuario usuario = new Usuario();
		usuario.setId(3);
		usuario.setNome("Ronaldo");
		return usuario;
	}

	@Test
	void entradaDoSeedTemOProdutoDaCopiaESemOrigem() {
		Usuario usuario = new Usuario();
		usuario.setId(3);
		usuario.setNome("Ronaldo");
		MovimentacaoEstoque movimentacao = new MovimentacaoEstoque(new DadosMovimentacao(
				new ProdutoCopia(6423817762L, "000402", "Nível de Alumínio 60 cm"), usuario,
				TipoMovimentacao.ENTRADA, 2, new SaldoCalculado(0, 2),
				null, null, "NF 12345", null));

		MovimentacaoResponseDto dto = MovimentacaoMapper.toResponseDto(movimentacao);

		assertEquals(6423817762L, dto.getProduto().getId());
		assertEquals("000402", dto.getProduto().getSku());
		assertEquals("Nível de Alumínio 60 cm", dto.getProduto().getNome());
		assertEquals("NF 12345", dto.getDocumento());
		assertEquals(2, dto.getQuantidade());
	}

}
