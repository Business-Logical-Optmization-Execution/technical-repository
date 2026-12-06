package com.portalblox.controller;

import com.portalblox.controller.docs.AuditoriaApi;
import com.portalblox.dto.AuditoriaConsulta;
import com.portalblox.dto.AuditoriaFiltro;
import com.portalblox.dto.AuditoriaResponseDto;
import com.portalblox.mapper.AuditoriaMapper;
import com.portalblox.service.AuditoriaService;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auditoria")
public class AuditoriaController implements AuditoriaApi {

	private final AuditoriaService auditoriaService;

	public AuditoriaController(AuditoriaService auditoriaService) {
		this.auditoriaService = auditoriaService;
	}

	@GetMapping
	public ResponseEntity<List<AuditoriaResponseDto>> listar(
			@ParameterObject @ModelAttribute AuditoriaConsulta consulta) {
		AuditoriaFiltro filtro = AuditoriaFiltro.validar(consulta);
		return ResponseEntity.ok(AuditoriaMapper.toResponseDto(auditoriaService.listar(filtro)));
	}

}
