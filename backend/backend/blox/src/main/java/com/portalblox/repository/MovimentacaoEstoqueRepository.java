package com.portalblox.repository;

import com.portalblox.entity.MovimentacaoEstoque;
import com.portalblox.entity.TipoMovimentacao;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MovimentacaoEstoqueRepository extends JpaRepository<MovimentacaoEstoque, Integer> {

	@EntityGraph(attributePaths = {"usuario"})
	@Query("""
			select m from MovimentacaoEstoque m
			where (:produtoId is null or m.produtoId = :produtoId)
			  and (:usuarioId is null or m.usuario.id = :usuarioId)
			  and (:tipo is null or m.tipo = :tipo)
			  and (:de is null or m.criadoEm >= :de)
			  and (:ateExclusivo is null or m.criadoEm < :ateExclusivo)
			order by m.criadoEm desc, m.id desc
			""")
	List<MovimentacaoEstoque> buscarComFiltros(
			Long produtoId,
			Integer usuarioId,
			TipoMovimentacao tipo,
			LocalDateTime de,
			LocalDateTime ateExclusivo,
			Pageable pageable);

	@Query("select count(m) from MovimentacaoEstoque m where m.criadoEm >= :inicio and m.criadoEm < :fimExclusivo")
	long contarNoPeriodo(LocalDateTime inicio, LocalDateTime fimExclusivo);

	@Query("""
			select m.criadoEm as criadoEm, m.variacao as variacao
			from MovimentacaoEstoque m
			where m.criadoEm >= :inicio and m.criadoEm < :fimExclusivo
			""")
	List<VariacaoNoTempo> buscarVariacoesNoPeriodo(LocalDateTime inicio, LocalDateTime fimExclusivo);

	// Agrupa so pelo ID do Bling: SKU e nome sao copias do momento de cada
	// operacao e podem divergir se o produto foi renomeado. O max() escolhe um
	// valor por produto e e valido com ONLY_FULL_GROUP_BY.
	@Query("""
			select m.produtoId as id, max(m.produtoSku) as sku, max(m.produtoNome) as nome,
			       sum(abs(m.variacao)) as total
			from MovimentacaoEstoque m
			group by m.produtoId
			order by total desc, m.produtoId
			""")
	List<TotalPorProduto> buscarMaisMovimentados(Pageable pageable);

	// Mesmo agrupamento por ID do Bling; ordenado pelo nome para a lista de produtos movimentados.
	@Query("""
			select m.produtoId as id, max(m.produtoSku) as sku, max(m.produtoNome) as nome
			from MovimentacaoEstoque m
			group by m.produtoId
			order by max(m.produtoNome), m.produtoId
			""")
	List<ProdutoMovimentado> buscarProdutosMovimentados();

	interface VariacaoNoTempo {

		LocalDateTime getCriadoEm();

		Integer getVariacao();

	}

	interface ProdutoMovimentado {

		Long getId();

		String getSku();

		String getNome();

	}

	interface TotalPorProduto {

		Long getId();

		String getSku();

		String getNome();

		Long getTotal();

	}

}
