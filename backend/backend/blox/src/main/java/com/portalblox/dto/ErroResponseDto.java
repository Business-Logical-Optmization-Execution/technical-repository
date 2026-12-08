package com.portalblox.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Corpo padronizado de erro da API: { status, mensagem, erros }. Nas escritas que
 * falam com o Bling, traz tambem { resultado } e, quando conhecido, { produtoId }.
 * Nunca expoe stack trace, SQL ou nomes internos de tabela/coluna.
 */
public class ErroResponseDto {

	private int status;

	private String mensagem;

	private List<ErroCampo> erros;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private ResultadoEscrita resultado;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private Long produtoId;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private String sku;

	public ErroResponseDto() {
	}

	public static ErroResponseDto de(HttpStatus status, String mensagem) {
		ErroResponseDto corpo = new ErroResponseDto();
		corpo.status = status.value();
		corpo.mensagem = mensagem;
		corpo.erros = List.of();
		return corpo;
	}

	public ErroResponseDto comErros(List<ErroCampo> erros) {
		ErroResponseDto copia = copia();
		copia.erros = erros == null ? List.of() : List.copyOf(erros);
		return copia;
	}

	public ErroResponseDto comResultado(ResultadoEscrita resultado) {
		ErroResponseDto copia = copia();
		copia.resultado = resultado;
		return copia;
	}

	public ErroResponseDto comProdutoId(Long produtoId) {
		ErroResponseDto copia = copia();
		copia.produtoId = produtoId;
		return copia;
	}

	public ErroResponseDto comSku(String sku) {
		ErroResponseDto copia = copia();
		copia.sku = sku;
		return copia;
	}

	private ErroResponseDto copia() {
		ErroResponseDto copia = new ErroResponseDto();
		copia.status = this.status;
		copia.mensagem = this.mensagem;
		copia.erros = this.erros;
		copia.resultado = this.resultado;
		copia.produtoId = this.produtoId;
		copia.sku = this.sku;
		return copia;
	}

	public int getStatus() { return status; }

	public void setStatus(int status) { this.status = status; }

	public String getMensagem() { return mensagem; }

	public void setMensagem(String mensagem) { this.mensagem = mensagem; }

	public List<ErroCampo> getErros() { return erros; }

	public void setErros(List<ErroCampo> erros) {
		this.erros = erros == null ? List.of() : erros;
	}

	public ResultadoEscrita getResultado() { return resultado; }

	public void setResultado(ResultadoEscrita resultado) { this.resultado = resultado; }

	public Long getProdutoId() { return produtoId; }

	public void setProdutoId(Long produtoId) { this.produtoId = produtoId; }

	public String getSku() { return sku; }

	public void setSku(String sku) { this.sku = sku; }

	public static class ErroCampo {

		private String campo;

		private String mensagem;

		public ErroCampo() {
		}

		public ErroCampo(String campo, String mensagem) {
			this.campo = campo;
			this.mensagem = mensagem;
		}

		public String getCampo() { return campo; }

		public void setCampo(String campo) { this.campo = campo; }

		public String getMensagem() { return mensagem; }

		public void setMensagem(String mensagem) { this.mensagem = mensagem; }

	}

}
