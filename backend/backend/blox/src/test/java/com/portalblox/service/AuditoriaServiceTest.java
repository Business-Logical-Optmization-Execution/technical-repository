package com.portalblox.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;

import com.portalblox.dto.AuditoriaFiltro;
import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditado;
import com.portalblox.entity.AlvoAuditoria;
import com.portalblox.entity.Auditoria;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.Usuario;
import com.portalblox.repository.AuditoriaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

	@Mock
	private AuditoriaRepository auditoriaRepository;

	@InjectMocks
	private AuditoriaService auditoriaService;

	@Test
	void gravaAutorAcaoAlvoEDetalhe() {
		Usuario marcia = usuario(1, "Márcia");
		Usuario valdir = usuario(4, "Valdir");

		auditoriaService.registrar(marcia,
				new EventoAuditoria(AcaoAuditoria.USUARIO_DESATIVADO, AlvoAuditado.usuario(valdir), null));

		Auditoria gravada = gravada();
		assertSame(marcia, gravada.getUsuario());
		assertEquals(AcaoAuditoria.USUARIO_DESATIVADO, gravada.getAcao());
		assertEquals(AlvoAuditoria.USUARIO, gravada.getAlvoTipo());
		assertEquals(4L, gravada.getAlvoId());
		assertEquals("Valdir", gravada.getAlvoDescricao());
		assertNull(gravada.getDetalhe());
	}

	@Test
	void alvoDeProdutoGuardaOIdGrandeDoBlingEADescricao() {
		ProdutoCopia nivel = new ProdutoCopia(6423817762L, "000402", "Nível de Alumínio 60 cm");

		auditoriaService.registrar(usuario(1, "Márcia"), new EventoAuditoria(
				AcaoAuditoria.PRODUTO_EDITADO, AlvoAuditado.produto(nivel), "Estoque mínimo: 3 → 1"));

		Auditoria gravada = gravada();
		assertEquals(6423817762L, gravada.getAlvoId());
		assertEquals("000402 – Nível de Alumínio 60 cm", gravada.getAlvoDescricao());
		assertEquals("Estoque mínimo: 3 → 1", gravada.getDetalhe());
	}

	@Test
	void alvoDeConfiguracaoNaoTemId() {
		auditoriaService.registrar(usuario(1, "Márcia"), new EventoAuditoria(
				AcaoAuditoria.CONFIGURACAO_ALTERADA, AlvoAuditado.configuracao(), null));

		Auditoria gravada = gravada();
		assertEquals(AlvoAuditoria.CONFIGURACAO, gravada.getAlvoTipo());
		assertNull(gravada.getAlvoId());
		assertEquals("Configurações", gravada.getAlvoDescricao());
	}

	@Test
	void detalheMaiorQueAColunaEhCortadoEm500() {
		auditoriaService.registrar(usuario(1, "Márcia"), new EventoAuditoria(
				AcaoAuditoria.CONFIGURACAO_ALTERADA, AlvoAuditado.configuracao(), "x".repeat(600)));

		assertEquals(500, gravada().getDetalhe().length());
	}

	@Test
	void listarIncluiODiaFinalInteiroEPaginaPeloLimite() {
		auditoriaService.listar(new AuditoriaFiltro(1, AcaoAuditoria.USUARIO_DESATIVADO,
				LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 5), 10));

		verify(auditoriaRepository).buscarComFiltros(1, AcaoAuditoria.USUARIO_DESATIVADO,
				LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2026, 12, 6, 0, 0), PageRequest.of(0, 10));
	}

	@Test
	void listarSemPeriodoNaoFiltraPorData() {
		auditoriaService.listar(new AuditoriaFiltro(null, null, null, null, 25));

		verify(auditoriaRepository).buscarComFiltros(null, null, null, null, PageRequest.of(0, 25));
	}

	private Auditoria gravada() {
		ArgumentCaptor<Auditoria> captor = ArgumentCaptor.forClass(Auditoria.class);
		verify(auditoriaRepository).save(captor.capture());
		return captor.getValue();
	}

	private Usuario usuario(int id, String nome) {
		Usuario usuario = new Usuario();
		usuario.setId(id);
		usuario.setNome(nome);
		return usuario;
	}

}
