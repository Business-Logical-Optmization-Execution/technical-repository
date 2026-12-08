package com.portalblox.mapper;

import com.portalblox.dto.ConfiguracaoRequestDto;
import com.portalblox.dto.ConfiguracaoResponseDto;
import com.portalblox.entity.Configuracao;

public class ConfiguracaoMapper {

	/** O ID da linha unica fica com o service. */
	public static Configuracao toEntity(ConfiguracaoRequestDto dto) {
		return new Configuracao(null, dto.getEstoqueMinimoGlobal(), dto.getExibirFotos());
	}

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
