package com.portalblox.service.movimentacao;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Serializa as movimentacoes de um mesmo produto em um mesmo deposito nesta instancia (D8).
 * Chaves diferentes nao se bloqueiam. Nao ha transacao envolvendo a operacao.
 */
@Component
public class TravaMovimentacao {

	private final ConcurrentHashMap<ChaveTrava, ReentrantLock> travas = new ConcurrentHashMap<>();

	public <T> T executar(ChaveTrava chave, Supplier<T> operacao) {
		ReentrantLock trava = travas.computeIfAbsent(chave, ignorada -> new ReentrantLock());
		trava.lock();
		try {
			return operacao.get();
		} finally {
			trava.unlock();
		}
	}

}
