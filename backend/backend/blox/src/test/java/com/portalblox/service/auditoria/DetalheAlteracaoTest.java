package com.portalblox.service.auditoria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.portalblox.service.auditoria.DetalheAlteracao.Campo;
import org.junit.jupiter.api.Test;

class DetalheAlteracaoTest {

	@Test
	void campoIgualEhOmitido() {
		String detalhe = new DetalheAlteracao()
				.comparar(new Campo("Nome", "Ronaldo", "Ronaldo"))
				.comparar(new Campo("Estoque mínimo global", 5, 6))
				.texto();

		assertEquals("Estoque mínimo global: 5 → 6", detalhe);
	}

	@Test
	void variasMudancasSaemSeparadasPorPontoEVirgula() {
		String detalhe = new DetalheAlteracao()
				.comparar(new Campo("Nome", "Ronaldo", "Ronaldo Lima"))
				.comparar(new Campo("Perfil", "Operador", "Administrador"))
				.texto();

		assertEquals("Nome: Ronaldo → Ronaldo Lima; Perfil: Operador → Administrador", detalhe);
	}

	@Test
	void semMudancaDevolveNulo() {
		assertNull(new DetalheAlteracao().comparar(new Campo("Nome", "Ronaldo", "Ronaldo")).texto());
	}

}
