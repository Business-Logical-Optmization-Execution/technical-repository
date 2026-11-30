package com.portalblox.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Registro das acoes que nao sao movimentacao de estoque: quem fez, o que foi
 * feito e sobre qual alvo. `acao` e `alvoTipo` ficam como texto; os valores
 * (Apendice A.11 do PLANO-V1-BLING.md) viram enums no B9.
 */
@Entity
@Table(name = "auditoria")
public class Auditoria {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(optional = false, fetch = FetchType.LAZY)
	@JoinColumn(name = "usuario_id", nullable = false)
	private Usuario usuario;

	@Column(nullable = false, length = 40)
	private String acao;

	@Column(name = "alvo_tipo", nullable = false, length = 30)
	private String alvoTipo;

	// ID do alvo; para produto e o ID do Bling (BIGINT).
	@Column(name = "alvo_id")
	private Long alvoId;

	@Column(name = "alvo_descricao", length = 255)
	private String alvoDescricao;

	@Column(length = 500)
	private String detalhe;

	@Column(name = "criado_em", nullable = false)
	private LocalDateTime criadoEm;

	protected Auditoria() {
	}

	public Auditoria(Usuario usuario, String acao, String alvoTipo, Long alvoId,
			String alvoDescricao, String detalhe) {
		this.usuario = usuario;
		this.acao = acao;
		this.alvoTipo = alvoTipo;
		this.alvoId = alvoId;
		this.alvoDescricao = alvoDescricao;
		this.detalhe = detalhe;
	}

	@PrePersist
	public void aoCriar() {
		// Segundos, como na coluna DATETIME.
		this.criadoEm = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
	}

	public Integer getId() { return id; }

	public Usuario getUsuario() { return usuario; }

	public String getAcao() { return acao; }

	public String getAlvoTipo() { return alvoTipo; }

	public Long getAlvoId() { return alvoId; }

	public String getAlvoDescricao() { return alvoDescricao; }

	public String getDetalhe() { return detalhe; }

	public LocalDateTime getCriadoEm() { return criadoEm; }

}
