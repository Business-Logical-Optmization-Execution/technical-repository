package com.portalblox.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portalblox.bling.BlingException;
import com.portalblox.entity.Configuracao;
import com.portalblox.entity.Usuario;
import com.portalblox.repository.UsuarioRepository;
import com.portalblox.service.AutorDaAcao;
import com.portalblox.service.ConfiguracaoService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(ConfiguracaoController.class)
@Import(AutorDaAcao.class)
class ConfiguracaoControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ConfiguracaoService configuracaoService;

	@MockitoBean
	private UsuarioRepository usuarioRepository;

	@Test
	void contaNoBlingAntesDeGravar() throws Exception {
		Usuario marcia = autorExistente(true);
		given(configuracaoService.contarProdutosComMinimoProprio()).willReturn(9L);
		given(configuracaoService.atualizar(any(), eq(marcia))).willReturn(new Configuracao(1, 6, false));

		mockMvc.perform(atualizacao().header("X-Usuario-Id", "1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estoqueMinimoGlobal").value(6))
				.andExpect(jsonPath("$.produtosComMinimoProprio").value(9));

		InOrder ordem = inOrder(configuracaoService);
		ordem.verify(configuracaoService).contarProdutosComMinimoProprio();
		ordem.verify(configuracaoService).atualizar(any(), eq(marcia));
	}

	@Test
	void falhaDoBlingNaContagemNaoGravaAConfiguracao() throws Exception {
		autorExistente(true);
		given(configuracaoService.contarProdutosComMinimoProprio())
				.willThrow(new BlingException(BlingException.Tipo.INDISPONIVEL, "Bling fora do ar"));

		mockMvc.perform(atualizacao().header("X-Usuario-Id", "1"))
				.andExpect(status().isServiceUnavailable());

		verify(configuracaoService, never()).atualizar(any(), any());
	}

	@Test
	void semCabecalhoNaoConsultaOBlingNemGrava() throws Exception {
		mockMvc.perform(atualizacao())
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("Informe o usuário que fez a ação."));

		verifyNoInteractions(configuracaoService);
	}

	@Test
	void autorInativoResponde422SemGravar() throws Exception {
		autorExistente(false);

		mockMvc.perform(atualizacao().header("X-Usuario-Id", "1"))
				.andExpect(status().isUnprocessableEntity());

		verifyNoInteractions(configuracaoService);
	}

	private Usuario autorExistente(boolean ativo) {
		Usuario autor = new Usuario();
		autor.setAtivo(ativo);
		given(usuarioRepository.findById(1)).willReturn(Optional.of(autor));
		return autor;
	}

	private MockHttpServletRequestBuilder atualizacao() {
		return put("/configuracoes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"estoqueMinimoGlobal\":6,\"exibirFotos\":false}");
	}

}
