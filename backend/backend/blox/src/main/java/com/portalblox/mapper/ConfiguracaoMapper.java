package com.portalblox.mapper;

import com.portalblox.dto.ConfiguracaoResponseDto;
import com.portalblox.entity.Configuracao;

public class ConfiguracaoMapper {

	// `Long` (e nao `long`): a contagem e nula ate o B7, e um nulo num parametro
	// primitivo daria NullPointerException.
	public static ConfiguracaoResponseDto toResponseDto(Configuracao entity, Long produtosComMinimoProprio) {
		ConfiguracaoResponseDto dto = new ConfiguracaoResponseDto();
		dto.setEstoqueMinimoGlobal(entity.getEstoqueMinimoGlobal());
		dto.setExibirFotos(entity.getExibirFotos());
		dto.setProdutosComMinimoProprio(produtosComMinimoProprio);
		return dto;
	}

}
