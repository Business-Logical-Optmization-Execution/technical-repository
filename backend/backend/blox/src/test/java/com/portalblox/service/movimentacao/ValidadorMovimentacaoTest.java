package com.portalblox.service.movimentacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.portalblox.dto.MovimentacaoRequestDto;
import com.portalblox.entity.MotivoMovimentacao;
import com.portalblox.entity.TipoMovimentacao;
import com.portalblox.exception.ValidacaoException;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValidadorMovimentacaoTest {

	private final ValidadorMovimentacao validador = new ValidadorMovimentacao();

	@Test
	void entradaValidaDevolveOPedidoConvertido() {
		PedidoValidado validado = validador.validar(PedidoMovimentacao.de(entrada(), null));

		assertEquals(6423817762L, validado.produtoId());
		assertEquals(3, validado.usuarioId());
		assertEquals(TipoMovimentacao.ENTRADA, validado.tipo());
		assertEquals(5, validado.quantidade());
		assertNull(validado.motivo());
		assertNull(validado.observacao());
	}

	@Test
	void produtoAusenteInformaOProduto() {
		MovimentacaoRequestDto dto = entrada();
		dto.setProdutoId(null);

		assertEquals("Informe o produto.", erros(dto, null).get("produtoId"));
	}

	@Test
	void usuarioAusenteInformaOUsuario() {
		MovimentacaoRequestDto dto = entrada();
		dto.setUsuarioId(null);

		assertEquals("Informe o usuário.", erros(dto, null).get("usuarioId"));
	}

	@Test
	void cabecalhoDivergenteRecusaAntesDeQualquerConsulta() {
		assertEquals("Informe o mesmo usuário do cabeçalho X-Usuario-Id.",
				erros(entrada(), "4").get("usuarioId"));
	}

	@Test
	void cabecalhoIgualAoCorpoNaoRecusa() {
		assertEquals(3, validador.validar(PedidoMovimentacao.de(entrada(), "3")).usuarioId());
	}

	@Test
	void cabecalhoNaoNumericoViraErroDeCampo() {
		assertEquals("Use um identificador numérico no cabeçalho X-Usuario-Id.",
				erros(entrada(), "abc").get("usuarioId"));
	}

	@Test
	void cabecalhoEmBrancoEhIgnorado() {
		assertEquals(3, validador.validar(PedidoMovimentacao.de(entrada(), "  ")).usuarioId());
	}

	@Test
	void tipoAusenteInformaOTipo() {
		MovimentacaoRequestDto dto = entrada();
		dto.setTipo("  ");

		assertEquals("Informe o tipo da movimentação.", erros(dto, null).get("tipo"));
	}

	@Test
	void tipoDesconhecidoOuSaldoInicialNaoSaoAceitos() {
		MovimentacaoRequestDto dto = entrada();
		dto.setTipo("SALDO_INICIAL");

		assertEquals("Use ENTRADA, SAIDA ou AJUSTE.", erros(dto, null).get("tipo"));
	}

	@Test
	void quantidadeAusenteInformaAQuantidade() {
		MovimentacaoRequestDto dto = entrada();
		dto.setQuantidade(null);

		assertEquals("Informe a quantidade.", erros(dto, null).get("quantidade"));
	}

	@Test
	void entradaComQuantidadeZeroRecusa() {
		MovimentacaoRequestDto dto = entrada();
		dto.setQuantidade(0);

		assertEquals("Use um inteiro maior que zero.", erros(dto, null).get("quantidade"));
	}

	@Test
	void ajusteComZeroEAceitoComoBalancoZerado() {
		MovimentacaoRequestDto dto = ajuste("Contagem: nenhuma unidade");
		dto.setQuantidade(0);

		assertEquals(0, validador.validar(PedidoMovimentacao.de(dto, null)).quantidade());
	}

	@Test
	void ajusteComQuantidadeNegativaRecusa() {
		MovimentacaoRequestDto dto = ajuste("Contagem de conferência");
		dto.setQuantidade(-1);

		assertEquals("Use um inteiro igual ou maior que zero.", erros(dto, null).get("quantidade"));
	}

	@Test
	void saidaSemMotivoRecusa() {
		MovimentacaoRequestDto dto = saida();
		dto.setMotivo(null);

		assertEquals("Escolha o motivo da saída.", erros(dto, null).get("motivo"));
	}

	@Test
	void motivoForaDaListaRecusa() {
		MovimentacaoRequestDto dto = saida();
		dto.setMotivo("PERDA");

		assertEquals("Escolha um motivo válido.", erros(dto, null).get("motivo"));
	}

	@Test
	void saidaComAvariaEAceita() {
		PedidoValidado validado = validador.validar(PedidoMovimentacao.de(saida(), null));

		assertEquals(MotivoMovimentacao.AVARIA, validado.motivo());
	}

	@Test
	void motivoOutroSemObservacaoRecusa() {
		MovimentacaoRequestDto dto = saida();
		dto.setMotivo("OUTRO");
		dto.setObservacao("   ");

		assertEquals("Descreva o motivo na observação.", erros(dto, null).get("observacao"));
	}

	@Test
	void ajusteComJustificativaCurtaRecusa() {
		MovimentacaoRequestDto dto = ajuste("curta");

		assertEquals("Escreva uma justificativa com pelo menos 10 caracteres.",
				erros(dto, null).get("observacao"));
	}

	@Test
	void observacaoAcimaDe255CaracteresRecusa() {
		MovimentacaoRequestDto dto = entrada();
		dto.setObservacao("x".repeat(256));

		assertEquals("A observação deve ter no máximo 255 caracteres.", erros(dto, null).get("observacao"));
	}

	@Test
	void documentoAcimaDe120CaracteresRecusa() {
		MovimentacaoRequestDto dto = entrada();
		dto.setDocumento("d".repeat(121));

		assertEquals("O documento deve ter no máximo 120 caracteres.", erros(dto, null).get("documento"));
	}

	@Test
	void observacaoVaziaViraNula() {
		MovimentacaoRequestDto dto = entrada();
		dto.setObservacao("   ");

		assertNull(validador.validar(PedidoMovimentacao.de(dto, null)).observacao());
	}

	@Test
	void variosCamposInvalidosSaemJuntosNumaSoRespostaComOsCamposCertos() {
		MovimentacaoRequestDto dto = entrada();
		dto.setProdutoId(null);
		dto.setTipo(null);
		dto.setQuantidade(null);

		Map<String, String> erros = erros(dto, null);

		assertEquals(3, erros.size());
		assertTrue(erros.containsKey("produtoId"));
		assertTrue(erros.containsKey("tipo"));
		assertTrue(erros.containsKey("quantidade"));
		assertFalse(erros.containsKey("usuarioId"));
	}

	private Map<String, String> erros(MovimentacaoRequestDto dto, String cabecalho) {
		ValidacaoException excecao = assertThrows(ValidacaoException.class,
				() -> validador.validar(PedidoMovimentacao.de(dto, cabecalho)));
		return excecao.getErros();
	}

	private MovimentacaoRequestDto entrada() {
		MovimentacaoRequestDto dto = base();
		dto.setTipo("ENTRADA");
		dto.setQuantidade(5);
		return dto;
	}

	private MovimentacaoRequestDto saida() {
		MovimentacaoRequestDto dto = base();
		dto.setTipo("SAIDA");
		dto.setQuantidade(1);
		dto.setMotivo("AVARIA");
		dto.setObservacao("Bolha trincada");
		return dto;
	}

	private MovimentacaoRequestDto ajuste(String observacao) {
		MovimentacaoRequestDto dto = base();
		dto.setTipo("AJUSTE");
		dto.setQuantidade(3);
		dto.setObservacao(observacao);
		return dto;
	}

	private MovimentacaoRequestDto base() {
		MovimentacaoRequestDto dto = new MovimentacaoRequestDto();
		dto.setProdutoId(6423817762L);
		dto.setUsuarioId(3);
		return dto;
	}

}
