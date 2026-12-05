package com.portalblox.repository;

import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.Auditoria;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Integer> {

	@EntityGraph(attributePaths = {"usuario"})
	@Query("""
			select a from Auditoria a
			where (:usuarioId is null or a.usuario.id = :usuarioId)
			  and (:acao is null or a.acao = :acao)
			  and (:de is null or a.criadoEm >= :de)
			  and (:ateExclusivo is null or a.criadoEm < :ateExclusivo)
			order by a.criadoEm desc, a.id desc
			""")
	List<Auditoria> buscarComFiltros(
			Integer usuarioId,
			AcaoAuditoria acao,
			LocalDateTime de,
			LocalDateTime ateExclusivo,
			Pageable pageable);

}
