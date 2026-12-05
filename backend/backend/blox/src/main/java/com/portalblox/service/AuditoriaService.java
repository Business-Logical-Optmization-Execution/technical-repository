package com.portalblox.service;

import com.portalblox.dto.AuditoriaFiltro;
import com.portalblox.entity.Auditoria;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.Usuario;
import com.portalblox.repository.AuditoriaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

/**
 * Ponto unico de registro da auditoria. Quem chama registra depois que a acao deu certo,
 * de preferencia na mesma transacao da escrita.
 */
@Service
public class AuditoriaService {

	// Tamanho da coluna `detalhe`.
	private static final int TAMANHO_MAXIMO_DETALHE = 500;

	private final AuditoriaRepository auditoriaRepository;

	public AuditoriaService(AuditoriaRepository auditoriaRepository) {
		this.auditoriaRepository = auditoriaRepository;
	}

	public void registrar(Usuario autor, EventoAuditoria evento) {
		auditoriaRepository.save(new Auditoria(autor, comDetalheNoLimite(evento)));
	}

	/** Do mais recente para o mais antigo. */
	public List<Auditoria> listar(AuditoriaFiltro filtro) {
		return auditoriaRepository.buscarComFiltros(filtro.usuarioId(), filtro.acao(),
				inicioDoDia(filtro.de()), fimExclusivo(filtro.ate()), PageRequest.of(0, filtro.limite()));
	}

	/** De e Ate sao inclusivos: o fim vira o inicio do dia seguinte, exclusivo. */
	private LocalDateTime inicioDoDia(LocalDate dia) {
		return dia == null ? null : dia.atStartOfDay();
	}

	private LocalDateTime fimExclusivo(LocalDate dia) {
		return dia == null ? null : dia.plusDays(1).atStartOfDay();
	}

	private EventoAuditoria comDetalheNoLimite(EventoAuditoria evento) {
		String detalhe = evento.detalhe();
		if (detalhe == null || detalhe.length() <= TAMANHO_MAXIMO_DETALHE) {
			return evento;
		}
		return new EventoAuditoria(evento.acao(), evento.alvo(), detalhe.substring(0, TAMANHO_MAXIMO_DETALHE));
	}

}
