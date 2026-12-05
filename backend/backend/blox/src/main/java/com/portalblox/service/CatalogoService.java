package com.portalblox.service;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingProduto;
import com.portalblox.bling.BlingSaldo;
import com.portalblox.bling.DepositoService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Percurso comum do catálogo do Bling, criado no B4 e reaproveitado pelo B7.
 * Mantém a integração com o Bling em um só lugar: listagem com os três filtros
 * de saldo, busca de detalhes e leitura de saldos em lotes.
 */
@Service
public class CatalogoService {

	private static final int LIMITE_CATALOGO = 100;

	private static final String TIPO_PRODUTO = "PS";

	private static final int CRITERIO_ATIVOS = 2;

	private final BlingClient blingClient;

	private final DepositoService depositoService;

	public CatalogoService(BlingClient blingClient, DepositoService depositoService) {
		this.blingClient = blingClient;
		this.depositoService = depositoService;
	}

	/** Catálogo só com os produtos ativos (`criterio=2`), usado pela análise, Dashboard e Configurações. */
	public List<BlingProduto> buscarCatalogoAtivo() {
		return buscarCatalogo(CRITERIO_ATIVOS);
	}

	/**
	 * Percorre o catálogo página a página com os filtros de saldo 0, 1 e 2 e junta
	 * os resultados sem repetir IDs. Sem os três filtros, produtos zerados e
	 * negativos desaparecem da listagem.
	 */
	public List<BlingProduto> buscarCatalogo(int criterio) {
		Map<Long, BlingProduto> produtos = new LinkedHashMap<>();
		for (int filtroSaldo : new int[] { 0, 1, 2 }) {
			LinkedHashSet<Long> idsDoFiltro = new LinkedHashSet<>();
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

	/** Busca o detalhe completo de cada produto do catálogo, ignorando nulos. */
	public List<BlingProduto> buscarDetalhes(List<BlingProduto> produtos) {
		List<BlingProduto> detalhes = new ArrayList<>();
		for (BlingProduto produto : produtos) {
			if (produto == null || produto.id() == null) {
				continue;
			}
			BlingProduto detalhe = blingClient.buscarProduto(produto.id());
			if (detalhe != null) {
				detalhes.add(detalhe);
			}
		}
		return detalhes;
	}

	/**
	 * Lê o saldo físico do depósito padrão em lotes. Consulta os filtros 1 e 2;
	 * o produto que não vier em nenhum dos dois tem saldo 0.
	 */
	public Map<Long, Integer> buscarSaldos(List<Long> ids) {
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

}
