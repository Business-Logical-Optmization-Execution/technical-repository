package com.portalblox.service;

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

	private final AnaliseEstoqueService analiseEstoqueService;

	public DashboardService(MovimentacaoEstoqueRepository movimentacaoRepository,
			AnaliseEstoqueService analiseEstoqueService) {
		this.movimentacaoRepository = movimentacaoRepository;
		this.analiseEstoqueService = analiseEstoqueService;
	}

	public DashboardResumo obterResumo() {
		AnaliseEstoqueService.ContagemEstoque contagem = analiseEstoqueService.contar();
		LocalDate hoje = LocalDate.now();
		long movimentacoesHoje = movimentacaoRepository.contarNoPeriodo(
				hoje.atStartOfDay(), hoje.plusDays(1).atStartOfDay());
		return new DashboardResumo(contagem.total(), contagem.baixos(), contagem.zerados(),
				contagem.negativos(), movimentacoesHoje, montarSerie(hoje),
				buscarMaisMovimentados());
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
