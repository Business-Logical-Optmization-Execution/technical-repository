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

	public ConfiguracaoService(ConfiguracaoRepository configuracaoRepository) {
		this.configuracaoRepository = configuracaoRepository;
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
	 * Nulo ate o B7 recontar os produtos ativos do Bling com minimo proprio.
	 * Um zero pareceria um resultado real; o nulo deixa claro que ainda nao foi calculado.
	 */
	public Long contarProdutosComMinimoProprio() {
		// Refeito em B7
		return null;
	}

}
