package com.portalblox.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Registro das acoes que nao sao movimentacao de estoque: quem fez, o que foi
 * feito e sobre qual alvo (Apendice A.11 do PLANO-V1-BLING.md).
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

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(nullable = false, length = 40)
	private AcaoAuditoria acao;

	@Enumerated(EnumType.STRING)
	@JdbcTypeCode(SqlTypes.VARCHAR)
	@Column(name = "alvo_tipo", nullable = false, length = 30)
	private AlvoAuditoria alvoTipo;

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

	public Auditoria(Usuario autor, EventoAuditoria evento) {
		this.usuario = autor;
		this.acao = evento.acao();
		this.alvoTipo = evento.alvo().tipo();
		this.alvoId = evento.alvo().id();
		this.alvoDescricao = evento.alvo().descricao();
		this.detalhe = evento.detalhe();
	}

	@PrePersist
	public void aoCriar() {
		// Segundos, como na coluna DATETIME.
		this.criadoEm = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
	}

	public Integer getId() { return id; }

	public Usuario getUsuario() { return usuario; }

	public AcaoAuditoria getAcao() { return acao; }

	public AlvoAuditoria getAlvoTipo() { return alvoTipo; }

	public Long getAlvoId() { return alvoId; }

	public String getAlvoDescricao() { return alvoDescricao; }

	public String getDetalhe() { return detalhe; }

	public LocalDateTime getCriadoEm() { return criadoEm; }

}
