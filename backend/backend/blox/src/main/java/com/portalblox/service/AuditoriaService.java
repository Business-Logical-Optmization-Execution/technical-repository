package com.portalblox.service;

import com.portalblox.entity.Auditoria;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.Usuario;
import com.portalblox.repository.AuditoriaRepository;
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

	private EventoAuditoria comDetalheNoLimite(EventoAuditoria evento) {
		String detalhe = evento.detalhe();
		if (detalhe == null || detalhe.length() <= TAMANHO_MAXIMO_DETALHE) {
			return evento;
		}
		return new EventoAuditoria(evento.acao(), evento.alvo(), detalhe.substring(0, TAMANHO_MAXIMO_DETALHE));
	}

}
