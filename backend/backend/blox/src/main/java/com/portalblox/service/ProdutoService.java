package com.portalblox.service;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.BlingProduto;
import com.portalblox.bling.BlingSaldo;
import com.portalblox.bling.DepositoService;
import com.portalblox.dto.ProdutoAtualizacaoRequestDto;
import com.portalblox.dto.ProdutoQuantidadeRequestDto;
import com.portalblox.dto.ProdutoRequestDto;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.exception.FuncionalidadePendenteException;
import com.portalblox.exception.ProdutoNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.mapper.ProdutoMapper;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Na V1 o produto vive no Bling. Enquanto B4 e B5 nao refazem estas operacoes
 * sobre o Bling, todas respondem 501.
 */
@Service
public class ProdutoService {

	private static final int LIMITE_CATALOGO = 100;

	private static final int LIMITE_PAGINA_PADRAO = 25;

	private static final String TIPO_PRODUTO = "PS";

	private static final Set<String> SITUACOES = Set.of("ATIVOS", "INATIVOS", "TODOS");

	private static final Comparator<BlingProduto> ORDEM_PRODUTOS = Comparator
			.comparing((BlingProduto produto) -> normalizar(produto.nome()))
			.thenComparing(BlingProduto::id, Comparator.nullsLast(Long::compareTo));

	private final BlingClient blingClient;

	private final DepositoService depositoService;

	private final ConfiguracaoService configuracaoService;

	public ProdutoService(BlingClient blingClient, DepositoService depositoService,
			ConfiguracaoService configuracaoService) {
		this.blingClient = blingClient;
		this.depositoService = depositoService;
		this.configuracaoService = configuracaoService;
	}

	public List<ProdutoResponseDto> listar(String termo, String situacao, Integer pagina, Integer limite) {
		FiltrosProduto filtros = validarFiltros(situacao, pagina, limite);
		List<String> palavras = palavrasDoTermo(termo);
		List<BlingProduto> detalhes = new ArrayList<>();

		for (BlingProduto produto : buscarCatalogo(filtros.criterio())) {
			BlingProduto detalhe = blingClient.buscarProduto(produto.id());
			if (detalhe != null && correspondeAoTermo(detalhe, palavras)) {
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
		Map<Long, Integer> saldos = buscarSaldos(idsDaPagina);
		int estoqueMinimoGlobal = configuracaoService.obterEstoqueMinimoGlobal();

		return produtosDaPagina.stream()
				.map(produto -> ProdutoMapper.toResponseDto(produto,
						saldos.getOrDefault(produto.id(), 0), estoqueMinimoGlobal))
				.toList();
	}

	public ProdutoResponseDto buscarPorId(Long id) {
		BlingProduto produto;
		try {
			produto = blingClient.buscarProduto(id);
		}
		catch (BlingException excecao) {
			if (excecao.getTipo() == BlingException.Tipo.NAO_ENCONTRADO) {
				throw new ProdutoNaoEncontradoException();
			}
			throw excecao;
		}
		if (produto == null) {
			throw new ProdutoNaoEncontradoException();
		}

		int quantidade = buscarSaldos(List.of(id)).getOrDefault(id, 0);
		return ProdutoMapper.toResponseDto(produto, quantidade,
				configuracaoService.obterEstoqueMinimoGlobal());
	}

	public ProdutoResponseDto cadastrar(ProdutoRequestDto dto) {
		// Refeito em B5
		throw new FuncionalidadePendenteException("B5");
	}

	public ProdutoResponseDto atualizar(Long id, ProdutoAtualizacaoRequestDto dto) {
		// Refeito em B5
		throw new FuncionalidadePendenteException("B5");
	}

	public ProdutoResponseDto ajustarQuantidade(Long id, ProdutoQuantidadeRequestDto dto) {
		// Refeito em B5 (a rota PATCH /produtos/{id}/quantidade sai no B5)
		throw new FuncionalidadePendenteException("B5");
	}

	public void inativar(Long id) {
		// Refeito em B5 (a rota DELETE /produtos/{id} sai no B5; a inativacao passa a ser POST /produtos/{id}/inativar)
		throw new FuncionalidadePendenteException("B5");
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

	private List<BlingProduto> buscarCatalogo(int criterio) {
		Map<Long, BlingProduto> produtos = new LinkedHashMap<>();
		for (int filtroSaldo : new int[] { 0, 1, 2 }) {
			Set<Long> idsDoFiltro = new LinkedHashSet<>();
			int pagina = 1;
			while (true) {
				List<BlingProduto> lote = blingClient.listarProdutos(pagina, LIMITE_CATALOGO,
						TIPO_PRODUTO, criterio, filtroSaldo);
				boolean encontrouIdNovo = false;
				for (BlingProduto produto : lote) {
					if (produto != null && produto.id() != null) {
						if (idsDoFiltro.add(produto.id())) {
							encontrouIdNovo = true;
						}
						produtos.putIfAbsent(produto.id(), produto);
					}
				}
				// Uma página cheia sem IDs novos indica que a API parou de avançar;
				// continuar só repetiria o mesmo lote indefinidamente.
				if (lote.size() < LIMITE_CATALOGO || !encontrouIdNovo) {
					break;
				}
				pagina++;
			}
		}
		return new ArrayList<>(produtos.values());
	}

	private Map<Long, Integer> buscarSaldos(List<Long> ids) {
		List<Long> idsUnicos = new ArrayList<>(new LinkedHashSet<>(ids));
		Map<Long, Integer> quantidades = new LinkedHashMap<>();
		for (Long id : idsUnicos) {
			if (id != null) {
				quantidades.put(id, 0);
			}
		}
		if (quantidades.isEmpty()) {
			return quantidades;
		}

		Long depositoId = depositoService.depositoPadrao().id();
		for (int filtroSaldo : new int[] { 1, 2 }) {
			for (int inicio = 0; inicio < idsUnicos.size(); inicio += LIMITE_CATALOGO) {
				List<Long> lote = idsUnicos.subList(inicio,
						Math.min(inicio + LIMITE_CATALOGO, idsUnicos.size()));
				for (BlingSaldo saldo : blingClient.buscarSaldos(depositoId, lote, filtroSaldo)) {
					if (saldo == null || saldo.produto() == null || saldo.produto().id() == null) {
						continue;
					}
					Long id = saldo.produto().id();
					if (quantidades.containsKey(id)) {
						quantidades.put(id, saldo.saldoFisicoTotal() == null ? 0 : saldo.saldoFisicoTotal());
					}
				}
			}
		}
		return quantidades;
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
