package com.portalblox.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnumsMovimentacaoTest {

	@Test
	void motivoTemSomenteAvariaEOutro() {
		assertEquals(List.of("AVARIA", "OUTRO"), nomes(MotivoMovimentacao.values()));
	}

	@Test
	void tipoNaoTemEstorno() {
		assertEquals(List.of("SALDO_INICIAL", "AJUSTE", "ENTRADA", "SAIDA"), nomes(TipoMovimentacao.values()));
	}

	private static List<String> nomes(Enum<?>[] valores) {
		return Arrays.stream(valores).map(Enum::name).toList();
	}

}
