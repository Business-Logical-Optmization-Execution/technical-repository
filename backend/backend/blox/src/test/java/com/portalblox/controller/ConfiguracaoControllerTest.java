package com.portalblox.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.portalblox.bling.BlingException;
import com.portalblox.dto.ConfiguracaoRequestDto;
import com.portalblox.dto.ConfiguracaoResponseDto;
import com.portalblox.entity.Configuracao;
import com.portalblox.service.ConfiguracaoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConfiguracaoControllerTest {

	@Mock
	private ConfiguracaoService configuracaoService;

	@InjectMocks
	private ConfiguracaoController configuracaoController;

	@Test
	void contaNoBlingAntesDeGravar() {
		given(configuracaoService.contarProdutosComMinimoProprio()).willReturn(9L);
		given(configuracaoService.atualizar(6, false)).willReturn(new Configuracao(1, 6, false));

		ConfiguracaoResponseDto resposta = configuracaoController.atualizar(request(6, false)).getBody();

		InOrder ordem = inOrder(configuracaoService);
		ordem.verify(configuracaoService).contarProdutosComMinimoProprio();
		ordem.verify(configuracaoService).atualizar(6, false);
		assertEquals(9L, resposta.getProdutosComMinimoProprio());
	}

	@Test
	void falhaDoBlingNaContagemNaoGravaAConfiguracao() {
		given(configuracaoService.contarProdutosComMinimoProprio())
				.willThrow(new BlingException(BlingException.Tipo.INDISPONIVEL, "Bling fora do ar"));

		assertThrows(BlingException.class, () -> configuracaoController.atualizar(request(6, false)));
		verify(configuracaoService, never()).atualizar(any(), any());
	}

	private ConfiguracaoRequestDto request(Integer estoqueMinimoGlobal, Boolean exibirFotos) {
		ConfiguracaoRequestDto dto = new ConfiguracaoRequestDto();
		dto.setEstoqueMinimoGlobal(estoqueMinimoGlobal);
		dto.setExibirFotos(exibirFotos);
		return dto;
	}

}
