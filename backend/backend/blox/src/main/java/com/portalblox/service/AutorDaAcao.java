package com.portalblox.service;

import com.portalblox.entity.Usuario;
import com.portalblox.exception.AutorInativoException;
import com.portalblox.exception.AutorInexistenteException;
import com.portalblox.exception.AutorNaoInformadoException;
import com.portalblox.repository.UsuarioRepository;
import org.springframework.stereotype.Component;

/**
 * Resolve o X-Usuario-Id das rotas auditadas (A.2). A autoria e declarada pelo cliente:
 * aqui so se confere que o usuario informado existe e esta ativo.
 */
@Component
public class AutorDaAcao {

	private final UsuarioRepository usuarioRepository;

	public AutorDaAcao(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	public Usuario exigir(String cabecalho) {
		Usuario autor = usuarioRepository.findById(identificador(cabecalho))
				.orElseThrow(AutorInexistenteException::new);
		if (Boolean.TRUE.equals(autor.getAtivo())) {
			return autor;
		}
		throw new AutorInativoException();
	}

	private Integer identificador(String cabecalho) {
		if (cabecalho == null || !cabecalho.matches("\\d{1,10}")) {
			throw new AutorNaoInformadoException();
		}
		long valor = Long.parseLong(cabecalho);
		if (valor < 1 || valor > Integer.MAX_VALUE) {
			throw new AutorNaoInformadoException();
		}
		return (int) valor;
	}

}
