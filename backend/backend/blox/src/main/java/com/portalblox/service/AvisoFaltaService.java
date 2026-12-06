package com.portalblox.service;

import com.portalblox.bling.BlingClient;
import com.portalblox.bling.BlingException;
import com.portalblox.bling.BlingProduto;
import com.portalblox.entity.AvisoFalta;
import com.portalblox.entity.StatusAviso;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.AvisoFaltaNaoEncontradoException;
import com.portalblox.exception.ProdutoInativoException;
import com.portalblox.exception.ProdutoNaoEncontradoException;
import com.portalblox.exception.UsuarioInativoException;
import com.portalblox.exception.UsuarioNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.repository.AvisoFaltaRepository;
import com.portalblox.repository.UsuarioRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class AvisoFaltaService {

	/** Soma, insere e, se perder a disputa da insercao, soma de novo (uma nova insercao so se o aberto sumiu). */
	private static final int TENTATIVAS = 2;

	private final AvisoFaltaRepository avisoFaltaRepository;

	private final UsuarioRepository usuarioRepository;

	private final BlingClient blingClient;

	public AvisoFaltaService(AvisoFaltaRepository avisoFaltaRepository, UsuarioRepository usuarioRepository,
			BlingClient blingClient) {
		this.avisoFaltaRepository = avisoFaltaRepository;
		this.usuarioRepository = usuarioRepository;
		this.blingClient = blingClient;
	}

	/**
	 * Sem @Transactional de proposito: cada passo usa a transacao do repositorio. Assim, a violacao de
	 * unicidade da insercao nao deixa uma transacao externa marcada para rollback, e a soma seguinte
	 * roda em transacao nova.
	 */
	public AvisoFalta registrar(Long produtoId, Integer usuarioId, String observacao, String usuarioCabecalho) {
		conferirCabecalho(usuarioId, usuarioCabecalho);
		Usuario usuario = usuarioAtivo(usuarioId);
		BlingProduto produto = produtoAtivo(produtoId);
		AvisoFalta novo = new AvisoFalta(produtoId, produto.codigo(), produto.nome(), usuario,
				textoOuNulo(observacao));
		return somarOuGravar(novo);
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

	private AvisoFalta somarOuGravar(AvisoFalta novo) {
		for (int tentativa = 1; ; tentativa++) {
			Optional<AvisoFalta> somado = somarAoAberto(novo.getProdutoId());
			if (somado.isPresent()) {
				return somado.get();
			}
			try {
				return avisoFaltaRepository.saveAndFlush(novo);
			}
			catch (DataIntegrityViolationException disputa) {
				// Outra requisicao abriu o aviso entre a soma e a insercao: o banco recusou o segundo ABERTO.
				if (tentativa == TENTATIVAS) {
					throw disputa;
				}
			}
		}
	}

	private Optional<AvisoFalta> somarAoAberto(Long produtoId) {
		if (avisoFaltaRepository.somarAoAberto(produtoId) == 0) {
			return Optional.empty();
		}
		return avisoFaltaRepository.findByProdutoIdAndStatus(produtoId, StatusAviso.ABERTO);
	}

	/** Sem cabecalho vale o usuarioId do corpo; com cabecalho, os dois precisam ser o mesmo usuario (A.2). */
	private void conferirCabecalho(Integer usuarioId, String cabecalho) {
		String texto = textoOuNulo(cabecalho);
		if (texto == null) {
			return;
		}
		Integer doCabecalho = converterIdentificador(texto);
		if (doCabecalho == null) {
			throw new ValidacaoException("usuarioId", "Use um identificador numérico no cabeçalho X-Usuario-Id.");
		}
		if (!doCabecalho.equals(usuarioId)) {
			throw new ValidacaoException("usuarioId", "Informe o mesmo usuário do cabeçalho X-Usuario-Id.");
		}
	}

	private Usuario usuarioAtivo(Integer usuarioId) {
		Usuario usuario = usuarioRepository.findById(usuarioId)
				.orElseThrow(UsuarioNaoEncontradoException::new);
		if (Boolean.TRUE.equals(usuario.getAtivo())) {
			return usuario;
		}
		throw new UsuarioInativoException("Usuário inativo não pode registrar aviso de falta.");
	}

	/** Uma unica consulta ao Bling (Apendice B): so o cadastro, sem saldo. */
	private BlingProduto produtoAtivo(Long produtoId) {
		BlingProduto produto;
		try {
			produto = blingClient.buscarProduto(produtoId);
		}
		catch (BlingException excecao) {
			if (excecao.getTipo() == BlingException.Tipo.NAO_ENCONTRADO) {
				throw new ProdutoNaoEncontradoException();
			}
			throw excecao;
		}
		if (produto == null) {
			throw new ProdutoNaoEncontradoException();
		}
		if (!"A".equals(produto.situacao())) {
			throw new ProdutoInativoException("Produto inativo não aceita aviso de falta.");
		}
		return produto;
	}

	private static Integer converterIdentificador(String texto) {
		if (!texto.matches("\\d+")) {
			return null;
		}
		try {
			int numero = Integer.parseInt(texto);
			return numero > 0 ? numero : null;
		}
		catch (NumberFormatException excecao) {
			return null;
		}
	}

	private static String textoOuNulo(String valor) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		return valor.strip();
	}

}
