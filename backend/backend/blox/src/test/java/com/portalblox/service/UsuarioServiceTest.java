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
import com.portalblox.exception.UsuarioJaInativoException;
import com.portalblox.repository.PerfilAcessoRepository;
import com.portalblox.repository.UsuarioRepository;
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
