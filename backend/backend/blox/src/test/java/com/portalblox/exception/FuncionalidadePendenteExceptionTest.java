package com.portalblox.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portalblox.dto.ErroResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class FuncionalidadePendenteExceptionTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	@Test
	void respondeNotImplementedComAMensagemDoExercicio() {
		ResponseEntity<ErroResponseDto> resposta =
				handler.tratarRuntimeException(new FuncionalidadePendenteException("B4"));

		assertEquals(HttpStatus.NOT_IMPLEMENTED, resposta.getStatusCode());
		assertEquals(501, resposta.getBody().getStatus());
		assertEquals("Disponível após o exercício B4.", resposta.getBody().getMensagem());
		assertTrue(resposta.getBody().getErros().isEmpty());
	}

	@Test
	void outraRuntimeExceptionSemAnotacaoContinuaSendo500() {
		ResponseEntity<ErroResponseDto> resposta =
				handler.tratarRuntimeException(new IllegalStateException("falha"));

		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, resposta.getStatusCode());
	}

}
