package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingDeposito;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.BlingLancamento;
import com.portalblox.bling.DepositoService;
import com.portalblox.dto.MovimentacaoConsulta;
import com.portalblox.dto.MovimentacaoFiltro;
import com.portalblox.dto.MovimentacaoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.dto.ResultadoEscrita;
import com.portalblox.entity.MotivoMovimentacao;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.EscritaBlingIncertaException;
import com.portalblox.exception.EscritaNaoAplicadaException;
import com.portalblox.exception.ProdutoInativoException;
import com.portalblox.exception.ProdutoNaoEncontradoException;
import com.portalblox.exception.SaldoInsuficienteException;
import com.portalblox.exception.UsuarioInativoException;
import com.portalblox.exception.UsuarioNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.repository.MovimentacaoEstoqueRepository;
import com.portalblox.repository.MovimentacaoEstoqueRepository.ProdutoMovimentado;
import com.portalblox.repository.UsuarioRepository;
import com.portalblox.service.movimentacao.MovimentacaoCriada;
import com.portalblox.service.movimentacao.PedidoMovimentacao;
import com.portalblox.service.movimentacao.TravaMovimentacao;
import com.portalblox.service.movimentacao.ValidadorMovimentacao;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

class MovimentacaoServiceTest {

	private static final Long PRODUTO = 6423817762L;

	private static final Long DEPOSITO = 1L;

	private static final Integer USUARIO = 3;

	private static final String TEXTO_ENTRADA = "Portal Óttimos · Ronaldo · Entrada · NF 12345";

	private static final String TEXTO_SAIDA = "Portal Óttimos · Ronaldo · Avaria · Bolha trincada";

	private BlingClient blingClient;

	private ProdutoService produtoService;

	private UsuarioRepository usuarioRepository;

	private MovimentacaoEstoqueRepository movimentacaoRepository;

	private MovimentacaoService service;

	@BeforeEach
	void montarServico() {
		blingClient = mock(BlingClient.class);
		DepositoService depositoService = mock(DepositoService.class);
		produtoService = mock(ProdutoService.class);
		usuarioRepository = mock(UsuarioRepository.class);
		movimentacaoRepository = mock(MovimentacaoEstoqueRepository.class);

		when(depositoService.depositoPadrao())
				.thenReturn(new BlingDeposito(DEPOSITO, "Principal", 1, true, false));
		when(usuarioRepository.findById(USUARIO)).thenReturn(Optional.of(usuario(true)));
		when(produtoService.buscarPorId(PRODUTO)).thenReturn(produto(2, true));
		when(blingClient.lancarEstoque(any(), any(), any(), any(), any()))
				.thenReturn(new BlingLancamento(9011L));
		when(movimentacaoRepository.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));

