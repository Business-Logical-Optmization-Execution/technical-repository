package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;

import com.portalblox.bling.BlingProduto;
import com.portalblox.repository.ConfiguracaoRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConfiguracaoServiceTest {

	@Mock
	private ConfiguracaoRepository configuracaoRepository;

	@Mock
	private CatalogoService catalogoService;

	@InjectMocks
	private ConfiguracaoService configuracaoService;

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
