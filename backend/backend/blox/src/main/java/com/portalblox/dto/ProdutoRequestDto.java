package com.portalblox.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

@Schema(name = "ProdutoRequest", description = "Dados do novo produto (A.4)")
public class ProdutoRequestDto {

	@Schema(example = "000403")
	@NotBlank
	@Size(max = 60)
	private String sku;

	@Schema(example = "Trena 3 m")
	@NotBlank
	@Size(max = 120)
	private String nome;

	@Schema(example = "24.9")
	@DecimalMin("0.000")
	@Digits(integer = 12, fraction = 2)
	private BigDecimal preco;

	@Schema(example = "Trena com trava")
	@Size(max = 500)
	private String descricao;

	@Schema(example = "Ferragens Óttimos")
	@Size(max = 120)
	private String marca;

	@Schema(example = "UN")
	@Size(max = 10)
	private String unidade;

	@Schema(example = "D3")
	@Size(max = 120)
	private String localizacao;

	@Schema(example = "2")
	@PositiveOrZero(message = "O estoque mínimo deve ser igual ou maior que zero.")
	private Integer estoqueMinimo;

	@Schema(example = "https://exemplo.local/imagens/trena.jpg")
	@Size(max = 500, message = "A foto deve ter no máximo 500 caracteres.")
	private String fotoUrl;

	@Schema(example = "4")
	@PositiveOrZero(message = "A quantidade inicial deve ser igual ou maior que zero.")
	private Integer quantidadeInicial;

	public String getSku() { return sku; }

	public void setSku(String sku) { this.sku = sku; }

	public String getNome() { return nome; }

	public void setNome(String nome) { this.nome = nome; }

	public BigDecimal getPreco() { return preco; }

	public void setPreco(BigDecimal preco) { this.preco = preco; }

	public String getDescricao() { return descricao; }

	public void setDescricao(String descricao) { this.descricao = descricao; }

	public String getMarca() { return marca; }

	public void setMarca(String marca) { this.marca = marca; }

	public String getUnidade() { return unidade; }

	public void setUnidade(String unidade) { this.unidade = unidade; }

	public String getLocalizacao() { return localizacao; }

	public void setLocalizacao(String localizacao) { this.localizacao = localizacao; }

	public Integer getEstoqueMinimo() { return estoqueMinimo; }

	public void setEstoqueMinimo(Integer estoqueMinimo) { this.estoqueMinimo = estoqueMinimo; }

	public String getFotoUrl() { return fotoUrl; }

	public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }

	public Integer getQuantidadeInicial() { return quantidadeInicial == null ? 0 : quantidadeInicial; }

	public void setQuantidadeInicial(Integer quantidadeInicial) { this.quantidadeInicial = quantidadeInicial; }

}
