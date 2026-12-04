package com.portalblox.service;

import com.portalblox.bling.BlingProduto;
import com.portalblox.dto.ItemAnaliseResponseDto;
import com.portalblox.dto.ProdutoResponseDto;
import com.portalblox.entity.SituacaoEstoque;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.mapper.ProdutoMapper;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Classifica o catálogo ativo do Bling e alimenta a análise, o Dashboard e as
 * Configurações com a mesma regra de A.5.
 */
@Service
public class AnaliseEstoqueService {

	private static final int CRITERIO_ATIVOS = 2;

	private static final Set<SituacaoEstoque> SITUACOES_DA_ANALISE = Set.of(
			SituacaoEstoque.NEGATIVO, SituacaoEstoque.ZERADO, SituacaoEstoque.BAIXO);

	private static final Comparator<ItemAnaliseResponseDto> ORDEM_ANALISE = Comparator
			.comparingInt((ItemAnaliseResponseDto item) -> item.getSituacao().getOrdem())
			.thenComparing(AnaliseEstoqueService::compararProporcao)
			.thenComparing((ItemAnaliseResponseDto item) -> normalizar(item.getNome()))
			.thenComparing(ItemAnaliseResponseDto::getId, Comparator.nullsLast(Long::compareTo));

	private final CatalogoService catalogoService;

	private final ConfiguracaoService configuracaoService;

	public AnaliseEstoqueService(CatalogoService catalogoService, ConfiguracaoService configuracaoService) {
		this.catalogoService = catalogoService;
		this.configuracaoService = configuracaoService;
	}

	/** Lista os itens que exigem atenção, já ordenados e filtrados. */
	public List<ItemAnaliseResponseDto> listar(String situacao) {
		Set<SituacaoEstoque> filtro = situacoesPedidas(situacao);
		return classificarCatalogo().stream()
				.filter(item -> filtro.contains(item.getSituacao()))
				.sorted(ORDEM_ANALISE)
				.toList();
	}

	/**
	 * Conta as classes sem somar uma na outra. O total inclui os produtos OK,
	 * que não aparecem na análise.
	 */
	public ContagemEstoque contar() {
		List<ItemAnaliseResponseDto> itens = classificarCatalogo();
		long negativos = contar(itens, SituacaoEstoque.NEGATIVO);
		long zerados = contar(itens, SituacaoEstoque.ZERADO);
		long baixos = contar(itens, SituacaoEstoque.BAIXO);
		return new ContagemEstoque(itens.size(), baixos, zerados, negativos);
	}

	private List<ItemAnaliseResponseDto> classificarCatalogo() {
		List<BlingProduto> detalhes = catalogoService.buscarDetalhes(
				catalogoService.buscarCatalogo(CRITERIO_ATIVOS));
		if (detalhes.isEmpty()) {
			return List.of();
		}

		Map<Long, Integer> saldos = catalogoService.buscarSaldos(
				detalhes.stream().map(BlingProduto::id).toList());
		int estoqueMinimoGlobal = configuracaoService.obterEstoqueMinimoGlobal();

		List<ItemAnaliseResponseDto> itens = new ArrayList<>();
		for (BlingProduto detalhe : detalhes) {
			int quantidade = saldos.getOrDefault(detalhe.id(), 0);
			ProdutoResponseDto produto = ProdutoMapper.toResponseDto(detalhe, quantidade,
					estoqueMinimoGlobal);
			SituacaoEstoque situacao = SituacaoEstoque.classificar(quantidade,
					produto.getEstoqueMinimoEfetivo());
			itens.add(ItemAnaliseResponseDto.de(produto, situacao));
		}
		return itens;
	}

	private long contar(List<ItemAnaliseResponseDto> itens, SituacaoEstoque situacao) {
		return itens.stream().filter(item -> item.getSituacao() == situacao).count();
	}

	private Set<SituacaoEstoque> situacoesPedidas(String situacao) {
		if (situacao == null || situacao.isBlank()) {
			return SITUACOES_DA_ANALISE;
		}

		Set<SituacaoEstoque> pedidas = EnumSet.noneOf(SituacaoEstoque.class);
		for (String parte : situacao.split(",")) {
			String valor = parte.trim().toUpperCase(Locale.ROOT);
			if (valor.isEmpty()) {
				continue;
			}
			SituacaoEstoque pedida = situacaoDe(valor);
			if (pedida == null || !pedida.entraNaAnalise()) {
				throw new ValidacaoException("situacao", "Use NEGATIVO, ZERADO ou BAIXO.");
			}
			pedidas.add(pedida);
		}
		if (pedidas.isEmpty()) {
			throw new ValidacaoException("situacao", "Use NEGATIVO, ZERADO ou BAIXO.");
		}
		return pedidas;
	}

	private SituacaoEstoque situacaoDe(String valor) {
		try {
			return SituacaoEstoque.valueOf(valor);
		}
		catch (IllegalArgumentException excecao) {
			return null;
		}
	}

	/** Baixos: menor proporção quantidade / mínimo efetivo primeiro. */
	private static int compararProporcao(ItemAnaliseResponseDto a, ItemAnaliseResponseDto b) {
		if (a.getSituacao() != SituacaoEstoque.BAIXO || b.getSituacao() != SituacaoEstoque.BAIXO) {
			return 0;
		}
		long proporcaoA = (long) a.getQuantidade() * b.getEstoqueMinimoEfetivo();
		long proporcaoB = (long) b.getQuantidade() * a.getEstoqueMinimoEfetivo();
		return Long.compare(proporcaoA, proporcaoB);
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

	public record ContagemEstoque(long total, long baixos, long zerados, long negativos) {
	}

}
