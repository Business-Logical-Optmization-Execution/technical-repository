package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingDeposito;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.BlingLancamento;
import com.portalblox.bling.BlingProduto;
import com.portalblox.bling.BlingSaldo;
import com.portalblox.bling.DepositoService;
import com.portalblox.dto.ProdutoAtualizacaoRequestDto;
import com.portalblox.dto.ProdutoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.dto.ResultadoEscrita;
import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.EscritaBlingIncertaComSkuException;
import com.portalblox.exception.EscritaBlingIncertaException;
import com.portalblox.exception.EscritaNaoAplicadaException;
import com.portalblox.exception.ProdutoInativoException;
import com.portalblox.exception.ProdutoJaExisteException;
import com.portalblox.exception.ProdutoJaInativoException;
import com.portalblox.exception.ProdutoNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.service.movimentacao.SaldoInicial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

	private static final Long DEPOSITO_ID = 1L;

	private static final Long NIVEL_ID = 6423817762L;

	@Mock
	private BlingClient blingClient;

	@Mock
	private DepositoService depositoService;

	@Mock
	private ConfiguracaoService configuracaoService;

	@Mock
	private MovimentacaoEstoqueService movimentacaoEstoqueService;

	@Mock
	private AuditoriaService auditoriaService;

	private ProdutoService produtoService;

	@BeforeEach
	void setUp() {
		produtoService = new ProdutoService(blingClient,
				new CatalogoService(blingClient, depositoService), configuracaoService,
				depositoService, movimentacaoEstoqueService, auditoriaService);
	}

	@Test
	void montaODetalheDoNivelComSaldoDoDepositoPadrao() {
		given(blingClient.buscarProduto(NIVEL_ID)).willReturn(nivel());
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 1))
				.willReturn(List.of(saldo(NIVEL_ID, 2)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		ProdutoResponseDto dto = produtoService.buscarPorId(NIVEL_ID);

		assertEquals(NIVEL_ID, dto.getId());
		assertEquals("000402", dto.getSku());
		assertEquals("Nível de Alumínio 60 cm", dto.getNome());
		assertEquals("Nível com três bolhas", dto.getDescricao());
		assertEquals("D2", dto.getLocalizacao());
		assertEquals(3, dto.getEstoqueMinimo());
		assertEquals(3, dto.getEstoqueMinimoEfetivo());
		assertEquals(2, dto.getQuantidade());
		assertTrue(dto.getAtivo());
	}

	@Test
	void minimoZeroUsaOMinimoGlobalNoDetalhe() {
		given(blingClient.buscarProduto(NIVEL_ID))
				.willReturn(produto(NIVEL_ID, "000402", "Nível de Alumínio 60 cm", "A", 0, "D2", null));
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 1))
				.willReturn(List.of());
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		ProdutoResponseDto dto = produtoService.buscarPorId(NIVEL_ID);

		assertNull(dto.getEstoqueMinimo());
		assertEquals(5, dto.getEstoqueMinimoEfetivo());
	}

	@Test
	void saldoAusenteNasDuasConsultasViraZero() {
		given(blingClient.buscarProduto(NIVEL_ID)).willReturn(nivel());
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 1))
				.willReturn(List.of());
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		ProdutoResponseDto dto = produtoService.buscarPorId(NIVEL_ID);

		assertEquals(0, dto.getQuantidade());
	}

	@Test
	void saldoNegativoVemDoFiltroDois() {
		given(blingClient.buscarProduto(NIVEL_ID)).willReturn(nivel());
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 1))
				.willReturn(List.of());
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 2))
				.willReturn(List.of(saldo(NIVEL_ID, -1)));
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		ProdutoResponseDto dto = produtoService.buscarPorId(NIVEL_ID);

		assertEquals(-1, dto.getQuantidade());
	}

	@Test
	void falhaNaConsultaDeSaldoNaoViraZero() {
		BlingException falha = new BlingException(BlingException.Tipo.INDISPONIVEL,
				"Não foi possível falar com o Bling. Tente de novo.");
		given(blingClient.buscarProduto(NIVEL_ID)).willReturn(nivel());
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 1)).willThrow(falha);

		BlingException excecao = assertThrows(BlingException.class,
				() -> produtoService.buscarPorId(NIVEL_ID));

		assertSame(falha, excecao);
	}

	@Test
	void produtoInexistenteNoBlingViraProdutoNaoEncontrado() {
		given(blingClient.buscarProduto(1L)).willThrow(new BlingException(
				BlingException.Tipo.NAO_ENCONTRADO, "Recurso não encontrado no Bling."));

		ProdutoNaoEncontradoException excecao = assertThrows(
				ProdutoNaoEncontradoException.class, () -> produtoService.buscarPorId(1L));

		assertEquals("Produto não encontrado.", excecao.getMessage());
	}

	@Test
	void repassaOutrosErrosDoBlingDoDetalhe() {
		BlingException falha = new BlingException(BlingException.Tipo.COTA,
				"O Bling atingiu o limite de requisições.");
		given(blingClient.buscarProduto(NIVEL_ID)).willThrow(falha);

		BlingException excecao = assertThrows(BlingException.class,
				() -> produtoService.buscarPorId(NIVEL_ID));

		assertSame(falha, excecao);
	}

	@Test
	void buscaPorNomeSemAcentoPorSkuEPorLocalizacao() {
		BlingProduto item = nivel();
		configurarCatalogoAtivo(List.of(item));
		given(blingClient.buscarProduto(NIVEL_ID)).willReturn(item);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 1))
				.willReturn(List.of(saldo(NIVEL_ID, 2)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		for (String termo : List.of("nível", "NÍVEL", "nivel", "000402", "D2")) {
			List<ProdutoResponseDto> produtos = produtoService.listar(termo, "ATIVOS", 1, 25);

			assertEquals(1, produtos.size(), termo);
			assertEquals(NIVEL_ID, produtos.get(0).getId(), termo);
		}
	}

	@Test
	void cadaPalavraDoTermoPodeEstarEmCamposDiferentes() {
		BlingProduto broca5 = produto(5L, "000103", "Broca Aço Rápido 5 mm", "A", 10, "A3", null);
		BlingProduto broca8 = produto(8L, "000105", "Broca Aço Rápido 8 mm", "A", 10, "A5", null);
		configurarCatalogoAtivo(List.of(broca8, broca5));
		given(blingClient.buscarProduto(5L)).willReturn(broca5);
		given(blingClient.buscarProduto(8L)).willReturn(broca8);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(5L, 8L), 1))
				.willReturn(List.of(saldo(5L, 1), saldo(8L, 1)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(5L, 8L), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> produtos = produtoService.listar("broca 5", "ATIVOS", 1, 25);

		assertEquals(List.of("Broca Aço Rápido 5 mm", "Broca Aço Rápido 8 mm"),
				produtos.stream().map(ProdutoResponseDto::getNome).toList());
	}

	@Test
	void ordenaPorNomeNormalizadoEPaginaAntesDeBuscarSaldos() {
		BlingProduto broca6 = produto(6L, "000104", "Broca Aço Rápido 6 mm", "A", 10, "A4", null);
		BlingProduto broca8 = produto(8L, "000105", "Broca Aço Rápido 8 mm", "A", 10, "A5", null);
		BlingProduto broca3 = produto(3L, "000101", "Broca Aço Rápido 3 mm", "A", 10, "A1", null);
		BlingProduto broca5 = produto(5L, "000103", "Broca Aço Rápido 5 mm", "A", 10, "A3", null);
		BlingProduto broca4 = produto(4L, "000102", "Broca Aço Rápido 4 mm", "A", 10, "A2", null);
		configurarCatalogoAtivo(List.of(broca6, broca8, broca3, broca5, broca4));
		for (BlingProduto broca : List.of(broca3, broca4, broca5, broca6, broca8)) {
			given(blingClient.buscarProduto(broca.id())).willReturn(broca);
		}
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(3L, 4L), 1))
				.willReturn(List.of(saldo(3L, 5), saldo(4L, 0)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(3L, 4L), 2))
				.willReturn(List.of());
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(8L), 1))
				.willReturn(List.of(saldo(8L, 1)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(8L), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> primeira = produtoService.listar("broca", "ATIVOS", 1, 2);
		List<ProdutoResponseDto> terceira = produtoService.listar("broca", "ATIVOS", 3, 2);

		assertEquals(List.of("Broca Aço Rápido 3 mm", "Broca Aço Rápido 4 mm"),
				primeira.stream().map(ProdutoResponseDto::getNome).toList());
		assertEquals(List.of(5, 0), primeira.stream().map(ProdutoResponseDto::getQuantidade).toList());
		assertEquals(List.of("Broca Aço Rápido 8 mm"),
				terceira.stream().map(ProdutoResponseDto::getNome).toList());
		assertEquals(List.of(1), terceira.stream().map(ProdutoResponseDto::getQuantidade).toList());
	}

	@Test
	void listaInativosComOCriterioTres() {
		BlingProduto inativa = produto(6423817757L, "000203", "Arruela Lisa 1/4", "I", 0, null, null);
		given(blingClient.listarProdutos(1, 100, "PS", 3, 0)).willReturn(List.of(inativa));
		given(blingClient.listarProdutos(1, 100, "PS", 3, 1)).willReturn(List.of());
		given(blingClient.listarProdutos(1, 100, "PS", 3, 2)).willReturn(List.of());
		given(blingClient.buscarProduto(6423817757L)).willReturn(inativa);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(6423817757L), 1))
				.willReturn(List.of());
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(6423817757L), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> produtos = produtoService.listar(null, "INATIVOS", 1, 25);

		assertEquals(1, produtos.size());
		assertFalse(produtos.get(0).getAtivo());
		assertNull(produtos.get(0).getEstoqueMinimo());
		assertEquals(5, produtos.get(0).getEstoqueMinimoEfetivo());
	}

	@Test
	void juntaMaisDeCemItensSemRepetirEBuscaSaldoSomenteDaPagina() {
		Map<Long, BlingProduto> catalogo = new LinkedHashMap<>();
		for (int numero = 1; numero <= 101; numero++) {
			Long id = (long) numero;
			catalogo.put(id, produto(id, String.format("SKU%03d", numero),
					String.format("Produto %03d", numero), "A", 1, "A1", null));
		}
		List<BlingProduto> produtos = new ArrayList<>(catalogo.values());

		given(blingClient.listarProdutos(anyInt(), eq(100), eq("PS"), eq(2), eq(0)))
				.willReturn(List.of());
		given(blingClient.listarProdutos(anyInt(), eq(100), eq("PS"), eq(2), eq(1)))
				.willAnswer(invocacao -> {
					int pagina = invocacao.getArgument(0);
					if (pagina == 1) {
						return produtos.subList(0, 100);
					}
					return pagina == 2 ? produtos.subList(100, 101) : List.of();
				});
		given(blingClient.listarProdutos(anyInt(), eq(100), eq("PS"), eq(2), eq(2)))
				.willReturn(List.of());
		given(blingClient.buscarProduto(anyLong()))
				.willAnswer(invocacao -> catalogo.get(invocacao.getArgument(0)));
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(eq(DEPOSITO_ID), anyList(), anyInt()))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> primeira = produtoService.listar(null, "ATIVOS", 1, 100);
		List<ProdutoResponseDto> segunda = produtoService.listar(null, "ATIVOS", 2, 100);

		assertEquals(100, primeira.size());
		assertEquals(1, segunda.size());
		Set<Long> ids = new java.util.LinkedHashSet<>();
		primeira.forEach(produto -> ids.add(produto.getId()));
		segunda.forEach(produto -> ids.add(produto.getId()));
		assertEquals(101, ids.size());

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<Long>> idsConsultados = ArgumentCaptor.forClass(List.class);
		verify(blingClient, times(4)).buscarSaldos(eq(DEPOSITO_ID), idsConsultados.capture(), anyInt());
		assertTrue(idsConsultados.getAllValues().stream().allMatch(idsDoLote -> idsDoLote.size() <= 100));
		assertTrue(idsConsultados.getAllValues().stream().anyMatch(idsDoLote -> idsDoLote.size() == 1));
	}

	@Test
	void reuneErrosDePaginaLimiteESituacaoAntesDeConsultarOBling() {
		ValidacaoException excecao = assertThrows(ValidacaoException.class,
				() -> produtoService.listar(null, "QUALQUER", 0, 101));

		assertEquals(List.of("pagina", "limite", "situacao"),
				List.copyOf(excecao.getErros().keySet()));
		verifyNoInteractions(blingClient, depositoService, configuracaoService);
	}

	@Test
	void detalheUsaSaldoFisicoENaoSaldoVirtual() {
		given(blingClient.buscarProduto(NIVEL_ID)).willReturn(nivel());
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 1))
				.willReturn(List.of(saldo(NIVEL_ID, 2, 999)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		ProdutoResponseDto dto = produtoService.buscarPorId(NIVEL_ID);

		assertEquals(2, dto.getQuantidade());
	}

	@Test
	void listagemUsaODetalheCompletoQuandoOResumoNaoTemLocalizacaoNemMinimo() {
		BlingProduto resumo = resumo(NIVEL_ID, "000402", "Nível de Alumínio 60 cm", "A");
		BlingProduto detalhe = nivel();
		configurarCatalogoAtivo(List.of(resumo));
		given(blingClient.buscarProduto(NIVEL_ID)).willReturn(detalhe);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 1))
				.willReturn(List.of(saldo(NIVEL_ID, 2, 999)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(NIVEL_ID), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> produtos = produtoService.listar("D2", "ATIVOS", 1, 25);

		assertEquals(1, produtos.size());
		ProdutoResponseDto dto = produtos.get(0);
		assertEquals(NIVEL_ID, dto.getId());
		assertEquals("000402", dto.getSku());
		assertEquals("Nível de Alumínio 60 cm", dto.getNome());
		assertEquals(new BigDecimal("49.9"), dto.getPreco());
		assertEquals("Nível com três bolhas", dto.getDescricao());
		assertEquals("Ferragens Óttimos", dto.getMarca());
		assertEquals("UN", dto.getUnidade());
		assertEquals("D2", dto.getLocalizacao());
		assertEquals(3, dto.getEstoqueMinimo());
		assertEquals(3, dto.getEstoqueMinimoEfetivo());
		assertEquals(2, dto.getQuantidade());
		assertTrue(dto.getAtivo());
	}

	@Test
	void incluiProdutoQueSoApareceNoFiltroDeSaldoNegativo() {
		BlingProduto negativo = produto(9L, "000109", "Broca Aço Rápido 9 mm", "A", 1, "A9", null);
		given(blingClient.listarProdutos(1, 100, "PS", 2, 0)).willReturn(List.of());
		given(blingClient.listarProdutos(1, 100, "PS", 2, 1)).willReturn(List.of());
		given(blingClient.listarProdutos(1, 100, "PS", 2, 2)).willReturn(List.of(negativo));
		given(blingClient.buscarProduto(9L)).willReturn(negativo);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(9L), 1)).willReturn(List.of());
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(9L), 2))
				.willReturn(List.of(saldo(9L, -1)));
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> produtos = produtoService.listar(null, "ATIVOS", 1, 25);

		assertEquals(1, produtos.size());
		assertEquals(9L, produtos.get(0).getId());
		assertEquals(-1, produtos.get(0).getQuantidade());
	}

	@Test
	void deduplicaProdutoRepetidoEntreFiltrosDeSaldo() {
		BlingProduto item = produto(11L, "000111", "Broca Aço Rápido 11 mm", "A", 1, "A11", null);
		given(blingClient.listarProdutos(1, 100, "PS", 2, 0)).willReturn(List.of(item));
		given(blingClient.listarProdutos(1, 100, "PS", 2, 1)).willReturn(List.of(item));
		given(blingClient.listarProdutos(1, 100, "PS", 2, 2)).willReturn(List.of(item));
		given(blingClient.buscarProduto(11L)).willReturn(item);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(11L), 1))
				.willReturn(List.of(saldo(11L, 4)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(11L), 2)).willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> produtos = produtoService.listar(null, "ATIVOS", 1, 25);

		assertEquals(1, produtos.size());
		assertEquals(4, produtos.get(0).getQuantidade());
		verify(blingClient, times(1)).buscarProduto(11L);
	}

	@Test
	void termoComVariasPalavrasExigeTodasEmAlgumCampo() {
		BlingProduto broca5 = produto(5L, "000103", "Broca Aço Rápido 5 mm", "A", 10, "A3", null);
		BlingProduto broca8Com5 = produto(8L, "000105", "Broca Aço Rápido 8 mm", "A", 10, "A5", null);
		BlingProduto broca8Sem5 = produto(18L, "000118", "Broca Aço Rápido 8 mm", "A", 10, "A8", null);
		BlingProduto serrote5 = produto(25L, "000125", "Serrote 5 mm", "A", 10, "B5", null);
		List<BlingProduto> catalogo = List.of(broca5, broca8Com5, broca8Sem5, serrote5);
		configurarCatalogoAtivo(catalogo);
		for (BlingProduto item : catalogo) {
			given(blingClient.buscarProduto(item.id())).willReturn(item);
		}
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(eq(DEPOSITO_ID), anyList(), anyInt())).willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> produtos = produtoService.listar("broca 5", "ATIVOS", 1, 25);

		assertEquals(List.of(5L, 8L), produtos.stream().map(ProdutoResponseDto::getId).toList());
	}

	@Test
	void ordenaPorNomeNormalizadoEDesempataPeloId() {
		BlingProduto abaco = produto(30L, "000130", "Ábaco", "A", 1, "A30", null);
		BlingProduto aco20 = produto(20L, "000120", "Aço", "A", 1, "A20", null);
		BlingProduto aco10 = produto(10L, "000110", "Aço", "A", 1, "A10", null);
		BlingProduto zinco = produto(40L, "000140", "Zinco", "A", 1, "A40", null);
		List<BlingProduto> catalogo = List.of(zinco, aco20, abaco, aco10);
		configurarCatalogoAtivo(catalogo);
		for (BlingProduto item : catalogo) {
			given(blingClient.buscarProduto(item.id())).willReturn(item);
		}
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(eq(DEPOSITO_ID), anyList(), anyInt())).willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> produtos = produtoService.listar(null, "ATIVOS", 1, 10);

		assertEquals(List.of(30L, 10L, 20L, 40L),
				produtos.stream().map(ProdutoResponseDto::getId).toList());
		assertEquals(List.of("Ábaco", "Aço", "Aço", "Zinco"),
				produtos.stream().map(ProdutoResponseDto::getNome).toList());
	}

	@Test
	void usaOIdRealDoDepositoPadraoRetornadoPeloServico() {
		Long depositoReal = 73L;
		given(blingClient.buscarProduto(NIVEL_ID)).willReturn(nivel());
		given(depositoService.depositoPadrao())
				.willReturn(new BlingDeposito(depositoReal, "Depósito Secundário", 1, true, false));
		given(blingClient.buscarSaldos(depositoReal, List.of(NIVEL_ID), 1))
				.willReturn(List.of(saldo(NIVEL_ID, 6)));
		given(blingClient.buscarSaldos(depositoReal, List.of(NIVEL_ID), 2))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		ProdutoResponseDto dto = produtoService.buscarPorId(NIVEL_ID);

		assertEquals(6, dto.getQuantidade());
		verify(blingClient).buscarSaldos(depositoReal, List.of(NIVEL_ID), 1);
		verify(blingClient, never()).buscarSaldos(eq(1L), anyList(), anyInt());
	}

	@Test
	void falhaAoListarOCatalogoSobeSemMascarar() {
		BlingException falha = new BlingException(BlingException.Tipo.INDISPONIVEL,
				"Não foi possível falar com o Bling. Tente de novo.");
		given(blingClient.listarProdutos(1, 100, "PS", 2, 0)).willThrow(falha);

		BlingException excecao = assertThrows(BlingException.class,
				() -> produtoService.listar(null, "ATIVOS", 1, 25));

		assertSame(falha, excecao);
		verifyNoInteractions(depositoService, configuracaoService);
	}

	@Test
	void falhaAoBuscarDetalheNaListagemSobe() {
		BlingProduto item = produto(12L, "000112", "Broca Aço Rápido 12 mm", "A", 1, "A12", null);
		configurarCatalogoAtivo(List.of(item));
		BlingException falha = new BlingException(BlingException.Tipo.INDISPONIVEL,
				"Não foi possível falar com o Bling. Tente de novo.");
		given(blingClient.buscarProduto(12L)).willThrow(falha);

		BlingException excecao = assertThrows(BlingException.class,
				() -> produtoService.listar(null, "ATIVOS", 1, 25));

		assertSame(falha, excecao);
		verifyNoInteractions(depositoService, configuracaoService);
	}

	@Test
	void falhaAoBuscarSaldosNaListagemSobe() {
		BlingProduto item = produto(13L, "000113", "Broca Aço Rápido 13 mm", "A", 1, "A13", null);
		configurarCatalogoAtivo(List.of(item));
		given(blingClient.buscarProduto(13L)).willReturn(item);
		configurarDepositoPadrao();
		BlingException falha = new BlingException(BlingException.Tipo.INDISPONIVEL,
				"Não foi possível falar com o Bling. Tente de novo.");
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(13L), 1)).willThrow(falha);

		BlingException excecao = assertThrows(BlingException.class,
				() -> produtoService.listar(null, "ATIVOS", 1, 25));

		assertSame(falha, excecao);
		verify(configuracaoService, never()).obterEstoqueMinimoGlobal();
	}

	@Test
	void catalogoVazioDevolveListaVaziaSemConsultarSaldoNemMinimoGlobal() {
		configurarCatalogoAtivo(List.of());

		List<ProdutoResponseDto> produtos = produtoService.listar(null, "ATIVOS", 1, 25);

		assertTrue(produtos.isEmpty());
		verify(blingClient, never()).buscarProduto(anyLong());
		verify(blingClient, never()).buscarSaldos(anyLong(), anyList(), anyInt());
		verifyNoInteractions(depositoService, configuracaoService);
	}

	@Test
	void paginaAlemDoFimDevolveListaVaziaSemConsultarSaldos() {
		BlingProduto item = produto(14L, "000114", "Broca Aço Rápido 14 mm", "A", 1, "A14", null);
		configurarCatalogoAtivo(List.of(item));
		given(blingClient.buscarProduto(14L)).willReturn(item);

		List<ProdutoResponseDto> produtos = produtoService.listar(null, "ATIVOS", 2, 25);

		assertTrue(produtos.isEmpty());
		verify(blingClient, never()).buscarSaldos(anyLong(), anyList(), anyInt());
		verifyNoInteractions(depositoService, configuracaoService);
	}

	@Test
	void interrompeAPaginacaoQuandoUmaPaginaCheiaNaoTrazIdsNovos() {
		List<BlingProduto> paginaCheia = new ArrayList<>();
		Map<Long, BlingProduto> catalogo = new LinkedHashMap<>();
		for (int numero = 1; numero <= 100; numero++) {
			Long id = (long) numero;
			BlingProduto item = produto(id, String.format("SKU%03d", numero),
					String.format("Produto %03d", numero), "A", 1, "A1", null);
			paginaCheia.add(item);
			catalogo.put(id, item);
		}
		given(blingClient.listarProdutos(anyInt(), eq(100), eq("PS"), eq(2), eq(0)))
				.willReturn(paginaCheia);
		given(blingClient.listarProdutos(anyInt(), eq(100), eq("PS"), eq(2), eq(1)))
				.willReturn(List.of());
		given(blingClient.listarProdutos(anyInt(), eq(100), eq("PS"), eq(2), eq(2)))
				.willReturn(List.of());
		given(blingClient.buscarProduto(anyLong()))
				.willAnswer(invocacao -> catalogo.get(invocacao.getArgument(0)));
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(eq(DEPOSITO_ID), anyList(), anyInt()))
				.willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		List<ProdutoResponseDto> produtos = produtoService.listar(null, "ATIVOS", 1, 100);

		assertEquals(100, produtos.size());
		verify(blingClient, times(2)).listarProdutos(anyInt(), eq(100), eq("PS"), eq(2), eq(0));
		verify(blingClient, times(100)).buscarProduto(anyLong());
	}

	@Test
	void skuRepetidoResponde409SemCriarNoBling() {
		ProdutoRequestDto dto = novoProduto("000402", "Nível de Alumínio 60 cm", 0);
		configurarSkuExistente("000402", 1, NIVEL_ID);

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> produtoService.cadastrar(dto, autor()));

		ProdutoJaExisteException causa = assertInstanceOf(ProdutoJaExisteException.class, excecao.getCausa());
		assertEquals("Já existe um produto com o código 000402.", causa.getMessage());
		verify(blingClient, never()).criarProduto(anyMap());
	}

	@ParameterizedTest
	@ValueSource(ints = { 0, 1, 2 })
	void skuEhEncontradoEmQualquerFiltroDeSaldo(int filtro) {
		ProdutoRequestDto dto = novoProduto("000402", "Nível de Alumínio 60 cm", 0);
		configurarSkuExistente("000402", filtro, NIVEL_ID);

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> produtoService.cadastrar(dto, autor()));

		assertInstanceOf(ProdutoJaExisteException.class, excecao.getCausa());
		verify(blingClient, never()).criarProduto(anyMap());
	}

	@Test
	void criaComQuantidadeInicialLancaBalancoERegistraSaldoInicial() {
		ProdutoRequestDto dto = novoProduto("000403", "Trena 3 m", 4);
		configurarSkuLivre("000403");
		configurarDepositoPadrao();
		given(blingClient.criarProduto(anyMap())).willReturn(100L);
		given(blingClient.lancarEstoque(100L, DEPOSITO_ID, "B", 4,
				"Saldo inicial no cadastro do produto."))
				.willReturn(new BlingLancamento(9001L));
		configurarReleitura(100L, produto(100L, "000403", "Trena 3 m", "A", 0, "D3", null), 4);
		Usuario autor = autor();

		ProdutoResponseDto resposta = produtoService.cadastrar(dto, autor);

		assertEquals(4, resposta.getQuantidade());
		assertNull(resposta.getAviso());

		@SuppressWarnings("unchecked")
		ArgumentCaptor<Map<String, Object>> corpo = ArgumentCaptor.forClass(Map.class);
		verify(blingClient).criarProduto(corpo.capture());
		assertEquals("P", corpo.getValue().get("tipo"));
		assertEquals("S", corpo.getValue().get("formato"));
		assertEquals("A", corpo.getValue().get("situacao"));
		assertEquals("000403", corpo.getValue().get("codigo"));
		assertEquals(Map.of("minimo", 0, "localizacao", "D3"), corpo.getValue().get("estoque"));

		ArgumentCaptor<SaldoInicial> saldo = ArgumentCaptor.forClass(SaldoInicial.class);
		verify(movimentacaoEstoqueService).registrarSaldoInicial(saldo.capture());
		assertEquals(100L, saldo.getValue().produto().id());
		assertEquals("000403", saldo.getValue().produto().sku());
		assertEquals(4, saldo.getValue().quantidade());
		assertEquals(9001L, saldo.getValue().blingLancamentoId());
		assertSame(autor, saldo.getValue().usuario());

		verify(auditoriaService).registrar(eq(autor),
				argThat(evento -> evento.acao() == AcaoAuditoria.PRODUTO_CRIADO));
	}

	@Test
	void quantidadeInicialZeroNaoLancaBalanco() {
		ProdutoRequestDto dto = novoProduto("000403", "Trena 3 m", 0);
		configurarSkuLivre("000403");
		given(blingClient.criarProduto(anyMap())).willReturn(100L);
		configurarReleitura(100L, produto(100L, "000403", "Trena 3 m", "A", 0, "D3", null), 0);

		ProdutoResponseDto resposta = produtoService.cadastrar(dto, autor());

		assertEquals(0, resposta.getQuantidade());
		verify(blingClient, never()).lancarEstoque(anyLong(), anyLong(), anyString(), anyInt(), any());
		verifyNoInteractions(movimentacaoEstoqueService);
	}

	@Test
	void balancoRecusadoResponde201ComAvisoEAuditoriaDeCriacao() {
		ProdutoRequestDto dto = novoProduto("000403", "Trena 3 m", 4);
		configurarSkuLivre("000403");
		configurarDepositoPadrao();
		given(blingClient.criarProduto(anyMap())).willReturn(100L);
		given(blingClient.lancarEstoque(eq(100L), eq(DEPOSITO_ID), eq("B"), eq(4), anyString()))
				.willThrow(new BlingException(BlingException.Tipo.VALIDACAO, "Confira os campos destacados."));
		configurarReleitura(100L, produto(100L, "000403", "Trena 3 m", "A", 0, "D3", null), 0);
		Usuario autor = autor();

		ProdutoResponseDto resposta = produtoService.cadastrar(dto, autor);

		assertEquals(0, resposta.getQuantidade());
		assertNotNull(resposta.getAviso());
		assertEquals(ResultadoEscrita.PARCIAL, resposta.getAviso().getResultado());
		assertEquals("Produto cadastrado; saldo inicial não lançado.", resposta.getAviso().getMensagem());
		verify(movimentacaoEstoqueService, never()).registrarSaldoInicial(any());
		verify(auditoriaService).registrar(eq(autor),
				argThat(evento -> evento.acao() == AcaoAuditoria.PRODUTO_CRIADO));
		verify(blingClient, times(1)).lancarEstoque(eq(100L), eq(DEPOSITO_ID), eq("B"), eq(4), anyString());
	}

	@Test
	void balancoSemRespostaResponde201ComAvisoNaoConfirmado() {
		ProdutoRequestDto dto = novoProduto("000403", "Trena 3 m", 4);
		configurarSkuLivre("000403");
		configurarDepositoPadrao();
		given(blingClient.criarProduto(anyMap())).willReturn(100L);
		given(blingClient.lancarEstoque(eq(100L), eq(DEPOSITO_ID), eq("B"), eq(4), anyString()))
				.willThrow(new BlingException(BlingException.Tipo.SEM_CONFIRMACAO, "Sem confirmação."));
		configurarReleitura(100L, produto(100L, "000403", "Trena 3 m", "A", 0, "D3", null), 0);

		ProdutoResponseDto resposta = produtoService.cadastrar(dto, autor());

		assertEquals(ResultadoEscrita.PARCIAL, resposta.getAviso().getResultado());
		assertEquals("Produto cadastrado; saldo inicial não confirmado.", resposta.getAviso().getMensagem());
		verify(movimentacaoEstoqueService, never()).registrarSaldoInicial(any());
	}

	@Test
	void falhaNoHistoricoDepoisDoBalancoConfirmadoResponde201Parcial() {
		ProdutoRequestDto dto = novoProduto("000403", "Trena 3 m", 4);
		configurarSkuLivre("000403");
		configurarDepositoPadrao();
		given(blingClient.criarProduto(anyMap())).willReturn(100L);
		given(blingClient.lancarEstoque(eq(100L), eq(DEPOSITO_ID), eq("B"), eq(4), anyString()))
				.willReturn(new BlingLancamento(9001L));
		doThrow(new RuntimeException("falha no histórico"))
				.when(movimentacaoEstoqueService).registrarSaldoInicial(any());
		configurarReleitura(100L, produto(100L, "000403", "Trena 3 m", "A", 0, "D3", null), 4);
		Usuario autor = autor();

		ProdutoResponseDto resposta = produtoService.cadastrar(dto, autor);

		assertEquals(4, resposta.getQuantidade());
		assertEquals(ResultadoEscrita.PARCIAL, resposta.getAviso().getResultado());
		assertEquals("Produto cadastrado; saldo inicial não registrado no histórico.",
				resposta.getAviso().getMensagem());
		verify(auditoriaService).registrar(eq(autor),
				argThat(evento -> evento.acao() == AcaoAuditoria.PRODUTO_CRIADO));
	}

	@Test
	void falhaDeAuditoriaNaCriacaoResponde201Parcial() {
		ProdutoRequestDto dto = novoProduto("000403", "Trena 3 m", 0);
		configurarSkuLivre("000403");
		given(blingClient.criarProduto(anyMap())).willReturn(100L);
		doThrow(new RuntimeException("falha na auditoria"))
				.when(auditoriaService).registrar(any(), any());
		configurarReleitura(100L, produto(100L, "000403", "Trena 3 m", "A", 0, "D3", null), 0);

		ProdutoResponseDto resposta = produtoService.cadastrar(dto, autor());

		assertEquals(ResultadoEscrita.PARCIAL, resposta.getAviso().getResultado());
		assertEquals("Operação confirmada no Bling; auditoria não registrada.",
				resposta.getAviso().getMensagem());
	}

	@Test
	void falhaSimultaneaDoSaldoInicialEDaAuditoriaPreservaOsDoisAvisos() {
		ProdutoRequestDto dto = novoProduto("000403", "Trena 3 m", 4);
		configurarSkuLivre("000403");
		configurarDepositoPadrao();
		given(blingClient.criarProduto(anyMap())).willReturn(100L);
		given(blingClient.lancarEstoque(eq(100L), eq(DEPOSITO_ID), eq("B"), eq(4), anyString()))
				.willThrow(new BlingException(BlingException.Tipo.VALIDACAO, "Confira os campos destacados."));
		doThrow(new RuntimeException("falha na auditoria"))
				.when(auditoriaService).registrar(any(), any());
		configurarReleitura(100L, produto(100L, "000403", "Trena 3 m", "A", 0, "D3", null), 0);
		Usuario autor = autor();

		ProdutoResponseDto resposta = produtoService.cadastrar(dto, autor);

		assertEquals(0, resposta.getQuantidade());
		assertEquals(ResultadoEscrita.PARCIAL, resposta.getAviso().getResultado());
		assertEquals("Produto cadastrado; saldo inicial não lançado. "
				+ "Operação confirmada no Bling; auditoria não registrada.",
				resposta.getAviso().getMensagem());
		verify(movimentacaoEstoqueService, never()).registrarSaldoInicial(any());
		verify(auditoriaService).registrar(eq(autor),
				argThat(evento -> evento.acao() == AcaoAuditoria.PRODUTO_CRIADO));
		verify(blingClient, times(1)).lancarEstoque(eq(100L), eq(DEPOSITO_ID), eq("B"), eq(4), anyString());
	}

	@Test
	void patchEnviaSomenteOCampoRecebido() {
		ProdutoAtualizacaoRequestDto dto = new ProdutoAtualizacaoRequestDto();
		dto.setEstoqueMinimo(6);
		BlingProduto antes = produto(100L, "000402", "Nível de Alumínio 60 cm", "A", 3, "D2", null);
		BlingProduto depois = produto(100L, "000402", "Nível de Alumínio 60 cm", "A", 6, "D2", null);
		given(blingClient.buscarProduto(100L)).willReturn(antes, depois);
		given(blingClient.alterarProduto(eq(100L), anyMap())).willReturn(100L);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(100L), 1))
				.willReturn(List.of(saldo(100L, 2)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(100L), 2)).willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);
		Usuario autor = autor();

		ProdutoResponseDto resposta = produtoService.atualizar(100L, dto, autor);

		assertEquals(6, resposta.getEstoqueMinimo());
		@SuppressWarnings("unchecked")
		ArgumentCaptor<Map<String, Object>> corpo = ArgumentCaptor.forClass(Map.class);
		verify(blingClient).alterarProduto(eq(100L), corpo.capture());
		assertEquals(1, corpo.getValue().size());
		assertEquals(Map.of("minimo", 6), corpo.getValue().get("estoque"));
		verify(auditoriaService).registrar(eq(autor),
				argThat(evento -> evento.acao() == AcaoAuditoria.PRODUTO_EDITADO
						&& "Estoque mínimo: 3 → 6".equals(evento.detalhe())));
	}

	@Test
	void estoqueMinimoNuloEnviaZeroAoBling() {
		ProdutoAtualizacaoRequestDto dto = new ProdutoAtualizacaoRequestDto();
		dto.setEstoqueMinimo(null);
		BlingProduto antes = produto(100L, "000402", "Nível de Alumínio 60 cm", "A", 3, "D2", null);
		BlingProduto depois = produto(100L, "000402", "Nível de Alumínio 60 cm", "A", 0, "D2", null);
		given(blingClient.buscarProduto(100L)).willReturn(antes, depois);
		given(blingClient.alterarProduto(eq(100L), anyMap())).willReturn(100L);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(100L), 1))
				.willReturn(List.of(saldo(100L, 2)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(100L), 2)).willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);
		Usuario autor = autor();

		ProdutoResponseDto resposta = produtoService.atualizar(100L, dto, autor);

		assertNull(resposta.getEstoqueMinimo());
		assertEquals(5, resposta.getEstoqueMinimoEfetivo());
		@SuppressWarnings("unchecked")
		ArgumentCaptor<Map<String, Object>> corpo = ArgumentCaptor.forClass(Map.class);
		verify(blingClient).alterarProduto(eq(100L), corpo.capture());
		assertEquals(Map.of("minimo", 0), corpo.getValue().get("estoque"));
		verify(auditoriaService).registrar(eq(autor),
				argThat(evento -> "Estoque mínimo: 3 → padrão".equals(evento.detalhe())));
	}

	@Test
	void produtoInativoNaoAceitaEdicao() {
		ProdutoAtualizacaoRequestDto dto = new ProdutoAtualizacaoRequestDto();
		dto.setNome("Arruela");
		given(blingClient.buscarProduto(100L))
				.willReturn(produto(100L, "000203", "Arruela Lisa 1/4", "I", 0, null, null));

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> produtoService.atualizar(100L, dto, autor()));

		assertInstanceOf(ProdutoInativoException.class, excecao.getCausa());
		verify(blingClient, never()).alterarProduto(anyLong(), anyMap());
	}

	@Test
	void inativarProdutoJaInativoResponde422() {
		given(blingClient.buscarProduto(100L))
				.willReturn(produto(100L, "000203", "Arruela Lisa 1/4", "I", 0, null, null));

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> produtoService.inativar(100L, autor()));

		ProdutoJaInativoException causa = assertInstanceOf(ProdutoJaInativoException.class, excecao.getCausa());
		assertEquals("Arruela Lisa 1/4 já está inativa.", causa.getMessage());
		verify(blingClient, never()).alterarSituacao(anyLong(), anyString());
	}

	@Test
	void inativaProdutoAtivoERegistraAuditoria() {
		given(blingClient.buscarProduto(100L))
				.willReturn(produto(100L, "000402", "Nível de Alumínio 60 cm", "A", 3, "D2", null));
		Usuario autor = autor();

		produtoService.inativar(100L, autor);

		verify(blingClient).alterarSituacao(100L, "I");
		verify(auditoriaService).registrar(eq(autor),
				argThat(evento -> evento.acao() == AcaoAuditoria.PRODUTO_INATIVADO));
	}

	@Test
	void falhaDeAuditoriaNaInativacaoRespondeParcialSemRepetirEscrita() {
		BlingProduto ativo = produto(100L, "000402", "Nível de Alumínio 60 cm", "A", 3, "D2", null);
		BlingProduto inativo = produto(100L, "000402", "Nível de Alumínio 60 cm", "I", 3, "D2", null);
		given(blingClient.buscarProduto(100L)).willReturn(ativo, inativo);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(100L), 1)).willReturn(List.of());
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(100L), 2)).willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);
		doThrow(new RuntimeException("falha na auditoria"))
				.when(auditoriaService).registrar(any(), any());

		ProdutoResponseDto resposta = produtoService.inativar(100L, autor());

		assertNotNull(resposta);
		assertFalse(resposta.getAtivo());
		assertEquals(ResultadoEscrita.PARCIAL, resposta.getAviso().getResultado());
		assertEquals("Operação confirmada no Bling; auditoria não registrada.",
				resposta.getAviso().getMensagem());
		verify(blingClient, times(1)).alterarSituacao(100L, "I");
	}

	@Test
	void tempoEsgotadoNaCriacaoViraIncertoComSku() {
		ProdutoRequestDto dto = novoProduto("000403", "Trena 3 m", 0);
		configurarSkuLivre("000403");
		given(blingClient.criarProduto(anyMap()))
				.willThrow(new BlingException(BlingException.Tipo.SEM_CONFIRMACAO, "Sem confirmação."));

		EscritaBlingIncertaComSkuException excecao = assertThrows(EscritaBlingIncertaComSkuException.class,
				() -> produtoService.cadastrar(dto, autor()));

		assertEquals("000403", excecao.getSku());
		verify(blingClient, never()).lancarEstoque(anyLong(), anyLong(), anyString(), anyInt(), any());
	}

	@Test
	void tempoEsgotadoNaEdicaoViraIncertoComProdutoId() {
		ProdutoAtualizacaoRequestDto dto = new ProdutoAtualizacaoRequestDto();
		dto.setPreco(new BigDecimal("30.0"));
		given(blingClient.buscarProduto(100L))
				.willReturn(produto(100L, "000402", "Nível de Alumínio 60 cm", "A", 3, "D2", null));
		given(blingClient.alterarProduto(eq(100L), anyMap()))
				.willThrow(new BlingException(BlingException.Tipo.SEM_CONFIRMACAO, "Sem confirmação."));

		EscritaBlingIncertaException excecao = assertThrows(EscritaBlingIncertaException.class,
				() -> produtoService.atualizar(100L, dto, autor()));

		assertEquals(100L, excecao.getProdutoId());
	}

	@Test
	void falhaDeAuditoriaNaEdicaoRespondeParcial() {
		ProdutoAtualizacaoRequestDto dto = new ProdutoAtualizacaoRequestDto();
		dto.setNome("Nível novo");
		BlingProduto antes = produto(100L, "000402", "Nível de Alumínio 60 cm", "A", 3, "D2", null);
		BlingProduto depois = produto(100L, "000402", "Nível novo", "A", 3, "D2", null);
		given(blingClient.buscarProduto(100L)).willReturn(antes, depois);
		given(blingClient.alterarProduto(eq(100L), anyMap())).willReturn(100L);
		doThrow(new RuntimeException("falha na auditoria"))
				.when(auditoriaService).registrar(any(), any());
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(100L), 1))
				.willReturn(List.of(saldo(100L, 2)));
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(100L), 2)).willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);

		ProdutoResponseDto resposta = produtoService.atualizar(100L, dto, autor());

		assertEquals(ResultadoEscrita.PARCIAL, resposta.getAviso().getResultado());
		assertEquals("Operação confirmada no Bling; auditoria não registrada.",
				resposta.getAviso().getMensagem());
	}

	private Usuario autor() {
		Usuario autor = new Usuario();
		autor.setId(1);
		autor.setNome("Márcia");
		autor.setAtivo(true);
		return autor;
	}

	private ProdutoRequestDto novoProduto(String sku, String nome, int quantidadeInicial) {
		ProdutoRequestDto dto = new ProdutoRequestDto();
		dto.setSku(sku);
		dto.setNome(nome);
		dto.setPreco(new BigDecimal("24.9"));
		dto.setDescricao("Trena com trava");
		dto.setMarca("Ferragens Óttimos");
		dto.setUnidade("UN");
		dto.setLocalizacao("D3");
		dto.setQuantidadeInicial(quantidadeInicial);
		return dto;
	}

	private void configurarSkuLivre(String sku) {
		for (int filtro : new int[] { 0, 1, 2 }) {
			given(blingClient.listarProdutosPorCodigo(sku, 1, filtro)).willReturn(List.of());
		}
	}

	private void configurarSkuExistente(String sku, int filtroComProduto, Long id) {
		for (int filtro : new int[] { 0, 1, 2 }) {
			given(blingClient.listarProdutosPorCodigo(sku, 1, filtro))
					.willReturn(filtro == filtroComProduto
							? List.of(produto(id, sku, "Produto existente", "A", 0, null, null))
							: List.of());
		}
	}

	private void configurarReleitura(Long id, BlingProduto produto, int quantidade) {
		given(blingClient.buscarProduto(id)).willReturn(produto);
		configurarDepositoPadrao();
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(id), 1))
				.willReturn(quantidade > 0 ? List.of(saldo(id, quantidade)) : List.of());
		given(blingClient.buscarSaldos(DEPOSITO_ID, List.of(id), 2)).willReturn(List.of());
		given(configuracaoService.obterEstoqueMinimoGlobal()).willReturn(5);
	}

	private void configurarCatalogoAtivo(List<BlingProduto> produtos) {
		given(blingClient.listarProdutos(1, 100, "PS", 2, 0)).willReturn(List.of());
		given(blingClient.listarProdutos(1, 100, "PS", 2, 1)).willReturn(produtos);
		given(blingClient.listarProdutos(1, 100, "PS", 2, 2)).willReturn(List.of());
	}

	private void configurarDepositoPadrao() {
		configurarDepositoPadrao(DEPOSITO_ID);
	}

	private void configurarDepositoPadrao(Long id) {
		given(depositoService.depositoPadrao())
				.willReturn(new BlingDeposito(id, "Depósito Geral", 1, true, false));
	}

	private BlingProduto nivel() {
		return produto(NIVEL_ID, "000402", "Nível de Alumínio 60 cm", "A", 3, "D2", "");
	}

	private BlingProduto resumo(Long id, String sku, String nome, String situacao) {
		return new BlingProduto(id, sku, nome, new BigDecimal("49.9"), situacao,
				null, null, null, null, new BlingProduto.Estoque(null, null, 999));
	}

	private BlingProduto produto(Long id, String sku, String nome, String situacao, Integer minimo,
			String localizacao, String imagemURL) {
		return new BlingProduto(id, sku, nome, new BigDecimal("49.9"), situacao,
				"Nível com três bolhas", imagemURL, "Ferragens Óttimos", "UN",
				new BlingProduto.Estoque(minimo, localizacao, 999));
	}

	private BlingSaldo saldo(Long id, int quantidade) {
		return saldo(id, quantidade, quantidade);
	}

	private BlingSaldo saldo(Long id, int saldoFisico, int saldoVirtual) {
		return new BlingSaldo(new BlingSaldo.Produto(id, null), saldoFisico, saldoVirtual);
	}

}
