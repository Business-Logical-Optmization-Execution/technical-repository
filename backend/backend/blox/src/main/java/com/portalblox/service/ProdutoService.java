package com.portalblox.service;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.BlingLancamento;
import com.portalblox.bling.BlingProduto;
import com.portalblox.bling.DepositoService;
import com.portalblox.dto.ProdutoAtualizacaoRequestDto;
import com.portalblox.dto.ProdutoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.dto.ProdutoResponseDto.AvisoResponseDto;
import com.portalblox.dto.ResultadoEscrita;
import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditado;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.DepositoPadraoNaoConfiguradoException;
import com.portalblox.exception.EscritaBlingIncertaComSkuException;
import com.portalblox.exception.EscritaBlingIncertaException;
import com.portalblox.exception.EscritaNaoAplicadaException;
import com.portalblox.exception.ProdutoInativoException;
import com.portalblox.exception.ProdutoJaExisteException;
import com.portalblox.exception.ProdutoJaInativoException;
import com.portalblox.exception.ProdutoNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.mapper.ProdutoMapper;
import com.portalblox.service.auditoria.DetalheAlteracao;
import com.portalblox.service.auditoria.DetalheAlteracao.Campo;
import com.portalblox.service.movimentacao.SaldoInicial;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * O produto vive no Bling. B4 le o catalogo e B5 escreve cadastro, edicao e
 * inativacao direto no Bling, registrando o saldo inicial (B6) e a auditoria
 * (B9) depois que cada efeito e confirmado.
 */
@Service
public class ProdutoService {

	private static final Logger log = LoggerFactory.getLogger(ProdutoService.class);

	private static final int LIMITE_PAGINA_PADRAO = 25;

	private static final Set<String> SITUACOES = Set.of("ATIVOS", "INATIVOS", "TODOS");

	private static final int[] FILTROS_SALDO = { 0, 1, 2 };

	private static final String SITUACAO_ATIVA = "A";

	private static final String MENSAGEM_SALDO_NAO_LANCADO =
			"Produto cadastrado; saldo inicial não lançado.";

	private static final String MENSAGEM_SALDO_NAO_CONFIRMADO =
			"Produto cadastrado; saldo inicial não confirmado.";

	private static final String MENSAGEM_HISTORICO_NAO_GRAVADO =
			"Produto cadastrado; saldo inicial não registrado no histórico.";

	private static final String MENSAGEM_AUDITORIA_NAO_GRAVADA =
			"Operação confirmada no Bling; auditoria não registrada.";

	private static final String OBSERVACAO_SALDO_INICIAL = "Saldo inicial no cadastro do produto.";

	private static final Comparator<BlingProduto> ORDEM_PRODUTOS = Comparator
			.comparing((BlingProduto produto) -> normalizar(produto.nome()))
			.thenComparing(BlingProduto::id, Comparator.nullsLast(Long::compareTo));

	private final BlingClient blingClient;

	private final CatalogoService catalogoService;

	private final ConfiguracaoService configuracaoService;

	private final DepositoService depositoService;

	private final MovimentacaoEstoqueService movimentacaoEstoqueService;

	private final AuditoriaService auditoriaService;

	public ProdutoService(BlingClient blingClient, CatalogoService catalogoService,
			ConfiguracaoService configuracaoService, DepositoService depositoService,
			MovimentacaoEstoqueService movimentacaoEstoqueService, AuditoriaService auditoriaService) {
		this.blingClient = blingClient;
		this.catalogoService = catalogoService;
		this.configuracaoService = configuracaoService;
		this.depositoService = depositoService;
		this.movimentacaoEstoqueService = movimentacaoEstoqueService;
		this.auditoriaService = auditoriaService;
	}

	public List<ProdutoResponseDto> listar(String termo, String situacao, Integer pagina, Integer limite) {
		FiltrosProduto filtros = validarFiltros(situacao, pagina, limite);
		List<String> palavras = palavrasDoTermo(termo);
		List<BlingProduto> detalhes = new ArrayList<>();
		for (BlingProduto detalhe : catalogoService.buscarDetalhes(
				catalogoService.buscarCatalogo(filtros.criterio()))) {
			if (correspondeAoTermo(detalhe, palavras)) {
				detalhes.add(detalhe);
			}
		}

		detalhes.sort(ORDEM_PRODUTOS);
		int inicio = inicioDaPagina(filtros.pagina(), filtros.limite());
		if (inicio >= detalhes.size()) {
			return List.of();
		}
		int fim = Math.min(inicio + filtros.limite(), detalhes.size());
		List<BlingProduto> produtosDaPagina = detalhes.subList(inicio, fim);
		List<Long> idsDaPagina = produtosDaPagina.stream().map(BlingProduto::id).toList();
		Map<Long, Integer> saldos = catalogoService.buscarSaldos(idsDaPagina);
		int estoqueMinimoGlobal = configuracaoService.obterEstoqueMinimoGlobal();

		return produtosDaPagina.stream()
				.map(produto -> ProdutoMapper.toResponseDto(produto,
						saldos.getOrDefault(produto.id(), 0), estoqueMinimoGlobal))
				.toList();
	}

