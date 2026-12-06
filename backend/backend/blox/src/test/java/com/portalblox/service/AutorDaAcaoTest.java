package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;

import com.portalblox.entity.Usuario;
import com.portalblox.exception.AutorInativoException;
import com.portalblox.exception.AutorInexistenteException;
import com.portalblox.exception.AutorNaoInformadoException;
import com.portalblox.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AutorDaAcaoTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	@InjectMocks
	private AutorDaAcao autorDaAcao;

	@Test
	void devolveOUsuarioAtivo() {
		Usuario marcia = usuario(true);
		given(usuarioRepository.findById(1)).willReturn(Optional.of(marcia));

		assertSame(marcia, autorDaAcao.exigir("1"));
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {"", "   ", "abc", "-1", "1.5", "0", "2147483648", "99999999999999999999"})
	void cabecalhoInutilizavelNaoConsultaOBanco(String cabecalho) {
		assertThrows(AutorNaoInformadoException.class, () -> autorDaAcao.exigir(cabecalho));
		verifyNoInteractions(usuarioRepository);
	}

	@Test
	void recusaAutorInexistente() {
		given(usuarioRepository.findById(999)).willReturn(Optional.empty());

		assertThrows(AutorInexistenteException.class, () -> autorDaAcao.exigir("999"));
	}

	@Test
	void recusaAutorInativo() {
		given(usuarioRepository.findById(4)).willReturn(Optional.of(usuario(false)));

		assertThrows(AutorInativoException.class, () -> autorDaAcao.exigir("4"));
	}

	private Usuario usuario(boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setAtivo(ativo);
		return usuario;
	}

}
