package com.portalblox.service;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.BlingLancamento;
import com.portalblox.bling.DepositoService;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.dto.MovimentacaoFiltro;
import com.portalblox.entity.DadosMovimentacao;
import com.portalblox.entity.MovimentacaoEstoque;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.SaldoCalculado;
import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.DepositoPadraoNaoConfiguradoException;
import com.portalblox.exception.EscritaBlingIncertaException;
import com.portalblox.exception.EscritaNaoAplicadaException;
import com.portalblox.exception.ProdutoInativoException;
import com.portalblox.exception.ProdutoNaoEncontradoException;
import com.portalblox.exception.SaldoInsuficienteException;
import com.portalblox.exception.UsuarioInativoException;
import com.portalblox.exception.UsuarioNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.repository.MovimentacaoEstoqueRepository;
import com.portalblox.repository.UsuarioRepository;
import com.portalblox.service.movimentacao.ChaveTrava;
import com.portalblox.service.movimentacao.ContextoMovimentacao;
import com.portalblox.service.movimentacao.LancamentoConfirmado;
import com.portalblox.service.movimentacao.MovimentacaoCriada;
import com.portalblox.service.movimentacao.PedidoMovimentacao;
import com.portalblox.service.movimentacao.PedidoValidado;
import com.portalblox.service.movimentacao.TextoLancamento;
import com.portalblox.service.movimentacao.TravaMovimentacao;
import com.portalblox.service.movimentacao.ValidadorMovimentacao;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class MovimentacaoService {

	private static final Logger log = LoggerFactory.getLogger(MovimentacaoService.class);

	private final MovimentacaoEstoqueRepository movimentacaoRepository;

	private final ValidadorMovimentacao validador;

	private final TravaMovimentacao trava;

	private final BlingClient blingClient;

	private final DepositoService depositoService;

	private final ProdutoService produtoService;

	private final UsuarioRepository usuarioRepository;

	private final MovimentacaoEstoqueService movimentacaoEstoqueService;

	public MovimentacaoService(MovimentacaoEstoqueRepository movimentacaoRepository,
			ValidadorMovimentacao validador,
			TravaMovimentacao trava,
			BlingClient blingClient,
			DepositoService depositoService,
			ProdutoService produtoService,
			UsuarioRepository usuarioRepository,
			MovimentacaoEstoqueService movimentacaoEstoqueService) {
		this.movimentacaoRepository = movimentacaoRepository;
		this.validador = validador;
		this.trava = trava;
		this.blingClient = blingClient;
		this.depositoService = depositoService;
		this.produtoService = produtoService;
		this.usuarioRepository = usuarioRepository;
		this.movimentacaoEstoqueService = movimentacaoEstoqueService;
	}

	public MovimentacaoCriada criar(PedidoMovimentacao pedido) {
		return recusaViraNaoAplicada(() -> criarMovimentacao(pedido));
	}

	public List<ProdutoCopia> listarProdutosMovimentados() {
		return movimentacaoRepository.buscarProdutosMovimentados().stream()
				.map(produto -> new ProdutoCopia(produto.getId(), produto.getSku(), produto.getNome()))
				.toList();
	}

	public List<MovimentacaoEstoque> listar(MovimentacaoFiltro filtro) {
		return movimentacaoRepository.buscarComFiltros(filtro.produtoId(), filtro.usuarioId(),
				filtro.tipo(), inicioDoDia(filtro.de()), fimExclusivo(filtro.ate()),
				paginacao(filtro.limite()));
	}

	/** De e Ate sao inclusivos: o fim vira o inicio do dia seguinte, exclusivo. */
	private LocalDateTime inicioDoDia(LocalDate dia) {
		return dia == null ? null : dia.atStartOfDay();
	}

	private LocalDateTime fimExclusivo(LocalDate dia) {
		return dia == null ? null : dia.plusDays(1).atStartOfDay();
	}

	private Pageable paginacao(Integer limite) {
		return limite == null ? Pageable.unpaged() : PageRequest.of(0, limite);
	}

	/**
	 * Recusas acontecem antes de qualquer efeito no Bling, entao viram NAO_APLICADO.
	 * EscritaBlingIncertaException nao esta na lista: passa direto (INCERTO).
	 */
	private MovimentacaoCriada recusaViraNaoAplicada(Supplier<MovimentacaoCriada> operacao) {
		try {
			return operacao.get();
		}
		catch (ValidacaoException | UsuarioNaoEncontradoException | UsuarioInativoException
				| ProdutoNaoEncontradoException | ProdutoInativoException | SaldoInsuficienteException
				| DepositoPadraoNaoConfiguradoException | BlingException excecao) {
			throw new EscritaNaoAplicadaException(excecao);
		}
	}

	private MovimentacaoCriada criarMovimentacao(PedidoMovimentacao pedido) {
		PedidoValidado validado = validador.validar(pedido);
		Usuario usuario = usuarioAtivo(validado.usuarioId());
		Long depositoId = depositoService.depositoPadrao().id();
		ContextoMovimentacao contexto = new ContextoMovimentacao(validado, usuario, depositoId);
		return trava.executar(new ChaveTrava(depositoId, validado.produtoId()), () -> movimentar(contexto));
	}

	private MovimentacaoCriada movimentar(ContextoMovimentacao contexto) {
		PedidoValidado pedido = contexto.pedido();
		ProdutoResponseDto produto = produtoAtivo(pedido.produtoId());
		exigirSaldoParaSaida(pedido, produto.getQuantidade());
		SaldoCalculado saldo = pedido.calcularSaldo(produto.getQuantidade());
		Long lancamentoId = lancar(contexto);
		return registrarHistorico(contexto, new LancamentoConfirmado(copiaDo(produto), saldo, lancamentoId));
	}

	private Usuario usuarioAtivo(Integer usuarioId) {
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(UsuarioNaoEncontradoException::new);
		if (Boolean.TRUE.equals(usuario.getAtivo())) {
			return usuario;
		}
		throw new UsuarioInativoException();
	}

	private ProdutoResponseDto produtoAtivo(Long produtoId) {
		ProdutoResponseDto produto = produtoService.buscarPorId(produtoId);
		if (Boolean.TRUE.equals(produto.getAtivo())) {
			return produto;
		}
		throw new ProdutoInativoException("Produto inativo não aceita movimentação de estoque.");
	}

	private void exigirSaldoParaSaida(PedidoValidado pedido, int saldoAtual) {
		if (pedido.tipo() != TipoMovimentacao.SAIDA || pedido.quantidade() <= saldoAtual) {
			return;
		}
		throw new SaldoInsuficienteException(pedido.quantidade(), saldoAtual);
	}

	private Long lancar(ContextoMovimentacao contexto) {
		BlingLancamento lancamento = enviarAoBling(contexto);
		return idConfirmado(contexto.pedido().produtoId(), lancamento);
	}

	/** Timeout depois do envio vira EscritaBlingIncertaException; as outras falhas seguem como estao. */
	private BlingLancamento enviarAoBling(ContextoMovimentacao contexto) {
		PedidoValidado pedido = contexto.pedido();
		try {
			return blingClient.lancarEstoque(pedido.produtoId(), contexto.depositoId(),
					pedido.operacao().codigoBling(), pedido.quantidade(),
					TextoLancamento.montar(pedido, contexto.usuario().getNome()));
		}
		catch (BlingException excecao) {
			if (excecao.getTipo() == BlingException.Tipo.SEM_CONFIRMACAO) {
				throw new EscritaBlingIncertaException(pedido.produtoId());
			}
			throw excecao;
		}
	}

	/** Resposta sem id nao confirma o lancamento: nunca tratar como sucesso. */
	private Long idConfirmado(Long produtoId, BlingLancamento lancamento) {
		if (lancamento == null || lancamento.id() == null) {
			throw new EscritaBlingIncertaException(produtoId);
		}
		return lancamento.id();
	}

	/** Se a gravacao falhar depois da confirmacao do Bling, devolve PARCIAL em vez de erro. */
	private MovimentacaoCriada registrarHistorico(ContextoMovimentacao contexto, LancamentoConfirmado lancamento) {
		DadosMovimentacao dados = dadosPara(contexto, lancamento);
		try {
			return MovimentacaoCriada.registrada(movimentacaoEstoqueService.registrar(dados));
		}
		catch (RuntimeException excecao) {
			log.error("Lançamento {} confirmado no Bling para o produto {} não foi gravado no histórico.",
					lancamento.blingLancamentoId(), lancamento.produto().id(), excecao);
			return MovimentacaoCriada.parcial(dados);
		}
	}

	private DadosMovimentacao dadosPara(ContextoMovimentacao contexto, LancamentoConfirmado lancamento) {
		PedidoValidado pedido = contexto.pedido();
		return new DadosMovimentacao(lancamento.produto(), contexto.usuario(), pedido.tipo(),
				pedido.quantidade(), lancamento.saldo(), pedido.motivo(), pedido.observacao(),
				pedido.documento(), lancamento.blingLancamentoId());
	}

	private ProdutoCopia copiaDo(ProdutoResponseDto produto) {
		return new ProdutoCopia(produto.getId(), produto.getSku(), produto.getNome());
	}

}
