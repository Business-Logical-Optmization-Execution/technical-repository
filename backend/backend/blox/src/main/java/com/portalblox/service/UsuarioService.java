package com.portalblox.service;

import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditado;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.PerfilAcesso;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.CredenciaisInvalidasException;
import com.portalblox.exception.DadosInvalidosException;
import com.portalblox.exception.DetectorChaveDuplicada;
import com.portalblox.exception.PerfilAcessoNaoEncontradoException;
import com.portalblox.exception.UltimoAdministradorException;
import com.portalblox.exception.UsuarioInativoException;
import com.portalblox.exception.UsuarioJaExisteException;
import com.portalblox.exception.UsuarioJaInativoException;
import com.portalblox.exception.UsuarioNaoEncontradoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.repository.PerfilAcessoRepository;
import com.portalblox.repository.UsuarioRepository;
import com.portalblox.service.auditoria.DetalheAlteracao;
import com.portalblox.service.auditoria.DetalheAlteracao.Campo;
import com.portalblox.service.usuario.AlteracaoUsuario;
import com.portalblox.service.usuario.NovoUsuario;
import com.portalblox.service.usuario.TrocaDeSenha;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

	private static final String PERFIL_ADMINISTRADOR = "Administrador";

	private static final String DETALHE_REDEFINICAO = "Senha redefinida sem a senha atual";

	private final UsuarioRepository usuarioRepository;
	private final PerfilAcessoRepository perfilAcessoRepository;

	private final AuditoriaService auditoriaService;

	public UsuarioService(UsuarioRepository usuarioRepository,
			PerfilAcessoRepository perfilAcessoRepository,
			AuditoriaService auditoriaService) {
		this.usuarioRepository = usuarioRepository;
		this.perfilAcessoRepository = perfilAcessoRepository;
		this.auditoriaService = auditoriaService;
	}

	public List<PerfilAcesso> listarPerfis() {
		return perfilAcessoRepository.findAll(Sort.by("id"));
	}

	public List<Usuario> listar(boolean incluirInativos) {
		if (incluirInativos) {
			return usuarioRepository.findAll();
		}
		return usuarioRepository.findByAtivoTrue();                    // RN-04
	}

	public Usuario buscarPorId(Integer id) {
		return usuarioRepository.findById(id)
				.orElseThrow(UsuarioNaoEncontradoException::new);
	}

	public Usuario autenticar(String email, String senha) {
		String emailNormalizado = email == null ? "" : email.trim();
		Usuario usuario = usuarioRepository.findByEmail(emailNormalizado)
				.orElseThrow(CredenciaisInvalidasException::new);
		if (!Boolean.TRUE.equals(usuario.getAtivo())
				|| senha == null
				|| !senha.equals(usuario.getSenha())) {
			throw new CredenciaisInvalidasException();
		}
		return usuario;
	}

	@Transactional
	public Usuario cadastrar(NovoUsuario novo, Usuario autor) {
		Usuario usuario = novo.usuario();
		if (usuarioRepository.existsByEmail(usuario.getEmail())) {    // RN-02
			throw new UsuarioJaExisteException();
		}
		usuario.setPerfilAcesso(buscarPerfil(novo.perfilAcessoId())); // RN-08
		usuario.setAtivo(true);
		Usuario salvo = salvar(usuario);
		auditoriaService.registrar(autor, evento(AcaoAuditoria.USUARIO_CRIADO, salvo));
		return salvo;
	}

	@Transactional
	public Usuario atualizar(AlteracaoUsuario alteracao, Usuario autor) {
		Usuario existente = buscarPorId(alteracao.id());
		Usuario dados = alteracao.dados();
		if (usuarioRepository.existsByEmailAndIdNot(dados.getEmail(), alteracao.id())) {
			throw new UsuarioJaExisteException();                      // RN-02
		}
		Usuario anterior = copiaEditavel(existente);                   // antes de alterar
		existente.setNome(dados.getNome());                           // só campos editáveis;
		existente.setEmail(dados.getEmail());                          // senha e ativo preservados
		existente.setPerfilAcesso(buscarPerfil(alteracao.perfilAcessoId())); // RN-08
		Usuario salvo = salvar(existente);
		auditoriaService.registrar(autor, new EventoAuditoria(AcaoAuditoria.USUARIO_EDITADO, AlvoAuditado.usuario(salvo),
				mudancas(anterior, salvo)));
		return salvo;
	}

	@Transactional
	public void alterarSenha(TrocaDeSenha troca, Usuario autor) {
		Usuario usuario = buscarPorId(troca.id());
		if (!Boolean.TRUE.equals(usuario.getAtivo())) {
			throw new UsuarioInativoException("Usuário inativo não pode ter a senha alterada.");
		}
		if (troca.senhaAtual() != null && !troca.senhaAtual().equals(usuario.getSenha())) {
			throw new ValidacaoException("senhaAtual", "A senha atual está incorreta.");
		}
		usuario.setSenha(troca.novaSenha());
		usuarioRepository.save(usuario);
		auditoriaService.registrar(autor, new EventoAuditoria(AcaoAuditoria.SENHA_ALTERADA, AlvoAuditado.usuario(usuario),
				troca.senhaAtual() == null ? DETALHE_REDEFINICAO : null));
	}

	@Transactional
	public void inativar(Integer id, Usuario autor) {
		Usuario usuario = buscarPorId(id);
		if (!usuario.getAtivo()) {                                    // RN-05
			throw new UsuarioJaInativoException();
		}
		if (PERFIL_ADMINISTRADOR.equals(usuario.getPerfilAcesso().getNome())
				&& usuarioRepository.findAtivosPorPerfilParaAtualizacao(PERFIL_ADMINISTRADOR).size() <= 1) {
			throw new UltimoAdministradorException();
		}
		usuario.setAtivo(false);                                       // RN-03
		usuarioRepository.save(usuario);
		auditoriaService.registrar(autor, evento(AcaoAuditoria.USUARIO_DESATIVADO, usuario));
	}

	/** Evento sem detalhe. */
	private EventoAuditoria evento(AcaoAuditoria acao, Usuario alvo) {
		return new EventoAuditoria(acao, AlvoAuditado.usuario(alvo), null);
	}

	private Usuario copiaEditavel(Usuario usuario) {
		Usuario copia = new Usuario();
		copia.setNome(usuario.getNome());
		copia.setEmail(usuario.getEmail());
		copia.setPerfilAcesso(usuario.getPerfilAcesso());
		return copia;
	}

	private String mudancas(Usuario antes, Usuario depois) {
		return new DetalheAlteracao()
				.comparar(new Campo("Nome", antes.getNome(), depois.getNome()))
				.comparar(new Campo("E-mail", antes.getEmail(), depois.getEmail()))
				.comparar(new Campo("Perfil", antes.getPerfilAcesso().getNome(), depois.getPerfilAcesso().getNome()))
				.texto();
	}

	private Usuario salvar(Usuario usuario) {
		try {
			return usuarioRepository.saveAndFlush(usuario);
		} catch (DataIntegrityViolationException excecao) {
			if (DetectorChaveDuplicada.ehChaveDuplicada(excecao)) {
				throw new UsuarioJaExisteException();
			}
			throw new DadosInvalidosException("Violação de integridade dos dados.");
		}
	}

	private PerfilAcesso buscarPerfil(Integer id) {
		return perfilAcessoRepository.findById(id)
				.orElseThrow(PerfilAcessoNaoEncontradoException::new);
	}

}
