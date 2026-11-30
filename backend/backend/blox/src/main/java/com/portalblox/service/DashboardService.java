package com.portalblox.service;

import com.portalblox.exception.FuncionalidadePendenteException;
import com.portalblox.repository.MovimentacaoEstoqueRepository;
import com.portalblox.repository.MovimentacaoEstoqueRepository.VariacaoNoTempo;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

	private static final int DIAS_DA_SERIE = 7;
	private static final int LIMITE_MAIS_MOVIMENTADOS = 5;

	private final MovimentacaoEstoqueRepository movimentacaoRepository;

	public DashboardService(MovimentacaoEstoqueRepository movimentacaoRepository) {
		this.movimentacaoRepository = movimentacaoRepository;
	}

	public DashboardResumo obterResumo() {
		// Refeito em B7: os numeros do catalogo (ativos, baixo estoque, zerados e
		// negativos) passam a vir do Bling. Os helpers abaixo, que leem o historico
		// local, continuam prontos para o B7 reaproveitar.
		throw new FuncionalidadePendenteException("B7");
	}

	private List<DashboardResumo.EntradasSaidasDia> montarSerie(LocalDate hoje) {
		LocalDate primeiroDia = hoje.minusDays(DIAS_DA_SERIE - 1L);
		Map<LocalDate, Long> entradas = new HashMap<>();
		Map<LocalDate, Long> saidas = new HashMap<>();
		List<VariacaoNoTempo> variacoes = movimentacaoRepository.buscarVariacoesNoPeriodo(
				primeiroDia.atStartOfDay(), hoje.plusDays(1).atStartOfDay());
		for (VariacaoNoTempo item : variacoes) {
			LocalDate dia = item.getCriadoEm().toLocalDate();
			int variacao = item.getVariacao();
			if (variacao > 0) {
				entradas.merge(dia, (long) variacao, Long::sum);
			} else if (variacao < 0) {
				saidas.merge(dia, (long) -variacao, Long::sum);
			}
		}

		List<DashboardResumo.EntradasSaidasDia> serie = new ArrayList<>();
		for (LocalDate dia = primeiroDia; !dia.isAfter(hoje); dia = dia.plusDays(1)) {
			serie.add(new DashboardResumo.EntradasSaidasDia(dia,
					entradas.getOrDefault(dia, 0L), saidas.getOrDefault(dia, 0L)));
		}
		return serie;
	}

	private List<DashboardResumo.ProdutoMovimentado> buscarMaisMovimentados() {
		return movimentacaoRepository.buscarMaisMovimentados(PageRequest.of(0, LIMITE_MAIS_MOVIMENTADOS)).stream()
				.map(item -> new DashboardResumo.ProdutoMovimentado(
						item.getId(), item.getSku(), item.getNome(), item.getTotal()))
				.toList();
	}

}
