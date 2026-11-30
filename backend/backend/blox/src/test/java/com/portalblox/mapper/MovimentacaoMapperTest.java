package com.portalblox.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.portalblox.dto.MovimentacaoResponseDto;
import com.portalblox.entity.MovimentacaoEstoque;
import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.entity.Usuario;
import org.junit.jupiter.api.Test;

class MovimentacaoMapperTest {

	@Test
	void montaOProdutoAPartirDaCopiaGravadaComIdGrandeESaldoNegativo() {
		Usuario usuario = new Usuario();
		usuario.setId(3);
		usuario.setNome("Ronaldo");
		MovimentacaoEstoque movimentacao = new MovimentacaoEstoque(
				6423817753L, "000103", "Broca Aço Rápido 5 mm", usuario,
				TipoMovimentacao.AJUSTE, 0, 1, -1, 0,
				null, "Contagem de conferência do saldo", null, 9011L);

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
	void entradaDoSeedTemOProdutoDaCopiaESemOrigem() {
		Usuario usuario = new Usuario();
		usuario.setId(3);
		usuario.setNome("Ronaldo");
		MovimentacaoEstoque movimentacao = new MovimentacaoEstoque(
				6423817762L, "000402", "Nível de Alumínio 60 cm", usuario,
				TipoMovimentacao.ENTRADA, 2, 2, 0, 2,
				null, null, "NF 12345", null);

		MovimentacaoResponseDto dto = MovimentacaoMapper.toResponseDto(movimentacao);

		assertEquals(6423817762L, dto.getProduto().getId());
		assertEquals("000402", dto.getProduto().getSku());
		assertEquals("Nível de Alumínio 60 cm", dto.getProduto().getNome());
		assertEquals("NF 12345", dto.getDocumento());
		assertEquals(2, dto.getQuantidade());
	}

}
