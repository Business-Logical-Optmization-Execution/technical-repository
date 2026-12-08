package com.portalblox.service;

import com.portalblox.entity.DadosMovimentacao;
import com.portalblox.entity.MovimentacaoEstoque;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.SaldoCalculado;
import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.exception.DadosInvalidosException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.repository.MovimentacaoEstoqueRepository;
import com.portalblox.service.movimentacao.SaldoInicial;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class MovimentacaoEstoqueService {

	private static final String OBSERVACAO_SALDO_INICIAL = "Saldo inicial no cadastro do produto.";

	private final MovimentacaoEstoqueRepository movimentacaoRepository;

	public MovimentacaoEstoqueService(MovimentacaoEstoqueRepository movimentacaoRepository) {
		this.movimentacaoRepository = movimentacaoRepository;
	}

	/**
	 * Grava a movimentacao com a copia do produto (ID do Bling, SKU e nome) e o
	 * ID do lancamento no Bling, quando houver. Usado pelo B6 e pelo B5.
	 */
	public MovimentacaoEstoque registrar(DadosMovimentacao dados) {
		MovimentacaoEstoque movimentacao = new MovimentacaoEstoque(dados);
		try {
			return movimentacaoRepository.saveAndFlush(movimentacao);
		} catch (DataIntegrityViolationException excecao) {
			throw new DadosInvalidosException("Violação de integridade dos dados.");
		}
	}

	/**
	 * Registra o SALDO_INICIAL de um produto recem-cadastrado, depois de o Bling
	 * confirmar o balanco. A quantidade inicial precisa ser maior que zero.
	 */
	public MovimentacaoEstoque registrarSaldoInicial(SaldoInicial saldo) {
		exigirQuantidadeInicial(saldo.quantidade());
		return registrar(dadosSaldoInicial(saldo));
	}

	private void exigirQuantidadeInicial(Integer quantidade) {
		if (quantidade != null && quantidade > 0) {
			return;
		}
		throw new ValidacaoException("quantidade", "Informe uma quantidade inicial maior que zero.");
	}

	private DadosMovimentacao dadosSaldoInicial(SaldoInicial saldo) {
		return new DadosMovimentacao(
				saldo.produto(),
				saldo.usuario(),
				TipoMovimentacao.SALDO_INICIAL,
				saldo.quantidade(),
				new SaldoCalculado(0, saldo.quantidade()),
				null,
				OBSERVACAO_SALDO_INICIAL,
				null,
				saldo.blingLancamentoId());
	}

}
