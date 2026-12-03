package com.portalblox.controller;

import com.portalblox.bling.BlingClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/bling")
public class BlingController {

	private final BlingClient blingClient;

	public BlingController(BlingClient blingClient) {
		this.blingClient = blingClient;
	}

	@GetMapping("/status")
	public ResponseEntity<BlingStatusResponse> status() {
		blingClient.listarDepositos(1);
		return ResponseEntity.ok(new BlingStatusResponse(true));
	}

	public record BlingStatusResponse(boolean conectado) {
	}

}
