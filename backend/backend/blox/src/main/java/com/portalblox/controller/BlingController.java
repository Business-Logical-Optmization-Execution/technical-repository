package com.portalblox.controller;

import com.portalblox.bling.BlingDeposito;
import com.portalblox.bling.DepositoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/bling")
public class BlingController {

	private final DepositoService depositoService;

	public BlingController(DepositoService depositoService) {
		this.depositoService = depositoService;
	}

	@GetMapping("/status")
	public ResponseEntity<BlingStatusResponse> status() {
		BlingDeposito deposito = depositoService.atualizarDepositoPadrao();
		return ResponseEntity.ok(new BlingStatusResponse(true,
				new DepositoPadraoResponse(deposito.id(), deposito.descricao())));
	}

	public record BlingStatusResponse(boolean conectado, DepositoPadraoResponse depositoPadrao) {
	}

	public record DepositoPadraoResponse(Long id, String descricao) {
	}

}
