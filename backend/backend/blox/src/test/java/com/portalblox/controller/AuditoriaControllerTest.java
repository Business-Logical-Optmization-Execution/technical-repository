package com.portalblox.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditado;
import com.portalblox.entity.Auditoria;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.Usuario;
import com.portalblox.service.AuditoriaService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuditoriaController.class)
class AuditoriaControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuditoriaService auditoriaService;

	@Test
	void consultaSemCabecalhoDevolveOFormatoDeA11() throws Exception {
		Usuario marcia = usuario(1, "Márcia");
		Auditoria entrada = new Auditoria(marcia, new EventoAuditoria(
				AcaoAuditoria.USUARIO_DESATIVADO, AlvoAuditado.usuario(usuario(4, "Valdir")), null));
		entrada.aoCriar();
		given(auditoriaService.listar(any())).willReturn(List.of(entrada));

		mockMvc.perform(get("/auditoria"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].acao").value("USUARIO_DESATIVADO"))
				.andExpect(jsonPath("$[0].dataHora").isString())
				.andExpect(jsonPath("$[0].usuario.id").value(1))
				.andExpect(jsonPath("$[0].usuario.nome").value("Márcia"))
				.andExpect(jsonPath("$[0].alvo.tipo").value("USUARIO"))
				.andExpect(jsonPath("$[0].alvo.id").value(4))
				.andExpect(jsonPath("$[0].alvo.descricao").value("Valdir"))
				.andExpect(jsonPath("$[0].detalhe").isEmpty());
	}

	@Test
	void filtrosInvalidosSaemReunidosNum400() throws Exception {
		mockMvc.perform(get("/auditoria?usuarioId=x&de=ontem&limite=0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.length()").value(3));

		verifyNoInteractions(auditoriaService);
	}

	private Usuario usuario(int id, String nome) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setNome(nome);
		return usuario;
	}

}
