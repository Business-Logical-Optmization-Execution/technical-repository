package com.portalblox.service;

import com.portalblox.entity.AvisoFalta;
import com.portalblox.entity.StatusAviso;
import com.portalblox.exception.AvisoFaltaNaoEncontradoException;
import com.portalblox.exception.FuncionalidadePendenteException;
import com.portalblox.repository.AvisoFaltaRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AvisoFaltaService {

	private final AvisoFaltaRepository avisoFaltaRepository;

	public AvisoFaltaService(AvisoFaltaRepository avisoFaltaRepository) {
		this.avisoFaltaRepository = avisoFaltaRepository;
	}

	public AvisoFalta registrar(Long produtoId, Integer usuarioId, String observacao) {
		// Refeito em B8: o produto passa a ser validado no Bling (404 se nao existe,
		// 422 se inativo) e o codigo e o nome sao copiados para o aviso. O B8 tambem
		// deve capturar a DataIntegrityViolationException do indice unico do aviso
		// ABERTO e trata-la como soma ao aviso aberto.
		throw new FuncionalidadePendenteException("B8");
	}

	public List<AvisoFalta> listar(StatusAviso status) {
		return avisoFaltaRepository.buscarPorStatus(status);
	}

	public AvisoFalta resolver(Integer id) {
		AvisoFalta aviso = avisoFaltaRepository.findById(id)
				.orElseThrow(AvisoFaltaNaoEncontradoException::new);
		aviso.resolver();
		return avisoFaltaRepository.save(aviso);
	}

}