	public ProdutoResponseDto buscarPorId(Long id) {
		BlingProduto produto = buscarProduto(id);
		int quantidade = catalogoService.buscarSaldos(List.of(id)).getOrDefault(id, 0);
		return ProdutoMapper.toResponseDto(produto, quantidade,
				configuracaoService.obterEstoqueMinimoGlobal());
	}

	/** POST /produtos: confere o SKU, cria no Bling e lanca o saldo inicial quando pedido (R1-R3). */
	public ProdutoResponseDto cadastrar(ProdutoRequestDto dto, Usuario autor) {
		Criacao criacao = prepararCriacao(dto);
		AvisoResponseDto avisoSaldo = lancarSaldoInicial(criacao, dto, autor);
		boolean auditoriaOk = registrarAuditoria(autor, AcaoAuditoria.PRODUTO_CRIADO,
				new ProdutoCopia(criacao.id(), dto.getSku(), dto.getNome()), null);

		ProdutoResponseDto resposta = montarResposta(criacao.id());
		if (avisoSaldo != null && !auditoriaOk) {
			// O produto foi criado, mas dois passos locais falharam: preserve os dois avisos.
			resposta.setAviso(aviso(avisoSaldo.getMensagem() + " " + MENSAGEM_AUDITORIA_NAO_GRAVADA));
		}
		else if (avisoSaldo != null) {
			resposta.setAviso(avisoSaldo);
		}
		else if (!auditoriaOk) {
			resposta.setAviso(aviso(MENSAGEM_AUDITORIA_NAO_GRAVADA));
		}
		return resposta;
	}

	/** PATCH /produtos/{id}: envia ao Bling somente os campos recebidos (R4). */
	public ProdutoResponseDto atualizar(Long id, ProdutoAtualizacaoRequestDto dto, Usuario autor) {
		BlingProduto antes;
		Long idAlterado;
		try {
			antes = buscarProduto(id);
			if (!SITUACAO_ATIVA.equals(antes.situacao())) {
				throw new ProdutoInativoException();
			}
			validarAtualizacao(dto);
			if (dto.informou("sku") && !Objects.equals(antes.codigo(), dto.getSku())) {
				exigirSkuLivre(dto.getSku(), id);
			}
			idAlterado = alterarProduto(id, ProdutoMapper.toBlingPatch(dto));
		}
		catch (EscritaBlingIncertaException excecao) {
			throw excecao;
		}
		catch (ValidacaoException | ProdutoNaoEncontradoException | ProdutoInativoException
				| ProdutoJaExisteException | DepositoPadraoNaoConfiguradoException
				| BlingException excecao) {
			throw new EscritaNaoAplicadaException(excecao);
		}

		String detalhe = mudancas(antes, dto);
		boolean auditoriaOk = registrarAuditoria(autor, AcaoAuditoria.PRODUTO_EDITADO,
				new ProdutoCopia(idAlterado, skuDepois(antes, dto), nomeDepois(antes, dto)), detalhe);
		ProdutoResponseDto resposta = montarResposta(idAlterado);
		if (!auditoriaOk) {
			resposta.setAviso(aviso(MENSAGEM_AUDITORIA_NAO_GRAVADA));
		}
		return resposta;
	}

