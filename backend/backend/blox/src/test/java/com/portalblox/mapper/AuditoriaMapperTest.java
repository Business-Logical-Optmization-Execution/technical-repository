package com.portalblox.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.portalblox.dto.AuditoriaResponseDto;
import com.portalblox.entity.AcaoAuditoria;
import com.portalblox.entity.AlvoAuditado;
import com.portalblox.entity.Auditoria;
import com.portalblox.entity.EventoAuditoria;
import com.portalblox.entity.ProdutoCopia;
import com.portalblox.entity.Usuario;
import org.junit.jupiter.api.Test;

class AuditoriaMapperTest {

	@Test
	void preservaOIdGrandeDoAlvoEUsaACriacaoComoDataHora() {
		Usuario marcia = new Usuario();
		marcia.setId(1);
		marcia.setNome("Márcia");
		Auditoria entrada = new Auditoria(marcia, new EventoAuditoria(AcaoAuditoria.PRODUTO_EDITADO,
				AlvoAuditado.produto(new ProdutoCopia(6423817762L, "000402", "Nível de Alumínio 60 cm")), null));
		entrada.aoCriar();

		AuditoriaResponseDto dto = AuditoriaMapper.toResponseDto(entrada);

		assertEquals(6423817762L, dto.alvo().id());
		assertEquals("000402 – Nível de Alumínio 60 cm", dto.alvo().descricao());
		assertEquals(entrada.getCriadoEm(), dto.dataHora());
		assertEquals(new AuditoriaResponseDto.Autor(1, "Márcia"), dto.usuario());
		assertNull(dto.detalhe());
	}

}
