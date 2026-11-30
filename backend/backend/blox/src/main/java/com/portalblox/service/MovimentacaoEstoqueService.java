package com.portalblox.service;

import com.portalblox.entity.MotivoMovimentacao;
import com.portalblox.entity.MovimentacaoEstoque;
import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.DadosInvalidosException;
import com.portalblox.repository.MovimentacaoEstoqueRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class MovimentacaoEstoqueService {

	private final MovimentacaoEstoqueRepository movimentacaoRepository;

	public MovimentacaoEstoqueService(MovimentacaoEstoqueRepository movimentacaoRepository) {
		this.movimentacaoRepository = movimentacaoRepository;
	}

	/**
	 * Grava a movimentacao com a copia do produto (ID do Bling, SKU e nome) e o
	 * ID do lancamento no Bling, quando houver. Reutilizado pelo B5 (SALDO_INICIAL)
	 * e pelo B6.
	 */
	public MovimentacaoEstoque registrar(Long produtoId, String produtoSku, String produtoNome,
			Usuario usuario, TipoMovimentacao tipo,
			Integer quantidade, Integer variacao, Integer quantidadeAntes, Integer quantidadeDepois,
			MotivoMovimentacao motivo, String observacao, String documento,
			Long blingLancamentoId) {
		MovimentacaoEstoque movimentacao = new MovimentacaoEstoque(produtoId, produtoSku, produtoNome,
				usuario, tipo, quantidade, variacao, quantidadeAntes, quantidadeDepois,
				motivo, observacao, documento, blingLancamentoId);
		try {
			return movimentacaoRepository.saveAndFlush(movimentacao);
		} catch (DataIntegrityViolationException excecao) {
			throw new DadosInvalidosException("Violação de integridade dos dados.");
		}
	}

}
