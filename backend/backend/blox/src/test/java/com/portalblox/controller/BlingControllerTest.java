package com.portalblox.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingDeposito;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.DepositoService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BlingController.class)
@Import(DepositoService.class)
class BlingControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BlingClient blingClient;

	@Test
	void respondeConectadoComODepositoPadrao() throws Exception {
		given(blingClient.listarDepositos(1)).willReturn(List.of(
				new BlingDeposito(1L, "Depósito Geral", 1, true, false)));

		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.conectado").value(true))
				.andExpect(jsonPath("$.depositoPadrao.id").value(1))
				.andExpect(jsonPath("$.depositoPadrao.descricao").value("Depósito Geral"));
	}

	@Test
	void consultaOBlingACadaChamada() throws Exception {
		given(blingClient.listarDepositos(1)).willReturn(List.of(
				new BlingDeposito(1L, "Depósito Geral", 1, true, false)));

		mockMvc.perform(get("/bling/status")).andExpect(status().isOk());
		mockMvc.perform(get("/bling/status")).andExpect(status().isOk());

		verify(blingClient, times(2)).listarDepositos(1);
	}

	@Test
	void consultaBemSucedidaAtualizaODepositoArmazenado() throws Exception {
		given(blingClient.listarDepositos(1))
				.willReturn(List.of(new BlingDeposito(1L, "Depósito Geral", 1, true, false)))
				.willReturn(List.of(new BlingDeposito(2L, "Depósito Loja 2", 1, true, false)));

		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.depositoPadrao.id").value(1));
		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.depositoPadrao.id").value(2))
				.andExpect(jsonPath("$.depositoPadrao.descricao").value("Depósito Loja 2"));
	}

	@Test
	void responde502QuandoNaoHaDepositoPadrao() throws Exception {
		given(blingClient.listarDepositos(1)).willReturn(List.of(
				new BlingDeposito(1L, "Depósito Geral", 1, false, false)));

		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.status").value(502))
				.andExpect(jsonPath("$.mensagem")
						.value("Nenhum depósito padrão configurado no Bling."))
				.andExpect(jsonPath("$.erros").isArray())
				.andExpect(jsonPath("$.erros").isEmpty());
	}

	@Test
	void responde503QuandoOBlingFicaIndisponivelMesmoComDepositoArmazenado() throws Exception {
		given(blingClient.listarDepositos(1))
				.willReturn(List.of(new BlingDeposito(1L, "Depósito Geral", 1, true, false)))
				.willThrow(new BlingException(BlingException.Tipo.INDISPONIVEL,
						"Não foi possível falar com o Bling. Tente de novo."));

		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.depositoPadrao.id").value(1));
		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.status").value(503))
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível falar com o Bling. Tente de novo."));
	}

	@Test
	void responde429QuandoOBlingLimitaAsRequisicoes() throws Exception {
		given(blingClient.listarDepositos(1)).willThrow(new BlingException(
				BlingException.Tipo.COTA,
				"O Bling atingiu o limite de requisições. Tente de novo em alguns segundos."));

		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.status").value(429))
				.andExpect(jsonPath("$.mensagem")
						.value("O Bling atingiu o limite de requisições. Tente de novo em alguns segundos."))
				.andExpect(jsonPath("$.erros").isArray())
				.andExpect(jsonPath("$.erros").isEmpty());
	}

	@Test
	void responde502QuandoAIntegracaoNaoEstaConfigurada() throws Exception {
		given(blingClient.listarDepositos(1)).willThrow(new BlingException(
				BlingException.Tipo.AUTENTICACAO,
				"A integração com o Bling não está configurada corretamente."));

		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isBadGateway())
				.andExpect(jsonPath("$.status").value(502))
				.andExpect(jsonPath("$.mensagem")
						.value("A integração com o Bling não está configurada corretamente."))
				.andExpect(jsonPath("$.erros").isEmpty());
	}

	@Test
	void responde503QuandoOBlingNaoResponde() throws Exception {
		given(blingClient.listarDepositos(1)).willThrow(new BlingException(
				BlingException.Tipo.INDISPONIVEL,
				"Não foi possível falar com o Bling. Tente de novo."));

		mockMvc.perform(get("/bling/status"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.status").value(503))
				.andExpect(jsonPath("$.mensagem")
						.value("Não foi possível falar com o Bling. Tente de novo."))
				.andExpect(jsonPath("$.erros").isEmpty());
	}

}
