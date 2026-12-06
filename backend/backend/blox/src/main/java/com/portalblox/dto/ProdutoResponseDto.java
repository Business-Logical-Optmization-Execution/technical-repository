
package com.portalblox.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(name = "Produto", description = "Produto do catálogo do Bling (A.4)")
public class ProdutoResponseDto {

	private Long id;
	private String sku;
	private String nome;
	private BigDecimal preco;
	private String descricao;
	private String marca;
	private String unidade;
	private String fotoUrl;
	private String localizacao;
	private Integer estoqueMinimo;
	private Integer estoqueMinimoEfetivo;
	private Integer quantidade;
	private Boolean ativo;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private AvisoResponseDto aviso;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getSku() {
		return sku;
	}

	public void setSku(String sku) {
		this.sku = sku;
	}

	public String getNome() {
		return nome;
	}

	public void setNome(String nome) {
		this.nome = nome;
	}

	public BigDecimal getPreco() {
		return preco;
	}

	public void setPreco(BigDecimal preco) {
		this.preco = preco;
	}

	public String getDescricao() {
		return descricao;
	}

	public void setDescricao(String descricao) {
		this.descricao = descricao;
	}

	public String getMarca() {
		return marca;
	}

	public void setMarca(String marca) {
		this.marca = marca;
	}

	public String getUnidade() {
		return unidade;
	}

	public void setUnidade(String unidade) {
		this.unidade = unidade;
	}

	public String getFotoUrl() {
		return fotoUrl;
	}

	public void setFotoUrl(String fotoUrl) {
		this.fotoUrl = fotoUrl;
	}

	public String getLocalizacao() {
		return localizacao;
	}

	public void setLocalizacao(String localizacao) {
		this.localizacao = localizacao;
	}

	public Integer getEstoqueMinimo() {
		return estoqueMinimo;
	}

	public void setEstoqueMinimo(Integer estoqueMinimo) {
		this.estoqueMinimo = estoqueMinimo;
	}

	public Integer getEstoqueMinimoEfetivo() {
		return estoqueMinimoEfetivo;
	}

	public void setEstoqueMinimoEfetivo(Integer estoqueMinimoEfetivo) {
		this.estoqueMinimoEfetivo = estoqueMinimoEfetivo;
	}

	public Integer getQuantidade() {
		return quantidade;
	}

	public void setQuantidade(Integer quantidade) {
		this.quantidade = quantidade;
	}

	public Boolean getAtivo() {
		return ativo;
	}

	public void setAtivo(Boolean ativo) {
		this.ativo = ativo;
	}

	public AvisoResponseDto getAviso() {
		return aviso;
	}

	public void setAviso(AvisoResponseDto aviso) {
		this.aviso = aviso;
	}

	@Schema(name = "AvisoEscrita", description = "Aviso de escrita confirmada com passo local incompleto (A.1)")
	public static class AvisoResponseDto {

		private ResultadoEscrita resultado;
		private String mensagem;

		public AvisoResponseDto() {
		}

		public AvisoResponseDto(ResultadoEscrita resultado, String mensagem) {
			this.resultado = resultado;
			this.mensagem = mensagem;
		}

		public ResultadoEscrita getResultado() { return resultado; }

		public void setResultado(ResultadoEscrita resultado) { this.resultado = resultado; }

		public String getMensagem() { return mensagem; }

		public void setMensagem(String mensagem) { this.mensagem = mensagem; }

	}
}