	/**
	 * POST /produtos/{id}/inativar: PATCH de situacao para "I" no Bling (R5).
	 * Devolve nulo no sucesso (204); se a inativacao foi confirmada mas a
	 * auditoria falhou, devolve o produto relido com aviso PARCIAL (200).
	 */
	public ProdutoResponseDto inativar(Long id, Usuario autor) {
		BlingProduto antes;
		try {
			antes = buscarProduto(id);
			if (!SITUACAO_ATIVA.equals(antes.situacao())) {
				throw new ProdutoJaInativoException(antes.nome());
			}
			alterarSituacao(id);
		}
		catch (EscritaBlingIncertaException excecao) {
			throw excecao;
		}
		catch (ProdutoNaoEncontradoException | ProdutoJaInativoException
				| DepositoPadraoNaoConfiguradoException | BlingException excecao) {
			throw new EscritaNaoAplicadaException(excecao);
		}

		boolean auditoriaOk = registrarAuditoria(autor, AcaoAuditoria.PRODUTO_INATIVADO,
				new ProdutoCopia(id, antes.codigo(), antes.nome()), null);
		if (auditoriaOk) {
			return null;
		}
		log.error("Inativação do produto {} confirmada no Bling, mas a auditoria não foi registrada.", id);
		ProdutoResponseDto resposta = montarResposta(id);
		resposta.setAviso(aviso(MENSAGEM_AUDITORIA_NAO_GRAVADA));
		return resposta;
	}

	private Criacao prepararCriacao(ProdutoRequestDto dto) {
		try {
			validarCadastro(dto);
			exigirSkuLivre(dto.getSku(), null);
			Long depositoId = dto.getQuantidadeInicial() > 0
					? depositoService.depositoPadrao().id()
					: null;
			Long id = enviarCriacao(dto);
			return new Criacao(id, depositoId);
		}
		catch (EscritaBlingIncertaComSkuException excecao) {
			throw excecao;
		}
		catch (ValidacaoException | ProdutoJaExisteException | DepositoPadraoNaoConfiguradoException
				| BlingException excecao) {
			throw new EscritaNaoAplicadaException(excecao);
		}
	}

	/** Consulta o SKU com os tres filtros de saldo; na edicao, ignora o proprio ID (R1). */
	private void exigirSkuLivre(String sku, Long idIgnorado) {
		boolean existe = false;
		for (int filtroSaldo : FILTROS_SALDO) {
			List<BlingProduto> encontrados = blingClient.listarProdutosPorCodigo(sku, 1, filtroSaldo);
			if (encontrados == null) {
				continue;
			}
			for (BlingProduto encontrado : encontrados) {
				if (encontrado != null && sku.equals(encontrado.codigo())
						&& !Objects.equals(encontrado.id(), idIgnorado)) {
					existe = true;
				}
			}
		}
		if (existe) {
			throw new ProdutoJaExisteException(sku);
		}
	}

	private Long enviarCriacao(ProdutoRequestDto dto) {
		try {
			Long id = blingClient.criarProduto(ProdutoMapper.toBlingCreate(dto));
			if (id == null) {
				throw new EscritaBlingIncertaComSkuException(dto.getSku());
			}
			return id;
		}
		catch (BlingException excecao) {
			if (excecao.getTipo() == BlingException.Tipo.SEM_CONFIRMACAO) {
				throw new EscritaBlingIncertaComSkuException(dto.getSku());
			}
			throw excecao;
		}
	}

	/** Produto ja criado: falhas no balanco viram aviso PARCIAL, nunca novo cadastro. */
	private AvisoResponseDto lancarSaldoInicial(Criacao criacao, ProdutoRequestDto dto, Usuario autor) {
		if (criacao.depositoId() == null) {
			return null;
		}
		try {
			BlingLancamento lancamento = blingClient.lancarEstoque(criacao.id(), criacao.depositoId(),
					"B", dto.getQuantidadeInicial(), OBSERVACAO_SALDO_INICIAL);
			if (lancamento == null || lancamento.id() == null) {
				return aviso(MENSAGEM_SALDO_NAO_CONFIRMADO);
			}
			try {
				movimentacaoEstoqueService.registrarSaldoInicial(new SaldoInicial(
						new ProdutoCopia(criacao.id(), dto.getSku(), dto.getNome()), autor,
						dto.getQuantidadeInicial(), lancamento.id()));
			}
			catch (RuntimeException excecao) {
				log.error("Balanço {} confirmado no Bling para o produto {} não foi gravado no histórico.",
						lancamento.id(), criacao.id(), excecao);
				return aviso(MENSAGEM_HISTORICO_NAO_GRAVADO);
			}
			return null;
		}
		catch (BlingException excecao) {
			if (excecao.getTipo() == BlingException.Tipo.SEM_CONFIRMACAO) {
				return aviso(MENSAGEM_SALDO_NAO_CONFIRMADO);
			}
			return aviso(MENSAGEM_SALDO_NAO_LANCADO);
		}
	}

