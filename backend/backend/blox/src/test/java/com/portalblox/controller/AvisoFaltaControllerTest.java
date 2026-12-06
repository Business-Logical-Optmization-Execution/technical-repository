package com.portalblox.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portalblox.entity.AvisoFalta;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.ProdutoInativoException;
import com.portalblox.exception.ProdutoNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.service.AvisoFaltaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AvisoFaltaController.class)
class AvisoFaltaControllerTest {

	private static final String PEDIDO = "{\"produtoId\":6423817761,\"usuarioId\":4,\"observacao\":\"acabou\"}";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AvisoFaltaService avisoFaltaService;

	@Test
	void primeiroAvisoResponde201ComSomadoFalso() throws Exception {
		given(avisoFaltaService.registrar(6423817761L, 4, "acabou", null)).willReturn(aviso(false));

		mockMvc.perform(post("/avisos-falta").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("ABERTO"))
				.andExpect(jsonPath("$.quantidadeAvisos").value(1))
				.andExpect(jsonPath("$.somado").value(false))
				.andExpect(jsonPath("$.produto.id").value(6423817761L))
				.andExpect(jsonPath("$.produto.sku").value("000401"))
				.andExpect(jsonPath("$.produto.nome").value("Fita Métrica 5 m"));
	}

	@Test
	void avisoSomadoResponde200ComSomadoVerdadeiro() throws Exception {
		given(avisoFaltaService.registrar(6423817761L, 4, "acabou", null)).willReturn(aviso(true));

		mockMvc.perform(post("/avisos-falta").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.quantidadeAvisos").value(2))
				.andExpect(jsonPath("$.somado").value(true));
	}

	@Test
	void ocabecalhoDeAutorChegaAoService() throws Exception {
		given(avisoFaltaService.registrar(any(), any(), any(), any())).willReturn(aviso(false));

		mockMvc.perform(post("/avisos-falta").header("X-Usuario-Id", "4")
				.contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isCreated());

		verify(avisoFaltaService).registrar(6423817761L, 4, "acabou", "4");
	}

	@Test
	void semCabecalhoOServiceRecebeNulo() throws Exception {
		given(avisoFaltaService.registrar(any(), any(), any(), isNull())).willReturn(aviso(false));

		mockMvc.perform(post("/avisos-falta").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isCreated());

		verify(avisoFaltaService).registrar(eq(6423817761L), eq(4), eq("acabou"), isNull());
	}

	@Test
	void cabecalhoDivergenteResponde400NoCampoUsuarioId() throws Exception {
		given(avisoFaltaService.registrar(6423817761L, 4, "acabou", "3"))
				.willThrow(new ValidacaoException("usuarioId", "Informe o mesmo usuário do cabeçalho X-Usuario-Id."));

		mockMvc.perform(post("/avisos-falta").header("X-Usuario-Id", "3")
				.contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros[0].campo").value("usuarioId"))
				.andExpect(jsonPath("$.erros[0].mensagem").value("Informe o mesmo usuário do cabeçalho X-Usuario-Id."));
	}

	@Test
	void produtoOuUsuarioAusenteResponde400SemChamarOService() throws Exception {
		mockMvc.perform(post("/avisos-falta").contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":4}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros[0].campo").value("produtoId"));

		mockMvc.perform(post("/avisos-falta").contentType(MediaType.APPLICATION_JSON)
				.content("{\"produtoId\":6423817761}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros[0].campo").value("usuarioId"));

		verifyNoInteractions(avisoFaltaService);
	}

	@Test
	void observacaoLongaResponde400() throws Exception {
		String longa = "x".repeat(256);

		mockMvc.perform(post("/avisos-falta").contentType(MediaType.APPLICATION_JSON)
				.content("{\"produtoId\":6423817761,\"usuarioId\":4,\"observacao\":\"" + longa + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros[0].campo").value("observacao"));

		verifyNoInteractions(avisoFaltaService);
	}

	@Test
	void produtoInexistenteNoBlingResponde404() throws Exception {
		given(avisoFaltaService.registrar(any(), any(), any(), any())).willThrow(new ProdutoNaoEncontradoException());

		mockMvc.perform(post("/avisos-falta").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isNotFound());
	}

	@Test
	void produtoInativoResponde422() throws Exception {
		given(avisoFaltaService.registrar(any(), any(), any(), any()))
				.willThrow(new ProdutoInativoException("Produto inativo não aceita aviso de falta."));

		mockMvc.perform(post("/avisos-falta").contentType(MediaType.APPLICATION_JSON).content(PEDIDO))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.mensagem").value("Produto inativo não aceita aviso de falta."));
	}

	private static AvisoFalta aviso(boolean somado) {
		Usuario valdir = new Usuario();
		valdir.setId(4);
		valdir.setNome("Valdir");
		AvisoFalta aviso = new AvisoFalta(6423817761L, "000401", "Fita Métrica 5 m", valdir, "acabou");
		if (somado) {
			aviso.somarAviso();
		}
		return aviso;
	}

}
