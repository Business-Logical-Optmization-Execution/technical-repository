package com.portalblox.bling;

import com.portalblox.exception.DepositoPadraoNaoConfiguradoException;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Descobre o depósito padrão no Bling e o mantém em memória. O valor só é
 * trocado depois de uma consulta bem-sucedida; falhas de comunicação não são
 * mascaradas pelo valor guardado.
 */
@Service
public class DepositoService {

	private final BlingClient blingClient;

	private volatile BlingDeposito depositoPadrao;

	public DepositoService(BlingClient blingClient) {
		this.blingClient = blingClient;
	}

	/** Usa o valor em memória; consulta o Bling apenas na primeira chamada. */
	public synchronized BlingDeposito depositoPadrao() {
		if (depositoPadrao == null) {
			return atualizarDepositoPadrao();
		}
		return depositoPadrao;
	}

	/** Consulta o Bling sempre e só atualiza o valor guardado em caso de sucesso. */
	public synchronized BlingDeposito atualizarDepositoPadrao() {
		BlingDeposito padrao = buscarDepositoPadrao();
		depositoPadrao = padrao;
		return padrao;
	}

	private BlingDeposito buscarDepositoPadrao() {
		List<BlingDeposito> depositos = blingClient.listarDepositos(1);
		return depositos.stream()
				.filter(deposito -> Boolean.TRUE.equals(deposito.padrao()))
				.findFirst()
				.orElseThrow(DepositoPadraoNaoConfiguradoException::new);
	}

}
