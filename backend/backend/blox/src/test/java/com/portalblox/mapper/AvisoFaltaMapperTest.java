package com.portalblox.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portalblox.dto.AvisoFaltaResponseDto;
import com.portalblox.entity.AvisoFalta;
import com.portalblox.entity.StatusAviso;
import com.portalblox.entity.Usuario;
import org.junit.jupiter.api.Test;

class AvisoFaltaMapperTest {

	private static Usuario valdir() {
		Usuario usuario = new Usuario();
		usuario.setId(4);
		usuario.setNome("Valdir");
		return usuario;
	}

	@Test
	void montaOProdutoAPartirDaCopiaGravadaNoAviso() {
		AvisoFalta aviso = new AvisoFalta(6423817761L, "000401", "Fita Métrica 5 m",
				valdir(), "acabou na prateleira");

		AvisoFaltaResponseDto dto = AvisoFaltaMapper.toResponseDto(aviso);

		assertNotNull(dto.getProduto());
		assertEquals(6423817761L, dto.getProduto().getId());
		assertEquals("000401", dto.getProduto().getSku());
		assertEquals("Fita Métrica 5 m", dto.getProduto().getNome());
		assertEquals(StatusAviso.ABERTO, dto.getStatus());
		assertEquals(1, dto.getQuantidadeAvisos());
		assertFalse(dto.isSomado());
		assertEquals("acabou na prateleira", dto.getObservacao());
		assertEquals(4, dto.getUsuario().getId());
		assertEquals("Valdir", dto.getUsuario().getNome());
	}

	@Test
	void avisoSomadoEResolvidoContinuamFuncionando() {
		AvisoFalta aviso = new AvisoFalta(6423817753L, "000103", "Broca Aço Rápido 5 mm", valdir(), null);
		aviso.somarAviso();
		aviso.resolver();

		AvisoFaltaResponseDto dto = AvisoFaltaMapper.toResponseDto(aviso);

		assertEquals(6423817753L, dto.getProduto().getId());
		assertEquals(2, dto.getQuantidadeAvisos());
		assertTrue(dto.isSomado());
		assertEquals(StatusAviso.RESOLVIDO, dto.getStatus());
	}

}