		service = new MovimentacaoService(movimentacaoRepository, new ValidadorMovimentacao(),
				new TravaMovimentacao(), blingClient, depositoService, produtoService, usuarioRepository,
				new MovimentacaoEstoqueService(movimentacaoRepository));
	}

	@Test
	void entradaLancaSomaNoBlingEGravaOSaldoCalculado() {
		MovimentacaoCriada criada = service.criar(PedidoMovimentacao.de(entrada(5), null));

		verify(blingClient).lancarEstoque(PRODUTO, DEPOSITO, "E", 5, TEXTO_ENTRADA);
		assertEquals(2, criada.gravada().getQuantidadeAntes());
		assertEquals(7, criada.gravada().getQuantidadeDepois());
		assertEquals(5, criada.gravada().getVariacao());
		assertEquals(9011L, criada.gravada().getBlingLancamentoId());
	}

	@Test
	void saidaLancaSubtracaoComTextoDoMotivo() {
		MovimentacaoCriada criada = service.criar(PedidoMovimentacao.de(saida(1), null));

		verify(blingClient).lancarEstoque(PRODUTO, DEPOSITO, "S", 1, TEXTO_SAIDA);
		assertEquals(1, criada.gravada().getQuantidadeDepois());
	}

	@Test
	void ajusteLancaBalancoComASaldoContado() {
		MovimentacaoRequestDto dto = ajuste(5, "Contagem de conferência");

		service.criar(PedidoMovimentacao.de(dto, null));

		verify(blingClient).lancarEstoque(PRODUTO, DEPOSITO, "B", 5,
				"Portal Óttimos · Ronaldo · Ajuste · Contagem de conferência");
	}

	@Test
	void saidaMaiorQueOSaldoNaoLancaNada() {
		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> service.criar(PedidoMovimentacao.de(saida(3), null)));

		assertInstanceOf(SaldoInsuficienteException.class, excecao.getCausa());
		verify(blingClient, never()).lancarEstoque(any(), any(), any(), any(), any());
		verify(movimentacaoRepository, never()).saveAndFlush(any());
	}

	@Test
	void cabecalhoDivergenteRecusaAntesDoBling() {
		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), "4")));

		assertInstanceOf(ValidacaoException.class, excecao.getCausa());
		verify(blingClient, never()).lancarEstoque(any(), any(), any(), any(), any());
	}

	@Test
	void usuarioInexistenteRecusaAntesDoBling() {
		when(usuarioRepository.findById(USUARIO)).thenReturn(Optional.empty());

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), null)));

		assertInstanceOf(UsuarioNaoEncontradoException.class, excecao.getCausa());
		verify(blingClient, never()).lancarEstoque(any(), any(), any(), any(), any());
	}

	@Test
	void usuarioInativoRecusaAntesDoBling() {
		when(usuarioRepository.findById(USUARIO)).thenReturn(Optional.of(usuario(false)));

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), null)));

		assertInstanceOf(UsuarioInativoException.class, excecao.getCausa());
		verify(blingClient, never()).lancarEstoque(any(), any(), any(), any(), any());
	}

	@Test
	void produtoInexistenteRecusaAntesDoBling() {
		when(produtoService.buscarPorId(PRODUTO)).thenThrow(new ProdutoNaoEncontradoException());

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), null)));

		assertInstanceOf(ProdutoNaoEncontradoException.class, excecao.getCausa());
		verify(blingClient, never()).lancarEstoque(any(), any(), any(), any(), any());
	}

	@Test
	void produtoInativoRecusaAntesDoBling() {
		when(produtoService.buscarPorId(PRODUTO)).thenReturn(produto(2, false));

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), null)));

		assertInstanceOf(ProdutoInativoException.class, excecao.getCausa());
		verify(blingClient, never()).lancarEstoque(any(), any(), any(), any(), any());
	}

	@Test
	void blingIndisponivelNoLancamentoNaoGravaNada() {
		when(blingClient.lancarEstoque(any(), any(), any(), any(), any()))
				.thenThrow(new BlingException(BlingException.Tipo.INDISPONIVEL, "fora do ar"));

		EscritaNaoAplicadaException excecao = assertThrows(EscritaNaoAplicadaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), null)));

		BlingException causa = assertInstanceOf(BlingException.class, excecao.getCausa());
		assertEquals(BlingException.Tipo.INDISPONIVEL, causa.getTipo());
		verify(movimentacaoRepository, never()).saveAndFlush(any());
	}

	@Test
	void timeoutDepoisDoEnvioViraIncertoComOProduto() {
		when(blingClient.lancarEstoque(any(), any(), any(), any(), any()))
				.thenThrow(new BlingException(BlingException.Tipo.SEM_CONFIRMACAO, "sem resposta"));

		EscritaBlingIncertaException excecao = assertThrows(EscritaBlingIncertaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), null)));

		assertEquals(PRODUTO, excecao.getProdutoId());
		verify(blingClient, times(1)).lancarEstoque(any(), any(), any(), any(), any());
		verify(movimentacaoRepository, never()).saveAndFlush(any());
	}

	@Test
	void lancamentoSemIdViraIncerto() {
		when(blingClient.lancarEstoque(any(), any(), any(), any(), any()))
				.thenReturn(new BlingLancamento(null));

		EscritaBlingIncertaException excecao = assertThrows(EscritaBlingIncertaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), null)));

		assertEquals(PRODUTO, excecao.getProdutoId());
		verify(movimentacaoRepository, never()).saveAndFlush(any());
	}

	@Test
	void respostaVaziaDoBlingViraIncerto() {
		when(blingClient.lancarEstoque(any(), any(), any(), any(), any())).thenReturn(null);

		assertThrows(EscritaBlingIncertaException.class,
				() -> service.criar(PedidoMovimentacao.de(entrada(5), null)));
	}

	@Test
	void gravacaoFalhaDepoisDaConfirmacaoViraParcialSemReenviar() {
		when(movimentacaoRepository.saveAndFlush(any()))
				.thenThrow(new RuntimeException("banco indisponível"));

		MovimentacaoCriada criada = service.criar(PedidoMovimentacao.de(entrada(5), null));

		assertNull(criada.gravada());
		assertEquals(ResultadoEscrita.PARCIAL, criada.aviso());
		assertEquals(9011L, criada.naoGravada().blingLancamentoId());
		assertEquals(7, criada.naoGravada().saldo().depois());
		verify(blingClient, times(1)).lancarEstoque(any(), any(), any(), any(), any());
	}

	@Test
	void duasSaidasPeloUltimoItemAprovamUmaSoEUmLancamento() throws Exception {
		AtomicInteger saldoNoBling = new AtomicInteger(1);
		when(produtoService.buscarPorId(PRODUTO))
				.thenAnswer(i -> produto(saldoNoBling.get(), true));
		when(blingClient.lancarEstoque(any(), any(), any(), any(), any()))
				.thenAnswer(i -> {
					saldoNoBling.addAndGet(-(Integer) i.getArgument(3));
					return new BlingLancamento(9012L);
				});

		ExecutorService pool = Executors.newFixedThreadPool(2);
		CyclicBarrier partida = new CyclicBarrier(2);
		try {
			List<Future<MovimentacaoCriada>> resultados = List.of(
					pool.submit(() -> tentarSaida(partida)),
					pool.submit(() -> tentarSaida(partida)));

			int aprovadas = 0;
			int recusadas = 0;
			for (Future<MovimentacaoCriada> resultado : resultados) {
				try {
					resultado.get(10, TimeUnit.SECONDS);
					aprovadas++;
				}
				catch (java.util.concurrent.ExecutionException excecao) {
					assertInstanceOf(EscritaNaoAplicadaException.class, excecao.getCause());
					assertInstanceOf(SaldoInsuficienteException.class,
							((EscritaNaoAplicadaException) excecao.getCause()).getCausa());
					recusadas++;
				}
			}

			assertEquals(1, aprovadas);
			assertEquals(1, recusadas);
			verify(blingClient, times(1)).lancarEstoque(any(), any(), any(), any(), any());
		}
		finally {
			pool.shutdownNow();
		}
	}

	@Test
	void listaDeProdutosMovimentadosMantemAOrdemDoBancoEMapeiaOsCampos() {
		ProdutoMovimentado produto = mock(ProdutoMovimentado.class);
		when(produto.getId()).thenReturn(PRODUTO);
		when(produto.getSku()).thenReturn("1020");
		when(produto.getNome()).thenReturn("Parafuso sextavado 6 mm");
		when(movimentacaoRepository.buscarProdutosMovimentados()).thenReturn(List.of(produto));

		List<ProdutoCopia> lista = service.listarProdutosMovimentados();

		assertEquals(List.of(new ProdutoCopia(PRODUTO, "1020", "Parafuso sextavado 6 mm")), lista);
	}

	@Test
	void semMovimentacoesDevolveListaVazia() {
		when(movimentacaoRepository.buscarProdutosMovimentados()).thenReturn(List.of());

		assertEquals(List.of(), service.listarProdutosMovimentados());
	}

	@Test
	void periodoEInclusivoNosDoisExtremos() {
		MovimentacaoFiltro filtro = MovimentacaoFiltro.validar(
				new MovimentacaoConsulta(null, null, null, "2026-10-01", "2026-10-31", null));

		service.listar(filtro);

		verify(movimentacaoRepository).buscarComFiltros(isNull(), isNull(), isNull(),
				eq(LocalDateTime.of(2026, 10, 1, 0, 0)), eq(LocalDateTime.of(2026, 11, 1, 0, 0)),
				eq(Pageable.unpaged()));
	}

	private MovimentacaoCriada tentarSaida(CyclicBarrier partida) throws Exception {
		partida.await(5, TimeUnit.SECONDS);
		return service.criar(PedidoMovimentacao.de(saida(1), null));
	}

	private static MovimentacaoRequestDto entrada(int quantidade) {
		MovimentacaoRequestDto dto = base();
		dto.setTipo("ENTRADA");
		dto.setQuantidade(quantidade);
		dto.setDocumento("NF 12345");
		return dto;
	}

	private static MovimentacaoRequestDto saida(int quantidade) {
		MovimentacaoRequestDto dto = base();
		dto.setTipo("SAIDA");
		dto.setQuantidade(quantidade);
		dto.setMotivo(MotivoMovimentacao.AVARIA.name());
		dto.setObservacao("Bolha trincada");
		return dto;
	}

	private static MovimentacaoRequestDto ajuste(int quantidade, String observacao) {
		MovimentacaoRequestDto dto = base();
		dto.setTipo("AJUSTE");
		dto.setQuantidade(quantidade);
		dto.setObservacao(observacao);
		return dto;
	}

	private static MovimentacaoRequestDto base() {
		MovimentacaoRequestDto dto = new MovimentacaoRequestDto();
		dto.setProdutoId(PRODUTO);
		dto.setUsuarioId(USUARIO);
		return dto;
	}

	private static Usuario usuario(boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setId(USUARIO);
		usuario.setNome("Ronaldo");
		usuario.setAtivo(ativo);
		return usuario;
	}

	private static ProdutoResponseDto produto(int quantidade, boolean ativo) {
		ProdutoResponseDto produto = new ProdutoResponseDto();
		produto.setId(PRODUTO);
		produto.setSku("1020");
		produto.setNome("Parafuso sextavado 6 mm");
		produto.setQuantidade(quantidade);
		produto.setAtivo(ativo);
		return produto;
	}

}
