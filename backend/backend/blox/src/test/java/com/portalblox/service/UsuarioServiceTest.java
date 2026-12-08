package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditoria;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.PerfilAcesso;
import com.portalblox.entity.Usuario;
import com.portalblox.exception.UltimoAdministradorException;
import com.portalblox.exception.UsuarioJaExisteException;
import com.portalblox.exception.UsuarioJaInativoException;
import com.portalblox.exception.ValidacaoException;
import com.portalblox.repository.PerfilAcessoRepository;
import com.portalblox.repository.UsuarioRepository;
import com.portalblox.service.usuario.AlteracaoUsuario;
import com.portalblox.service.usuario.NovoUsuario;
import com.portalblox.service.usuario.TrocaDeSenha;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private PerfilAcessoRepository perfilAcessoRepository;

	@Mock
	private AuditoriaService auditoriaService;

	@InjectMocks
	private UsuarioService usuarioService;

	private final Usuario marcia = usuario(1, "Márcia", "Administrador");

	@Test
	void desativarRegistraAAuditoriaComAutorEAlvo() {
		Usuario valdir = usuario(4, "Valdir", "Operador");
		given(usuarioRepository.findById(4)).willReturn(Optional.of(valdir));

		usuarioService.inativar(4, marcia);

		assertFalse(valdir.getAtivo());
		EventoAuditoria evento = eventoRegistrado();
		assertEquals(AcaoAuditoria.USUARIO_DESATIVADO, evento.acao());
		assertEquals(AlvoAuditoria.USUARIO, evento.alvo().tipo());
		assertEquals(4L, evento.alvo().id());
		assertEquals("Valdir", evento.alvo().descricao());
		assertNull(evento.detalhe());
	}

	@Test
	void usuarioJaInativoNaoGeraAuditoria() {
		Usuario valdir = usuario(4, "Valdir", "Operador");
		valdir.setAtivo(false);
		given(usuarioRepository.findById(4)).willReturn(Optional.of(valdir));

		assertThrows(UsuarioJaInativoException.class, () -> usuarioService.inativar(4, marcia));
		verifyNoInteractions(auditoriaService);
	}

	@Test
	void ultimoAdministradorNaoGeraAuditoria() {
		given(usuarioRepository.findById(1)).willReturn(Optional.of(marcia));
		given(usuarioRepository.findAtivosPorPerfilParaAtualizacao("Administrador")).willReturn(List.of(marcia));

		assertThrows(UltimoAdministradorException.class, () -> usuarioService.inativar(1, marcia));
		verifyNoInteractions(auditoriaService);
	}

	@Test
	void falhaDaAuditoriaPropagaParaDesfazerATransacao() {
		given(usuarioRepository.findById(4)).willReturn(Optional.of(usuario(4, "Valdir", "Operador")));
		RuntimeException falha = new IllegalStateException("banco");
		doThrow(falha).when(auditoriaService).registrar(any(), any());

		assertSame(falha, assertThrows(IllegalStateException.class, () -> usuarioService.inativar(4, marcia)));
	}

	@Test
	void cadastrarRegistraUsuarioCriado() {
		Usuario lucia = usuario(5, "Lúcia", "Operador");
		given(perfilAcessoRepository.findById(2)).willReturn(Optional.of(lucia.getPerfilAcesso()));
		given(usuarioRepository.saveAndFlush(lucia)).willReturn(lucia);

		usuarioService.cadastrar(new NovoUsuario(lucia, 2), marcia);

		EventoAuditoria evento = eventoRegistrado();
		assertEquals(AcaoAuditoria.USUARIO_CRIADO, evento.acao());
		assertEquals(5L, evento.alvo().id());
		assertEquals("Lúcia", evento.alvo().descricao());
		assertNull(evento.detalhe());
	}

	@Test
	void emailDuplicadoNaoGeraAuditoria() {
		Usuario lucia = usuario(5, "Lúcia", "Operador");
		lucia.setEmail("marcia@ottimos.com");
		given(usuarioRepository.existsByEmail("marcia@ottimos.com")).willReturn(true);

		assertThrows(UsuarioJaExisteException.class,
				() -> usuarioService.cadastrar(new NovoUsuario(lucia, 2), marcia));
		verifyNoInteractions(auditoriaService);
	}

	@Test
	void edicaoListaSoOsCamposAlterados() {
		Usuario ronaldo = usuario(3, "Ronaldo", "Operador");
		editar(ronaldo, usuario(3, "Ronaldo Lima", "Administrador"));

		EventoAuditoria evento = eventoRegistrado();
		assertEquals(AcaoAuditoria.USUARIO_EDITADO, evento.acao());
		assertEquals("Ronaldo Lima", evento.alvo().descricao());
		assertEquals("Nome: Ronaldo → Ronaldo Lima; Perfil: Operador → Administrador", evento.detalhe());
	}

	@Test
	void edicaoSemMudancaTemDetalheNulo() {
		editar(usuario(3, "Ronaldo", "Operador"), usuario(3, "Ronaldo", "Operador"));

		assertNull(eventoRegistrado().detalhe());
	}

	@Test
	void trocaComASenhaAtualNaoTemDetalhe() {
		Usuario ronaldo = comSenha(usuario(3, "Ronaldo", "Operador"), "senha-antiga");
		given(usuarioRepository.findById(3)).willReturn(Optional.of(ronaldo));

		usuarioService.alterarSenha(new TrocaDeSenha(3, "senha-antiga", "senha-nova-1"), marcia);

		EventoAuditoria evento = eventoRegistrado();
		assertEquals(AcaoAuditoria.SENHA_ALTERADA, evento.acao());
		assertNull(evento.detalhe());
		assertFalse(evento.toString().contains("senha-"));
	}

	@Test
	void redefinicaoSemASenhaAtualFicaMarcadaNoDetalhe() {
		Usuario ronaldo = comSenha(usuario(3, "Ronaldo", "Operador"), "senha-antiga");
		given(usuarioRepository.findById(3)).willReturn(Optional.of(ronaldo));

		usuarioService.alterarSenha(new TrocaDeSenha(3, null, "senha-nova-1"), marcia);

		EventoAuditoria evento = eventoRegistrado();
		assertEquals("Senha redefinida sem a senha atual", evento.detalhe());
		assertFalse(evento.toString().contains("senha-"));
	}

	@Test
	void senhaAtualErradaNaoGeraAuditoria() {
		Usuario ronaldo = comSenha(usuario(3, "Ronaldo", "Operador"), "senha-antiga");
		given(usuarioRepository.findById(3)).willReturn(Optional.of(ronaldo));

		assertThrows(ValidacaoException.class,
				() -> usuarioService.alterarSenha(new TrocaDeSenha(3, "errada", "senha-nova-1"), marcia));
		verifyNoInteractions(auditoriaService);
	}

	private void editar(Usuario existente, Usuario dados) {
		given(usuarioRepository.findById(3)).willReturn(Optional.of(existente));
		given(perfilAcessoRepository.findById(2)).willReturn(Optional.of(dados.getPerfilAcesso()));
		given(usuarioRepository.saveAndFlush(existente)).willReturn(existente);

		usuarioService.atualizar(new AlteracaoUsuario(3, dados, 2), marcia);
	}

	private Usuario comSenha(Usuario usuario, String senha) {
		usuario.setSenha(senha);
		return usuario;
	}

	private EventoAuditoria eventoRegistrado() {
		ArgumentCaptor<EventoAuditoria> captor = ArgumentCaptor.forClass(EventoAuditoria.class);
		verify(auditoriaService).registrar(eq(marcia), captor.capture());
		return captor.getValue();
	}

	private static Usuario usuario(int id, String nome, String perfil) {
		PerfilAcesso perfilAcesso = new PerfilAcesso();
		perfilAcesso.setNome(perfil);
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setNome(nome);
		usuario.setPerfilAcesso(perfilAcesso);
		usuario.setAtivo(true);
		return usuario;
	}

}
