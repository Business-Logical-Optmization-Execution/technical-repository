package com.portalblox.service;

import com.portalblox.entity.Configuracao;
import com.portalblox.repository.ConfiguracaoRepository;
import org.springframework.stereotype.Service;

@Service
public class ConfiguracaoService {

	private static final int ID_UNICO = 1;
	private static final int ESTOQUE_MINIMO_GLOBAL_PADRAO = 5;
	private static final boolean EXIBIR_FOTOS_PADRAO = true;

	private final ConfiguracaoRepository configuracaoRepository;

	private final CatalogoService catalogoService;

	public ConfiguracaoService(ConfiguracaoRepository configuracaoRepository,
			CatalogoService catalogoService) {
		this.configuracaoRepository = configuracaoRepository;
		this.catalogoService = catalogoService;
	}

	/**
	 * Le a linha unica sem cria-la. Sem linha persistida, devolve os padroes.
	 */
	public Configuracao obterConfiguracao() {
		return configuracaoRepository.findById(ID_UNICO)
				.orElseGet(() -> new Configuracao(ID_UNICO, ESTOQUE_MINIMO_GLOBAL_PADRAO, EXIBIR_FOTOS_PADRAO));
	}

	public Configuracao atualizar(Integer estoqueMinimoGlobal, Boolean exibirFotos) {
		return configuracaoRepository.save(new Configuracao(ID_UNICO, estoqueMinimoGlobal, exibirFotos));
	}

	public int obterEstoqueMinimoGlobal() {
		return obterConfiguracao().getEstoqueMinimoGlobal();
	}

	/**
	 * Conta os produtos ativos do Bling com mínimo próprio (estoque.minimo > 0).
	 * Usa o mesmo percurso do catálogo que a análise e o Dashboard.
	 */
	public Long contarProdutosComMinimoProprio() {
		return catalogoService.buscarDetalhes(catalogoService.buscarCatalogoAtivo()).stream()
				.filter(produto -> produto.estoque() != null
						&& produto.estoque().minimo() != null
						&& produto.estoque().minimo() > 0)
				.count();
	}

}
