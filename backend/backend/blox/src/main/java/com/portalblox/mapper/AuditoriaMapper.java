package com.portalblox.mapper;

import com.portalblox.dto.AuditoriaResponseDto;
import com.portalblox.entity.Auditoria;
import java.util.List;

public class AuditoriaMapper {

	public static AuditoriaResponseDto toResponseDto(Auditoria entity) {
		return new AuditoriaResponseDto(
				entity.getId(),
				entity.getAcao(),
				entity.getCriadoEm(),
				new AuditoriaResponseDto.Autor(entity.getUsuario().getId(), entity.getUsuario().getNome()),
				new AuditoriaResponseDto.Alvo(entity.getAlvoTipo(), entity.getAlvoId(), entity.getAlvoDescricao()),
				entity.getDetalhe());
	}

	public static List<AuditoriaResponseDto> toResponseDto(List<Auditoria> entities) {
		return entities.stream()
				.map(AuditoriaMapper::toResponseDto)
				.toList();
	}

}
