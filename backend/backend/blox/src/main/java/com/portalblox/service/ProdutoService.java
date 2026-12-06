package com.portalblox.service;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.BlingProduto;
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

	private static final int LIMITE_PAGINA_PADRAO = 25;

	private static final Set<String> SITUACOES = Set.of("ATIVOS", "INATIVOS", "TODOS");

	private static final Comparator<BlingProduto> ORDEM_PRODUTOS = Comparator
			.comparing((BlingProduto produto) -> normalizar(produto.nome()))
			.thenComparing(BlingProduto::id, Comparator.nullsLast(Long::compareTo));

	private final BlingClient blingClient;

	private final CatalogoService catalogoService;

	private final ConfiguracaoService configuracaoService;

	public ProdutoService(BlingClient blingClient, CatalogoService catalogoService,
			ConfiguracaoService configuracaoService) {
		this.blingClient = blingClient;
		this.catalogoService = catalogoService;
		this.configuracaoService = configuracaoService;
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

		int quantidade = catalogoService.buscarSaldos(List.of(id)).getOrDefault(id, 0);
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
