package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.portalblox.bling.BlingProduto;
import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditoria;
import com.portalblox.entity.Configuracao;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.Usuario;
import com.portalblox.repository.ConfiguracaoRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConfiguracaoServiceTest {

	@Mock
	private ConfiguracaoRepository configuracaoRepository;

	@Mock
	private CatalogoService catalogoService;

	@Mock
	private AuditoriaService auditoriaService;

	@InjectMocks
	private ConfiguracaoService configuracaoService;

	private final Usuario marcia = new Usuario();

	@Test
	void alteracaoDoMinimoRegistraSoOQueMudou() {
		EventoAuditoria evento = atualizarDe5ParaMinimo(6);

		assertEquals(AcaoAuditoria.CONFIGURACAO_ALTERADA, evento.acao());
		assertEquals(AlvoAuditoria.CONFIGURACAO, evento.alvo().tipo());
		assertNull(evento.alvo().id());
		assertEquals("Configurações", evento.alvo().descricao());
		assertEquals("Estoque mínimo global: 5 → 6", evento.detalhe());
	}

	@Test
	void valoresIguaisTemDetalheNulo() {
		assertNull(atualizarDe5ParaMinimo(5).detalhe());
	}

	@Test
	void fotosAparecemComoSimENao() {
		given(configuracaoRepository.findById(1)).willReturn(Optional.of(new Configuracao(1, 5, true)));
		given(configuracaoRepository.save(any())).willAnswer(chamada -> chamada.getArgument(0));

		configuracaoService.atualizar(new Configuracao(null, 5, false), marcia);

		assertEquals("Exibir fotos: sim → não", eventoRegistrado().detalhe());
	}

	private EventoAuditoria atualizarDe5ParaMinimo(int minimo) {
		given(configuracaoRepository.findById(1)).willReturn(Optional.of(new Configuracao(1, 5, true)));
		given(configuracaoRepository.save(any())).willAnswer(chamada -> chamada.getArgument(0));

		configuracaoService.atualizar(new Configuracao(null, minimo, true), marcia);

		return eventoRegistrado();
	}

	private EventoAuditoria eventoRegistrado() {
		ArgumentCaptor<EventoAuditoria> captor = ArgumentCaptor.forClass(EventoAuditoria.class);
		verify(auditoriaService).registrar(eq(marcia), captor.capture());
		return captor.getValue();
	}

	@Test
	void contaSomenteProdutosAtivosComMinimoProprioMaiorQueZero() {
		List<BlingProduto> detalhes = List.of(
				produto(1L, 5),
				produto(2L, 0),
				produto(3L, null));
		given(catalogoService.buscarCatalogoAtivo()).willReturn(detalhes);
		given(catalogoService.buscarDetalhes(anyList())).willReturn(detalhes);

		assertEquals(1L, configuracaoService.contarProdutosComMinimoProprio());
	}

	private BlingProduto produto(Long id, Integer minimo) {
		return new BlingProduto(id, "00000" + id, "Produto " + id, new BigDecimal("10.0"), "A",
				null, null, "Ferragens Óttimos", "UN", new BlingProduto.Estoque(minimo, "A1", 0));
	}

}
