package com.portalblox.service;

import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditado;
import com.portalblox.entity.Configuracao;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.Usuario;
import com.portalblox.repository.ConfiguracaoRepository;
import com.portalblox.service.auditoria.DetalheAlteracao;
import com.portalblox.service.auditoria.DetalheAlteracao.Campo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfiguracaoService {

	private static final int ID_UNICO = 1;
	private static final int ESTOQUE_MINIMO_GLOBAL_PADRAO = 5;
	private static final boolean EXIBIR_FOTOS_PADRAO = true;

	private final ConfiguracaoRepository configuracaoRepository;

	private final CatalogoService catalogoService;

	private final AuditoriaService auditoriaService;

	public ConfiguracaoService(ConfiguracaoRepository configuracaoRepository,
			CatalogoService catalogoService,
			AuditoriaService auditoriaService) {
		this.configuracaoRepository = configuracaoRepository;
		this.catalogoService = catalogoService;
		this.auditoriaService = auditoriaService;
	}

	/**
	 * Le a linha unica sem cria-la. Sem linha persistida, devolve os padroes.
	 */
	public Configuracao obterConfiguracao() {
		return configuracaoRepository.findById(ID_UNICO)
				.orElseGet(() -> new Configuracao(ID_UNICO, ESTOQUE_MINIMO_GLOBAL_PADRAO, EXIBIR_FOTOS_PADRAO));
	}

	@Transactional
	public Configuracao atualizar(Configuracao nova, Usuario autor) {
		Configuracao atual = obterConfiguracao();
		// O detalhe e montado antes de gravar: o save altera a mesma instancia gerenciada.
		String detalhe = mudancas(atual, nova);
		Configuracao salva = configuracaoRepository.save(
				new Configuracao(ID_UNICO, nova.getEstoqueMinimoGlobal(), nova.getExibirFotos()));
		auditoriaService.registrar(autor, new EventoAuditoria(
				AcaoAuditoria.CONFIGURACAO_ALTERADA, AlvoAuditado.configuracao(), detalhe));
		return salva;
	}

	private String mudancas(Configuracao antes, Configuracao depois) {
		return new DetalheAlteracao()
				.comparar(new Campo("Estoque mínimo global",
						antes.getEstoqueMinimoGlobal(), depois.getEstoqueMinimoGlobal()))
				.comparar(new Campo("Exibir fotos",
						simOuNao(antes.getExibirFotos()), simOuNao(depois.getExibirFotos())))
				.texto();
	}

	private String simOuNao(Boolean valor) {
		return Boolean.TRUE.equals(valor) ? "sim" : "não";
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
