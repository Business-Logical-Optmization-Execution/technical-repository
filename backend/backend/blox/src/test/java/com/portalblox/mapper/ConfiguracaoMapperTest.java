package com.portalblox.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.portalblox.dto.ConfiguracaoResponseDto;
import com.portalblox.entity.Configuracao;
import com.portalblox.repository.ConfiguracaoRepository;
import com.portalblox.service.ConfiguracaoService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ConfiguracaoMapperTest {

	@Test
	void montaARespostaComProdutosComMinimoProprioNuloSemNullPointer() {
		Configuracao configuracao = new Configuracao(1, 5, true);

		ConfiguracaoResponseDto dto = ConfiguracaoMapper.toResponseDto(configuracao, null);

		assertEquals(5, dto.getEstoqueMinimoGlobal());
		assertEquals(true, dto.getExibirFotos());
		assertNull(dto.getProdutosComMinimoProprio());
	}

	@Test
	void ateOB7AContagemDoServiceENula() {
		ConfiguracaoService servico = new ConfiguracaoService(Mockito.mock(ConfiguracaoRepository.class));

		assertNull(servico.contarProdutosComMinimoProprio());
	}

}
