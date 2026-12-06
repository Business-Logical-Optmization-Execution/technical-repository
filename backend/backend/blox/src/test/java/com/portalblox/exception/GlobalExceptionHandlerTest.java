package com.portalblox.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.portalblox.bling.BlingException;
import com.portalblox.dto.ErroResponseDto;
import com.portalblox.dto.ResultadoEscrita;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class GlobalExceptionHandlerTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	@Test
	void saidaAcimaDoSaldoViraNaoAplicadoComAMensagemDaRegra() {
		ResponseEntity<ErroResponseDto> resposta = handler.tratarEscritaNaoAplicada(
				new EscritaNaoAplicadaException(new SaldoInsuficienteException(100, 2)));

		ErroResponseDto corpo = resposta.getBody();
		assertEquals(422, resposta.getStatusCode().value());
		assertEquals(422, corpo.getStatus());
		assertEquals("Não dá para tirar 100 un.: a quantidade atual é 2 un.", corpo.getMensagem());
		assertEquals(0, corpo.getErros().size());
		assertEquals(ResultadoEscrita.NAO_APLICADO, corpo.getResultado());
	}

	@Test
	void campoInvalidoNaEscritaTrazOCampoENaoAplicado() {
		ResponseEntity<ErroResponseDto> resposta = handler.tratarEscritaNaoAplicada(
				new EscritaNaoAplicadaException(new ValidacaoException("usuarioId", "Informe o mesmo usuário do cabeçalho.")));

		ErroResponseDto corpo = resposta.getBody();
		assertEquals(400, resposta.getStatusCode().value());
		assertEquals("usuarioId", corpo.getErros().get(0).getCampo());
		assertEquals(ResultadoEscrita.NAO_APLICADO, corpo.getResultado());
	}

	@Test
	void bling503NaEscritaContinuaSendoNaoAplicado() {
		ResponseEntity<ErroResponseDto> resposta = handler.tratarEscritaNaoAplicada(
				new EscritaNaoAplicadaException(new BlingException(BlingException.Tipo.INDISPONIVEL,
						"Não foi possível falar com o Bling. Tente de novo.")));

		ErroResponseDto corpo = resposta.getBody();
		assertEquals(503, resposta.getStatusCode().value());
		assertEquals("Não foi possível falar com o Bling. Tente de novo.", corpo.getMensagem());
		assertEquals(ResultadoEscrita.NAO_APLICADO, corpo.getResultado());
	}

	@Test
	void cotaDoBlingNaEscritaVira429ComNaoAplicado() {
		ResponseEntity<ErroResponseDto> resposta = handler.tratarEscritaNaoAplicada(
				new EscritaNaoAplicadaException(new BlingException(BlingException.Tipo.COTA, "cota")));

		assertEquals(429, resposta.getStatusCode().value());
		assertEquals(ResultadoEscrita.NAO_APLICADO, resposta.getBody().getResultado());
	}

	@Test
	void envioSemConfirmacaoViraIncertoComProdutoId() {
		ResponseEntity<ErroResponseDto> resposta = handler.tratarEscritaIncerta(
				new EscritaBlingIncertaException(6423817762L));

		ErroResponseDto corpo = resposta.getBody();
		assertEquals(503, resposta.getStatusCode().value());
		assertEquals("O Bling não confirmou o lançamento. Confira a quantidade antes de registrar de novo.",
				corpo.getMensagem());
		assertEquals(ResultadoEscrita.INCERTO, corpo.getResultado());
		assertEquals(6423817762L, corpo.getProdutoId());
	}

	@Test
	void falhaDeLeituraDoBlingNaoTrazResultado() {
		ResponseEntity<ErroResponseDto> resposta = handler.tratarBling(
				new BlingException(BlingException.Tipo.INDISPONIVEL, "Não foi possível falar com o Bling. Tente de novo."));

		ErroResponseDto corpo = resposta.getBody();
		assertEquals(503, resposta.getStatusCode().value());
		assertNull(corpo.getResultado());
		assertNull(corpo.getProdutoId());
	}

	@Test
	void semConfirmacaoNaLeituraVira503Generico() {
		ResponseEntity<ErroResponseDto> resposta = handler.tratarBling(
				new BlingException(BlingException.Tipo.SEM_CONFIRMACAO, "timeout"));

		assertEquals(503, resposta.getStatusCode().value());
		assertEquals("Não foi possível falar com o Bling. Tente de novo.", resposta.getBody().getMensagem());
	}

}
