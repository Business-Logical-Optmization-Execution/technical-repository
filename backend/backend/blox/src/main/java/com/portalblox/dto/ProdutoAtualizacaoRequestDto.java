package com.portalblox.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * Corpo do PATCH de produto (A.4). Qualquer subconjunto de campos pode ser
 * enviado; os setters registram o que veio no corpo para que o service envie
 * ao Bling somente os campos recebidos. Isso tambem distingue {@code null}
 * explicito de campo ausente no estoque minimo.
 */
@Schema(name = "ProdutoAtualizacaoRequest",
		description = "Campos cadastrais a alterar; envie apenas o que mudou")
public class ProdutoAtualizacaoRequestDto {

	@Schema(example = "000403")
	@Size(max = 60)
	private String sku;

	@Schema(example = "Trena 3 m")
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

	@Schema(example = "6", description = "Nulo volta ao estoque mínimo global")
	@PositiveOrZero(message = "O estoque mínimo deve ser igual ou maior que zero.")
	private Integer estoqueMinimo;

	@Schema(example = "https://exemplo.local/imagens/trena.jpg")
	@Size(max = 500, message = "A foto deve ter no máximo 500 caracteres.")
	private String fotoUrl;

	private final Set<String> camposRecebidos = new HashSet<>();

	public boolean informou(String campo) {
		return camposRecebidos.contains(campo);
	}

	public String getSku() { return sku; }

	public void setSku(String sku) {
		this.sku = sku;
		camposRecebidos.add("sku");
	}

	public String getNome() { return nome; }

	public void setNome(String nome) {
		this.nome = nome;
		camposRecebidos.add("nome");
	}

	public BigDecimal getPreco() { return preco; }

	public void setPreco(BigDecimal preco) {
		this.preco = preco;
		camposRecebidos.add("preco");
	}

	public String getDescricao() { return descricao; }

	public void setDescricao(String descricao) {
		this.descricao = descricao;
		camposRecebidos.add("descricao");
	}

	public String getMarca() { return marca; }

	public void setMarca(String marca) {
		this.marca = marca;
		camposRecebidos.add("marca");
	}

	public String getUnidade() { return unidade; }

	public void setUnidade(String unidade) {
		this.unidade = unidade;
		camposRecebidos.add("unidade");
	}

	public String getLocalizacao() { return localizacao; }

	public void setLocalizacao(String localizacao) {
		this.localizacao = localizacao;
		camposRecebidos.add("localizacao");
	}

	public Integer getEstoqueMinimo() { return estoqueMinimo; }

	public void setEstoqueMinimo(Integer estoqueMinimo) {
		this.estoqueMinimo = estoqueMinimo;
		camposRecebidos.add("estoqueMinimo");
	}

	public String getFotoUrl() { return fotoUrl; }

	public void setFotoUrl(String fotoUrl) {
		this.fotoUrl = fotoUrl;
		camposRecebidos.add("fotoUrl");
	}

}