	private Long alterarProduto(Long id, Map<String, Object> corpo) {
		try {
			Long alterado = blingClient.alterarProduto(id, corpo);
			if (alterado == null) {
				throw new EscritaBlingIncertaException(id);
			}
			return alterado;
		}
		catch (BlingException excecao) {
			if (excecao.getTipo() == BlingException.Tipo.SEM_CONFIRMACAO) {
				throw new EscritaBlingIncertaException(id);
			}
			throw excecao;
		}
	}

	private void alterarSituacao(Long id) {
		try {
			blingClient.alterarSituacao(id, "I");
		}
		catch (BlingException excecao) {
			if (excecao.getTipo() == BlingException.Tipo.SEM_CONFIRMACAO) {
				throw new EscritaBlingIncertaException(id);
			}
			throw excecao;
		}
	}

	/** Rele detalhe e saldo do Bling para montar a resposta depois da escrita (R6). */
	private ProdutoResponseDto montarResposta(Long id) {
		BlingProduto produto = buscarProduto(id);
		int quantidade = catalogoService.buscarSaldos(List.of(id)).getOrDefault(id, 0);
		return ProdutoMapper.toResponseDto(produto, quantidade,
				configuracaoService.obterEstoqueMinimoGlobal());
	}

	private BlingProduto buscarProduto(Long id) {
		try {
			BlingProduto produto = blingClient.buscarProduto(id);
			if (produto == null) {
				throw new ProdutoNaoEncontradoException();
			}
			return produto;
		}
		catch (BlingException excecao) {
			if (excecao.getTipo() == BlingException.Tipo.NAO_ENCONTRADO) {
				throw new ProdutoNaoEncontradoException();
			}
			throw excecao;
		}
	}

	private void validarCadastro(ProdutoRequestDto dto) {
		Map<String, String> erros = new LinkedHashMap<>();
		if (dto.getSku() == null || dto.getSku().isBlank()) {
			erros.put("sku", "Informe o código do produto.");
		}
		if (dto.getNome() == null || dto.getNome().isBlank()) {
			erros.put("nome", "Informe o nome do produto.");
		}
		if (!erros.isEmpty()) {
			throw new ValidacaoException("Confira os campos destacados.", erros);
		}
	}

	private void validarAtualizacao(ProdutoAtualizacaoRequestDto dto) {
		Map<String, String> erros = new LinkedHashMap<>();
		if (dto.informou("sku") && (dto.getSku() == null || dto.getSku().isBlank())) {
			erros.put("sku", "Informe o código do produto.");
		}
		if (dto.informou("nome") && (dto.getNome() == null || dto.getNome().isBlank())) {
			erros.put("nome", "Informe o nome do produto.");
		}
		if (dto.informou("preco") && dto.getPreco() == null) {
			erros.put("preco", "Informe um preço válido.");
		}
		if (!erros.isEmpty()) {
			throw new ValidacaoException("Confira os campos destacados.", erros);
		}
	}

	private String mudancas(BlingProduto antes, ProdutoAtualizacaoRequestDto dto) {
		DetalheAlteracao detalhe = new DetalheAlteracao();
		if (dto.informou("sku")) {
			detalhe.comparar(new Campo("Código", antes.codigo(), dto.getSku()));
		}
		if (dto.informou("nome")) {
			detalhe.comparar(new Campo("Nome", antes.nome(), dto.getNome()));
		}
		if (dto.informou("preco")) {
			detalhe.comparar(new Campo("Preço", antes.preco(), dto.getPreco()));
		}
		if (dto.informou("descricao")) {
			detalhe.comparar(new Campo("Descrição",
					textoOuNulo(antes.descricaoCurta()), textoOuNulo(dto.getDescricao())));
		}
		if (dto.informou("marca")) {
			detalhe.comparar(new Campo("Marca", textoOuNulo(antes.marca()), textoOuNulo(dto.getMarca())));
		}
		if (dto.informou("unidade")) {
			detalhe.comparar(new Campo("Unidade", textoOuNulo(antes.unidade()), textoOuNulo(dto.getUnidade())));
		}
		if (dto.informou("localizacao")) {
			detalhe.comparar(new Campo("Localização", localizacaoDe(antes), textoOuNulo(dto.getLocalizacao())));
		}
		if (dto.informou("estoqueMinimo")) {
			detalhe.comparar(new Campo("Estoque mínimo",
					minimoExibicao(antes), minimoExibicao(dto.getEstoqueMinimo())));
		}
		if (dto.informou("fotoUrl")) {
			detalhe.comparar(new Campo("Foto", textoOuNulo(antes.imagemURL()), textoOuNulo(dto.getFotoUrl())));
		}
		return detalhe.texto();
	}

