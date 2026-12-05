package com.portalblox.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portalblox.entity.Usuario;
import com.portalblox.repository.UsuarioRepository;
import com.portalblox.service.AutorDaAcao;
import com.portalblox.service.UsuarioService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** O AutorDaAcao e o real: so o repositorio e simulado, para a regra do cabecalho rodar. */
@WebMvcTest(UsuarioController.class)
@Import(AutorDaAcao.class)
class UsuarioControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UsuarioRepository usuarioRepository;

	@MockitoBean
	private UsuarioService usuarioService;

	@Test
	void desativarSemCabecalhoResponde400SemEscrever() throws Exception {
		mockMvc.perform(delete("/usuarios/4"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("Informe o usuário que fez a ação."))
				.andExpect(jsonPath("$.erros").isEmpty());

		verifyNoInteractions(usuarioService);
	}

	@Test
	void cabecalhoNaoNumericoResponde400() throws Exception {
		mockMvc.perform(delete("/usuarios/4").header("X-Usuario-Id", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("Informe o usuário que fez a ação."));

		verifyNoInteractions(usuarioService);
	}

	@Test
	void autorInexistenteResponde400() throws Exception {
		given(usuarioRepository.findById(999)).willReturn(Optional.empty());

		mockMvc.perform(delete("/usuarios/4").header("X-Usuario-Id", "999"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("O usuário que fez a ação não existe."))
				.andExpect(jsonPath("$.erros").isEmpty());

		verifyNoInteractions(usuarioService);
	}

	@Test
	void autorInativoResponde422() throws Exception {
		given(usuarioRepository.findById(3)).willReturn(Optional.of(usuario(false)));

		mockMvc.perform(delete("/usuarios/4").header("X-Usuario-Id", "3"))
				.andExpect(status().isUnprocessableEntity())
				.andExpect(jsonPath("$.mensagem").value("O usuário que fez a ação está inativo."));

		verifyNoInteractions(usuarioService);
	}

	@Test
	void autorValidoDesativaERepassaOAutor() throws Exception {
		Usuario marcia = usuario(true);
		given(usuarioRepository.findById(1)).willReturn(Optional.of(marcia));

		mockMvc.perform(delete("/usuarios/4").header("X-Usuario-Id", "1"))
				.andExpect(status().isNoContent());

		verify(usuarioService).inativar(4, marcia);
	}

	private Usuario usuario(boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setAtivo(ativo);
		return usuario;
	}

}
