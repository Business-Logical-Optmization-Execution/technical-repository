package com.portalblox.repository;

import com.portalblox.entity.AvisoFalta;
import com.portalblox.entity.StatusAviso;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface AvisoFaltaRepository extends JpaRepository<AvisoFalta, Integer> {

	Optional<AvisoFalta> findByProdutoIdAndStatus(Long produtoId, StatusAviso status);

	/**
	 * Soma 1 ao aviso ABERTO do produto em um unico UPDATE: o proprio banco incrementa, entao duas somas
	 * simultaneas nao perdem contagem. Devolve 0 quando o produto nao tem aviso aberto.
	 * clearAutomatically: a releitura seguinte traz a contagem do banco, nao a do contexto.
	 */
	@Modifying(clearAutomatically = true)
	@Transactional
	@Query("""
			update AvisoFalta a set a.quantidadeAvisos = a.quantidadeAvisos + 1
			where a.produtoId = :produtoId and a.status = com.portalblox.entity.StatusAviso.ABERTO
			""")
	int somarAoAberto(Long produtoId);

	@EntityGraph(attributePaths = {"usuario"})
	@Query("""
			select a from AvisoFalta a
			where (:status is null or a.status = :status)
			order by a.criadoEm desc, a.id desc
			""")
	List<AvisoFalta> buscarPorStatus(StatusAviso status);

}
