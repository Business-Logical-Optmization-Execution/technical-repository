package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.portalblox.bling.BlingProduto;
import com.portalblox.dto.ItemAnaliseResponseDto;
import com.portalblox.entity.SituacaoEstoque;
import com.portalblox.exception.ValidacaoException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnaliseEstoqueServiceTest {

	private static final int MINIMO_GLOBAL = 5;

	@Mock
	private CatalogoService catalogoService;

	@Mock
	private ConfiguracaoService configuracaoService;

	@InjectMocks
	private AnaliseEstoqueService analiseEstoqueService;

	@Test
	void classificaNegativoZeradoBaixoEIgualAoMinimo() {
		assertEquals(SituacaoEstoque.NEGATIVO, SituacaoEstoque.classificar(-1, 3));
		assertEquals(SituacaoEstoque.ZERADO, SituacaoEstoque.classificar(0, 3));
		assertEquals(SituacaoEstoque.BAIXO, SituacaoEstoque.classificar(3, 3));
		assertEquals(SituacaoEstoque.OK, SituacaoEstoque.classificar(4, 3));
	}

	@Test
	void listaNaOrdemDoContratoComOsOitoItensDoSeed() {
		configurar(produtosDoSeed(), saldosDoSeed());

		List<ItemAnaliseResponseDto> itens = analiseEstoqueService.listar(null);

		assertEquals(List.of("000103", "000102", "000104", "000105", "000202", "000101",
				"000201", "000402"), itens.stream().map(ItemAnaliseResponseDto::getSku).toList());
		assertEquals(List.of(SituacaoEstoque.NEGATIVO, SituacaoEstoque.ZERADO, SituacaoEstoque.ZERADO,
				SituacaoEstoque.BAIXO, SituacaoEstoque.BAIXO, SituacaoEstoque.BAIXO, SituacaoEstoque.BAIXO,
				SituacaoEstoque.BAIXO), itens.stream().map(ItemAnaliseResponseDto::getSituacao).toList());
	}

	@Test
	void ordenaDuasZeradasPeloNomeNormalizado() {
		// IDs na ordem contrária à dos nomes: só o desempate pelo nome explica o resultado.
		configurar(List.of(produto(1L, "000001", "Zerado B", 10),
				produto(2L, "000002", "Ábaco zerado", 10)), Map.of(1L, 0, 2L, 0));

		List<ItemAnaliseResponseDto> itens = analiseEstoqueService.listar(null);

		assertEquals(List.of(2L, 1L), itens.stream().map(ItemAnaliseResponseDto::getId).toList());
	}

	@Test
	void desempataMesmoNomePeloId() {
		configurar(List.of(produto(9L, "000009", "Broca", 10),
				produto(3L, "000003", "broca", 10)), Map.of(9L, 0, 3L, 0));

		List<ItemAnaliseResponseDto> itens = analiseEstoqueService.listar(null);

		assertEquals(List.of(3L, 9L), itens.stream().map(ItemAnaliseResponseDto::getId).toList());
	}

	@Test
	void ordenaBaixosDaMenorParaAMaiorProporcao() {
		configurar(List.of(
				produto(1L, "000001", "Dez por cento", 10),
				produto(2L, "000002", "Metade", 10),
				produto(3L, "000003", "Dois de tres", 3),
				produto(4L, "000004", "Um quarto", 200)),
				Map.of(1L, 1, 2L, 5, 3L, 2, 4L, 50));

		List<ItemAnaliseResponseDto> itens = analiseEstoqueService.listar(null);

		assertEquals(List.of(1L, 4L, 2L, 3L),
				itens.stream().map(ItemAnaliseResponseDto::getId).toList());
	}

	@Test
	void desempataBaixosDeMesmaProporcaoPeloNome() {
		configurar(List.of(
				produto(10L, "000201", "Parafuso Sextavado 1/4 x 2", 200),
				produto(20L, "000101", "Broca Aço Rápido 3 mm", 10)),
				Map.of(10L, 100, 20L, 5));

		List<ItemAnaliseResponseDto> itens = analiseEstoqueService.listar(null);

		assertEquals(List.of(20L, 10L),
				itens.stream().map(ItemAnaliseResponseDto::getId).toList());
	}

	@Test
	void filtraPelasSituacoesPedidas() {
		configurar(produtosDoSeed(), saldosDoSeed());

		assertEquals(List.of("000103", "000102", "000104"), analiseEstoqueService
				.listar("NEGATIVO,ZERADO").stream().map(ItemAnaliseResponseDto::getSku).toList());
		assertEquals(5, analiseEstoqueService.listar("baixo").size());
		assertEquals(3, analiseEstoqueService.listar("negativo, zerado").size());
		verify(catalogoService, times(3)).buscarCatalogoAtivo();
	}

	@Test
	void rejeitaSituacaoQueNaoEntraNaAnalise() {
		ValidacaoException excecao = assertThrows(ValidacaoException.class,
				() -> analiseEstoqueService.listar("OK"));

		assertTrue(excecao.getErros().containsKey("situacao"));
		verifyNoInteractions(catalogoService, configuracaoService);
	}

	@Test
	void contaOsTotaisSemSomarClasses() {
		configurar(produtosDoSeed(), saldosDoSeed());

		AnaliseEstoqueService.ContagemEstoque contagem = analiseEstoqueService.contar();

		assertEquals(9, contagem.total());
		assertEquals(5, contagem.baixos());
		assertEquals(2, contagem.zerados());
		assertEquals(1, contagem.negativos());
	}

	@Test
	void catalogoVazioNaoConsultaSaldosNemMinimoGlobal() {
		given(catalogoService.buscarCatalogoAtivo()).willReturn(List.of());
		given(catalogoService.buscarDetalhes(anyList())).willReturn(List.of());

		assertTrue(analiseEstoqueService.listar(null).isEmpty());
		verify(catalogoService, never()).buscarSaldos(anyList());
		verifyNoInteractions(configuracaoService);
	}

	private void configurar(List<BlingProduto> detalhes, Map<Long, Integer> saldos) {
		given(catalogoService.buscarCatalogoAtivo()).willReturn(detalhes);
		given(catalogoService.buscarDetalhes(anyList())).willReturn(detalhes);
		given(catalogoService.buscarSaldos(anyList())).willReturn(saldos);
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(MINIMO_GLOBAL);
	}

	private List<BlingProduto> produtosDoSeed() {
		return List.of(
				produto(6423817762L, "000402", "Nível de Alumínio 60 cm", 3),
				produto(6423817751L, "000101", "Broca Aço Rápido 3 mm", 10),
				produto(6423817754L, "000104", "Broca Aço Rápido 6 mm", 10),
				produto(6423817755L, "000201", "Parafuso Sextavado 1/4 x 2", 200),
				produto(6423817763L, "000105", "Broca Aço Rápido 8 mm", 10),
				produto(6423817753L, "000103", "Broca Aço Rápido 5 mm", 10),
				produto(6423817756L, "000202", "Porca Sextavada 1/4", 200),
				produto(6423817761L, "000401", "Fita Métrica 5 m", 5),
				produto(6423817752L, "000102", "Broca Aço Rápido 4 mm", 10));
	}

	private Map<Long, Integer> saldosDoSeed() {
		return Map.of(
				6423817751L, 5,
				6423817752L, 0,
				6423817753L, -1,
				6423817754L, 0,
				6423817763L, 1,
				6423817755L, 100,
				6423817756L, 50,
				6423817761L, 15,
				6423817762L, 2);
	}

	private BlingProduto produto(Long id, String sku, String nome, int minimo) {
		return new BlingProduto(id, sku, nome, new BigDecimal("10.0"), "A", null, null,
				"Ferragens Óttimos", "UN", new BlingProduto.Estoque(minimo, "A1", 0));
	}

}
