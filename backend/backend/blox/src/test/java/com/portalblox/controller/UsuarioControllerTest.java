package com.portalblox.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portalblox.entity.PerfilAcesso;
import com.portalblox.entity.Usuario;
import com.portalblox.repository.UsuarioRepository;
import com.portalblox.service.AutorDaAcao;
import com.portalblox.service.UsuarioService;
import com.portalblox.service.usuario.TrocaDeSenha;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** O AutorDaAcao e o real: so o repositorio e simulado, para a regra do cabecalho rodar. */
@WebMvcTest(UsuarioController.class)
@Import(AutorDaAcao.class)
class UsuarioControllerTest {

	private static final String NOVO_USUARIO =
			"{\"nome\":\"Lucia\",\"email\":\"lucia@ottimos.com\",\"senha\":\"12345678\",\"perfilAcessoId\":2}";

	private static final String ALTERACAO =
			"{\"nome\":\"Ronaldo\",\"email\":\"ronaldo@ottimos.com\",\"perfilAcessoId\":2}";

	private static final String NOVA_SENHA = "{\"novaSenha\":\"12345678\"}";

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

	@Test
	void cadastrarEditarEAlterarSenhaSemCabecalhoRespondem400() throws Exception {
		for (var requisicao : new MockHttpServletRequestBuilder[] {
				post("/usuarios").content(NOVO_USUARIO),
				put("/usuarios/3").content(ALTERACAO),
				patch("/usuarios/3/senha").content(NOVA_SENHA) }) {
			mockMvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.mensagem").value("Informe o usuário que fez a ação."));
		}

		verifyNoInteractions(usuarioService);
	}

	@Test
	void corpoInvalidoSemCabecalhoRespondeOsErrosDosCampos() throws Exception {
		mockMvc.perform(post("/usuarios").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"Lucia\",\"senha\":\"12345678\",\"perfilAcessoId\":2}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros[?(@.campo == 'email')]").exists());

		verifyNoInteractions(usuarioService);
	}

	@Test
	void cadastrarEEditarRepassamOAutor() throws Exception {
		Usuario marcia = usuario(true);
		given(usuarioRepository.findById(1)).willReturn(Optional.of(marcia));
		Usuario salvo = usuario(true);
		salvo.setPerfilAcesso(new PerfilAcesso());
		given(usuarioService.cadastrar(any(), eq(marcia))).willReturn(salvo);
		given(usuarioService.atualizar(any(), eq(marcia))).willReturn(salvo);

		mockMvc.perform(post("/usuarios").header("X-Usuario-Id", "1")
				.contentType(MediaType.APPLICATION_JSON).content(NOVO_USUARIO))
				.andExpect(status().isCreated());
		mockMvc.perform(put("/usuarios/3").header("X-Usuario-Id", "1")
				.contentType(MediaType.APPLICATION_JSON).content(ALTERACAO))
				.andExpect(status().isOk());
	}

	@Test
	void alterarSenhaRepassaATrocaEOAutor() throws Exception {
		Usuario marcia = usuario(true);
		given(usuarioRepository.findById(1)).willReturn(Optional.of(marcia));

		mockMvc.perform(patch("/usuarios/3/senha").header("X-Usuario-Id", "1")
				.contentType(MediaType.APPLICATION_JSON).content(NOVA_SENHA))
				.andExpect(status().isNoContent());

		verify(usuarioService).alterarSenha(new TrocaDeSenha(3, null, "12345678"), marcia);
	}

	private Usuario usuario(boolean ativo) {
		Usuario usuario = new Usuario();
		usuario.setAtivo(ativo);
		return usuario;
	}

}
