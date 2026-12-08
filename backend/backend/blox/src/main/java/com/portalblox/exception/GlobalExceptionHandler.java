package com.portalblox.exception;

import com.portalblox.bling.BlingException;
import com.portalblox.dto.ErroResponseDto;
import com.portalblox.dto.ErroResponseDto.ErroCampo;
import com.portalblox.dto.ResultadoEscrita;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.databind.exc.MismatchedInputException;

/**
 * Tratamento global de erros: todas as respostas de falha usam o corpo
 * { status, mensagem, erros } e nunca expoem detalhes internos.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	private static final String MENSAGEM_VALIDACAO = "Confira os campos destacados.";
	private static final String MENSAGEM_INTERNA = "Erro interno inesperado. Tente novamente mais tarde.";
	private static final String MENSAGEM_INTEGRACAO = "A integração com o Bling não está configurada corretamente.";
	private static final String MENSAGEM_COTA = "O Bling atingiu o limite de requisições. Tente de novo em alguns segundos.";
	private static final String MENSAGEM_INDISPONIVEL = "Não foi possível falar com o Bling. Tente de novo.";
	private static final String MENSAGEM_INCERTA = "O Bling não confirmou o lançamento. Confira a quantidade antes de registrar de novo.";
	private static final String MENSAGEM_INCERTA_CADASTRO =
			"O Bling não confirmou o cadastro. Confira o código antes de cadastrar de novo.";

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErroResponseDto> tratarValidacaoDeCampos(MethodArgumentNotValidException excecao) {
		List<ErroCampo> erros = excecao.getBindingResult().getFieldErrors().stream()
				.map(erro -> new ErroCampo(erro.getField(), mensagemOuPadrao(erro.getDefaultMessage())))
				.toList();
		return resposta(camposInvalidos(erros));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ErroResponseDto> tratarCorpoIlegivel(HttpMessageNotReadableException excecao) {
		if (excecao.getMostSpecificCause() instanceof MismatchedInputException causa && !causa.getPath().isEmpty()) {
			String campo = causa.getPath().get(causa.getPath().size() - 1).getPropertyName();
			if (campo != null) {
				return resposta(camposInvalidos(List.of(new ErroCampo(campo, mensagemDeTipo(causa.getTargetType())))));
			}
		}
		return resposta(ErroResponseDto.de(HttpStatus.BAD_REQUEST, "Corpo da requisição inválido.")
				.comErros(List.of(new ErroCampo("corpo", "Envie um JSON válido com os campos e valores esperados."))));
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ErroResponseDto> tratarParametroInvalido(MethodArgumentTypeMismatchException excecao) {
		String campo = excecao.getName() == null ? "parametro" : excecao.getName();
		return resposta(ErroResponseDto.de(HttpStatus.BAD_REQUEST, "Parâmetro inválido.")
				.comErros(List.of(new ErroCampo(campo, "Informe um valor válido."))));
	}

	@ExceptionHandler(ValidacaoException.class)
	public ResponseEntity<ErroResponseDto> tratarValidacaoDeServico(ValidacaoException excecao) {
		return resposta(corpoDeValidacao(excecao));
	}

	@ExceptionHandler(DataIntegrityViolationException.class)
	public ResponseEntity<ErroResponseDto> tratarIntegridade(DataIntegrityViolationException excecao) {
		if (DetectorChaveDuplicada.ehChaveDuplicada(excecao)) {
			return resposta(ErroResponseDto.de(HttpStatus.CONFLICT, "Já existe um registro com este valor."));
		}
		return resposta(ErroResponseDto.de(HttpStatus.BAD_REQUEST, "Violação de integridade dos dados."));
	}

	@ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
	public ResponseEntity<ErroResponseDto> tratarRotaInexistente(Exception excecao) {
		return resposta(ErroResponseDto.de(HttpStatus.NOT_FOUND, "Rota não encontrada."));
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErroResponseDto> tratarMetodoNaoSuportado(HttpRequestMethodNotSupportedException excecao) {
		return resposta(ErroResponseDto.de(HttpStatus.METHOD_NOT_ALLOWED, "Método HTTP não suportado para esta rota."));
	}

	/** Falha do Bling numa leitura: sem resultado, porque nada foi escrito. */
	@ExceptionHandler(BlingException.class)
	public ResponseEntity<ErroResponseDto> tratarBling(BlingException excecao) {
		return resposta(corpoDeBling(excecao));
	}

	/** Recusa de uma escrita antes de qualquer efeito: o status e a mensagem vem da causa. */
	@ExceptionHandler(EscritaNaoAplicadaException.class)
	public ResponseEntity<ErroResponseDto> tratarEscritaNaoAplicada(EscritaNaoAplicadaException excecao) {
		return resposta(corpoDe(excecao.getCausa()).comResultado(ResultadoEscrita.NAO_APLICADO));
	}

	/** Pedido enviado ao Bling sem confirmacao: o usuario precisa conferir antes de repetir. */
	@ExceptionHandler(EscritaBlingIncertaException.class)
	public ResponseEntity<ErroResponseDto> tratarEscritaIncerta(EscritaBlingIncertaException excecao) {
		return resposta(ErroResponseDto.de(HttpStatus.SERVICE_UNAVAILABLE, MENSAGEM_INCERTA)
				.comResultado(ResultadoEscrita.INCERTO)
				.comProdutoId(excecao.getProdutoId()));
	}

	/** Cadastro enviado sem confirmacao: o identificador conhecido e o SKU (A.1). */
	@ExceptionHandler(EscritaBlingIncertaComSkuException.class)
	public ResponseEntity<ErroResponseDto> tratarEscritaIncertaComSku(EscritaBlingIncertaComSkuException excecao) {
		return resposta(ErroResponseDto.de(HttpStatus.SERVICE_UNAVAILABLE, MENSAGEM_INCERTA_CADASTRO)
				.comResultado(ResultadoEscrita.INCERTO)
				.comSku(excecao.getSku()));
	}

	@ExceptionHandler(RuntimeException.class)
	public ResponseEntity<ErroResponseDto> tratarRuntimeException(RuntimeException excecao) {
		if (excecao.getClass().isAnnotationPresent(ResponseStatus.class)) {
			return resposta(corpoDeStatusDaExcecao(excecao));
		}
		log.error("Erro não tratado na API", excecao);
		return resposta(corpoDeErroInterno());
	}

	private ErroResponseDto corpoDe(RuntimeException causa) {
		return switch (causa) {
			case BlingException excecao -> corpoDeBling(excecao);
			case ValidacaoException excecao -> corpoDeValidacao(excecao);
			default -> corpoDeStatusDaExcecao(causa);
		};
	}

	private ErroResponseDto corpoDeBling(BlingException excecao) {
		return switch (excecao.getTipo()) {
			case VALIDACAO -> ErroResponseDto.de(HttpStatus.BAD_REQUEST, MENSAGEM_VALIDACAO)
					.comErros(camposDoBling(excecao));
			case AUTENTICACAO, ERRO -> ErroResponseDto.de(HttpStatus.BAD_GATEWAY, MENSAGEM_INTEGRACAO);
			case NAO_ENCONTRADO -> ErroResponseDto.de(HttpStatus.NOT_FOUND, mensagemOuPadrao(excecao.getMessage()));
			case COTA -> ErroResponseDto.de(HttpStatus.TOO_MANY_REQUESTS, MENSAGEM_COTA);
			case INDISPONIVEL, SEM_CONFIRMACAO -> ErroResponseDto.de(HttpStatus.SERVICE_UNAVAILABLE, MENSAGEM_INDISPONIVEL);
		};
	}

	private List<ErroCampo> camposDoBling(BlingException excecao) {
		return excecao.getCampos().stream()
				.map(campo -> new ErroCampo(campo.campo(), campo.mensagem()))
				.toList();
	}

	private ErroResponseDto corpoDeValidacao(ValidacaoException excecao) {
		List<ErroCampo> erros = excecao.getErros().entrySet().stream()
				.map(erro -> new ErroCampo(erro.getKey(), erro.getValue()))
				.toList();
		return ErroResponseDto.de(HttpStatus.BAD_REQUEST, mensagemOuPadrao(excecao.getMessage())).comErros(erros);
	}

	private ErroResponseDto corpoDeStatusDaExcecao(RuntimeException excecao) {
		ResponseStatus anotacao = excecao.getClass().getAnnotation(ResponseStatus.class);
		if (anotacao == null) {
			return corpoDeErroInterno();
		}
		return ErroResponseDto.de(anotacao.code(), mensagemOuPadrao(excecao.getMessage()));
	}

	private ErroResponseDto corpoDeErroInterno() {
		return ErroResponseDto.de(HttpStatus.INTERNAL_SERVER_ERROR, MENSAGEM_INTERNA);
	}

	private ErroResponseDto camposInvalidos(List<ErroCampo> erros) {
		return ErroResponseDto.de(HttpStatus.BAD_REQUEST, MENSAGEM_VALIDACAO).comErros(erros);
	}

	private ResponseEntity<ErroResponseDto> resposta(ErroResponseDto corpo) {
		return ResponseEntity.status(corpo.getStatus()).body(corpo);
	}

	private String mensagemDeTipo(Class<?> tipo) {
		boolean inteiro = tipo == Integer.class || tipo == int.class || tipo == Long.class || tipo == long.class;
		return inteiro ? "Use um número inteiro." : "Informe um valor válido.";
	}

	private String mensagemOuPadrao(String mensagem) {
		return mensagem == null || mensagem.isBlank() ? "Não foi possível processar a solicitação." : mensagem;
	}

}
