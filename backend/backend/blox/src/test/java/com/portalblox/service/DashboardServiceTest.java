package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import com.portalblox.repository.MovimentacaoEstoqueRepository;
import com.portalblox.repository.MovimentacaoEstoqueRepository.TotalPorProduto;
import com.portalblox.repository.MovimentacaoEstoqueRepository.VariacaoNoTempo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

	@Mock
	private MovimentacaoEstoqueRepository movimentacaoRepository;

	@Mock
	private AnaliseEstoqueService analiseEstoqueService;

	@InjectMocks
	private DashboardService dashboardService;

	@Test
	void usaAClassificacaoNosQuatroPrimeirosNumerosEMantemOHistorico() {
		LocalDate hoje = LocalDate.now();
		given(analiseEstoqueService.contar())
				.willReturn(new AnaliseEstoqueService.ContagemEstoque(9, 5, 2, 1));
		given(movimentacaoRepository.contarNoPeriodo(any(), any())).willReturn(3L);
		given(movimentacaoRepository.buscarVariacoesNoPeriodo(any(), any())).willReturn(List.of(
				variacao(hoje.atTime(10, 0), 5),
				variacao(hoje.atTime(11, 0), -2)));
		given(movimentacaoRepository.buscarMaisMovimentados(any())).willReturn(List.of(
				total(6423817762L, "000402", "Nível de Alumínio 60 cm", 5L)));

		DashboardResumo resumo = dashboardService.obterResumo();

		assertEquals(9, resumo.getTotalProdutosAtivos());
		assertEquals(5, resumo.getProdutosBaixoEstoque());
		assertEquals(2, resumo.getProdutosZerados());
		assertEquals(1, resumo.getProdutosNegativos());
		assertEquals(3, resumo.getMovimentacoesHoje());

		assertEquals(7, resumo.getEntradasSaidas7Dias().size());
		DashboardResumo.EntradasSaidasDia ultimo = resumo.getEntradasSaidas7Dias().get(6);
		assertEquals(hoje, ultimo.getData());
		assertEquals(5, ultimo.getEntradas());
		assertEquals(2, ultimo.getSaidas());

		assertEquals(1, resumo.getMaisMovimentados().size());
		assertEquals("000402", resumo.getMaisMovimentados().get(0).getSku());
		assertEquals(5, resumo.getMaisMovimentados().get(0).getTotalMovimentado());
	}

	@Test
	void semHistoricoDevolveSerieDeSeteDiasZerada() {
		given(analiseEstoqueService.contar())
				.willReturn(new AnaliseEstoqueService.ContagemEstoque(0, 0, 0, 0));
		given(movimentacaoRepository.contarNoPeriodo(any(), any())).willReturn(0L);
		given(movimentacaoRepository.buscarVariacoesNoPeriodo(any(), any())).willReturn(List.of());
		given(movimentacaoRepository.buscarMaisMovimentados(any())).willReturn(List.of());

		DashboardResumo resumo = dashboardService.obterResumo();

		assertEquals(7, resumo.getEntradasSaidas7Dias().size());
		assertTrue(resumo.getEntradasSaidas7Dias().stream()
				.allMatch(dia -> dia.getEntradas() == 0 && dia.getSaidas() == 0));
		assertTrue(resumo.getMaisMovimentados().isEmpty());
	}

	private VariacaoNoTempo variacao(LocalDateTime criadoEm, int variacao) {
		return new VariacaoNoTempo() {

			@Override
			public LocalDateTime getCriadoEm() {
				return criadoEm;
			}

			@Override
			public Integer getVariacao() {
				return variacao;
			}

		};
	}

	private TotalPorProduto total(Long id, String sku, String nome, Long total) {
		return new TotalPorProduto() {

			@Override
			public Long getId() {
				return id;
			}

			@Override
			public String getSku() {
				return sku;
			}

			@Override
			public String getNome() {
				return nome;
			}

			@Override
			public Long getTotal() {
				return total;
			}

		};
	}

}