	private boolean registrarAuditoria(Usuario autor, AcaoAuditoria acao, ProdutoCopia produto,
			String detalhe) {
		try {
			auditoriaService.registrar(autor,
					new EventoAuditoria(acao, AlvoAuditado.produto(produto), detalhe));
			return true;
		}
		catch (RuntimeException excecao) {
			log.error("Auditoria {} do produto {} não foi registrada.", acao, produto.id(), excecao);
			return false;
		}
	}

	private AvisoResponseDto aviso(String mensagem) {
		return new AvisoResponseDto(ResultadoEscrita.PARCIAL, mensagem);
	}

	private String skuDepois(BlingProduto antes, ProdutoAtualizacaoRequestDto dto) {
		return dto.informou("sku") ? dto.getSku() : antes.codigo();
	}

	private String nomeDepois(BlingProduto antes, ProdutoAtualizacaoRequestDto dto) {
		return dto.informou("nome") ? dto.getNome() : antes.nome();
	}

	private String localizacaoDe(BlingProduto produto) {
		return produto.estoque() == null ? null : textoOuNulo(produto.estoque().localizacao());
	}

	private Object minimoExibicao(BlingProduto produto) {
		Integer minimo = produto.estoque() == null ? null : produto.estoque().minimo();
		return minimo == null || minimo == 0 ? "padrão" : minimo;
	}

	private Object minimoExibicao(Integer minimo) {
		return minimo == null || minimo == 0 ? "padrão" : minimo;
	}

	private String textoOuNulo(String valor) {
		return valor == null || valor.isBlank() ? null : valor;
	}

	private FiltrosProduto validarFiltros(String situacao, Integer pagina, Integer limite) {
		Map<String, String> erros = new LinkedHashMap<>();
		int paginaEfetiva = pagina == null ? 1 : pagina;
		int limiteEfetivo = limite == null ? LIMITE_PAGINA_PADRAO : limite;

		if (paginaEfetiva < 1) {
			erros.put("pagina", "Informe um número inteiro maior que zero.");
		}
		if (limiteEfetivo < 1 || limiteEfetivo > 100) {
			erros.put("limite", "Informe um número de 1 a 100.");
		}

		String situacaoEfetiva = situacao == null || situacao.isBlank()
				? "ATIVOS"
				: situacao.trim().toUpperCase(Locale.ROOT);
		if (!SITUACOES.contains(situacaoEfetiva)) {
			erros.put("situacao", "Use ATIVOS, INATIVOS ou TODOS.");
		}

		if (!erros.isEmpty()) {
			throw new ValidacaoException("Confira os campos destacados.", erros);
		}
		return new FiltrosProduto(situacaoEfetiva, paginaEfetiva, limiteEfetivo);
	}

	private boolean correspondeAoTermo(BlingProduto produto, List<String> palavras) {
		if (palavras.isEmpty()) {
			return true;
		}
		String nome = normalizar(produto.nome());
		String sku = normalizar(produto.codigo());
		String localizacao = produto.estoque() == null ? "" : normalizar(produto.estoque().localizacao());
		for (String palavra : palavras) {
			if (!nome.contains(palavra) && !sku.contains(palavra) && !localizacao.contains(palavra)) {
				return false;
			}
		}
		return true;
	}

	private List<String> palavrasDoTermo(String termo) {
		String normalizado = normalizar(termo);
		return normalizado.isEmpty() ? List.of() : List.of(normalizado.split("\\s+"));
	}

	private int inicioDaPagina(int pagina, int limite) {
		long inicio = (long) (pagina - 1) * limite;
		return inicio > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) inicio;
	}

	private static String normalizar(String texto) {
		if (texto == null) {
			return "";
		}
		return Normalizer.normalize(texto, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.trim()
				.toLowerCase(Locale.ROOT);
	}

	private record Criacao(Long id, Long depositoId) {
	}

	private record FiltrosProduto(String situacao, int pagina, int limite) {

		private int criterio() {
			return switch (situacao) {
				case "INATIVOS" -> 3;
				case "TODOS" -> 1;
				default -> 2;
			};
		}

	}

}
