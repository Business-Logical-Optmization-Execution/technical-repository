package com.portalblox.controller;

import com.portalblox.bling.BlingDeposito;
import com.portalblox.bling.DepositoService;
import com.portalblox.controller.docs.BlingApi;
import com.portalblox.controller.docs.BlingApi.BlingStatusResponse;
import com.portalblox.controller.docs.BlingApi.DepositoPadraoResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/bling")
public class BlingController implements BlingApi {

	private final DepositoService depositoService;

	public BlingController(DepositoService depositoService) {
		this.depositoService = depositoService;
	}

	@GetMapping("/status")
	@Override
	public ResponseEntity<BlingStatusResponse> status() {
		BlingDeposito deposito = depositoService.atualizarDepositoPadrao();
		return ResponseEntity.ok(new BlingStatusResponse(true,
				new DepositoPadraoResponse(deposito.id(), deposito.descricao())));
	}

}
