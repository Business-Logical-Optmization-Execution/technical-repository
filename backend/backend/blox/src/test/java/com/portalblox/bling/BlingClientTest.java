package com.portalblox.bling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class BlingClientTest {

	private static final String BASE = "http://bling.test/Api/v3";

	private MockRestServiceServer server;

	private BlingClient client;

	@BeforeEach
	void preparar() {
		BlingProperties properties = new BlingProperties();
		properties.setUrl(BASE);
		properties.setToken("bling-test-token");

		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		BlingConfig.configurar(builder, properties);
		client = new BlingClient(builder.build());
	}

	@AfterEach
	void conferirExpectativas() {
		server.verify();
	}

	@Test
	void enviaTokenEDesembrulhaListaDeDepositos() {
		server.expect(requestTo(BASE + "/depositos?situacao=1"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer bling-test-token"))
				.andRespond(withSuccess("""
						{ "data": [ { "id": 1, "descricao": "Depósito Geral", "situacao": 1,
						              "padrao": true, "desconsiderarSaldo": false } ] }
						""", MediaType.APPLICATION_JSON));

		List<BlingDeposito> depositos = client.listarDepositos(1);

		assertEquals(1, depositos.size());
		assertEquals(1L, depositos.get(0).id());
		assertEquals("Depósito Geral", depositos.get(0).descricao());
		assertTrue(depositos.get(0).padrao());
	}

	@Test
	void listaProdutosComOsFiltrosDoBling() {
		server.expect(requestTo(BASE
				+ "/produtos?pagina=2&limite=100&tipo=PS&criterio=2&filtroSaldoEstoque=1"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{ "data": [ { "id": 6423817762, "codigo": "000402", "nome": "Nível de Alumínio 60 cm",
						              "preco": 49.9, "situacao": "A", "estoque": { "saldoVirtualTotal": 2 } } ] }
						""", MediaType.APPLICATION_JSON));

		List<BlingProduto> produtos = client.listarProdutos(2, 100, "PS", 2, 1);

		assertEquals(1, produtos.size());
		assertEquals("000402", produtos.get(0).codigo());
		assertEquals("Nível de Alumínio 60 cm", produtos.get(0).nome());
	}

	@Test
	void listaProdutosPorCodigoNosTresFiltros() {
		server.expect(requestTo(BASE
				+ "/produtos?codigos%5B%5D=000402&criterio=1&filtroSaldoEstoque=2&pagina=1&limite=100"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{ \"data\": [] }", MediaType.APPLICATION_JSON));

		List<BlingProduto> produtos = client.listarProdutosPorCodigo("000402", 1, 2);

		assertTrue(produtos.isEmpty());
	}

	@Test
	void buscaODetalheDoProduto() {
		server.expect(requestTo(BASE + "/produtos/6423817762"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{ "data": { "id": 6423817762, "codigo": "000402", "nome": "Nível de Alumínio 60 cm",
						            "preco": 49.9, "situacao": "A", "descricaoCurta": "Nível com três bolhas",
						            "imagemURL": "", "marca": "Ferragens Óttimos", "unidade": "UN",
						            "estoque": { "minimo": 3, "localizacao": "D2", "saldoVirtualTotal": 2 } } }
						""", MediaType.APPLICATION_JSON));

		BlingProduto produto = client.buscarProduto(6423817762L);

		assertNotNull(produto);
		assertEquals(6423817762L, produto.id());
		assertEquals("D2", produto.estoque().localizacao());
		assertEquals(3, produto.estoque().minimo());
	}

	@Test
	void criaProdutoEEnviaOCorpoDoPortal() {
		server.expect(requestTo(BASE + "/produtos"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().json("""
						{ "nome": "Trena 3 m", "codigo": "000403", "tipo": "P", "formato": "S", "situacao": "A" }
						""", true))
				.andRespond(withStatus(HttpStatus.CREATED)
						.contentType(MediaType.APPLICATION_JSON)
						.body("{ \"data\": { \"id\": 6423817770 } }"));

		Long id = client.criarProduto(Map.of(
				"nome", "Trena 3 m",
				"codigo", "000403",
				"tipo", "P",
				"formato", "S",
				"situacao", "A"));

		assertEquals(6423817770L, id);
	}

	@Test
	void alteraProdutoComPatch() {
		server.expect(requestTo(BASE + "/produtos/6423817762"))
				.andExpect(method(HttpMethod.PATCH))
				.andExpect(content().json("{ \"estoque\": { \"minimo\": 1 } }", true))
				.andRespond(withSuccess("{ \"data\": { \"id\": 6423817762 } }", MediaType.APPLICATION_JSON));

		Long id = client.alterarProduto(6423817762L, Map.of("estoque", Map.of("minimo", 1)));

		assertEquals(6423817762L, id);
	}

	@Test
	void alteraSituacaoComPatch() {
		server.expect(requestTo(BASE + "/produtos/6423817757/situacoes"))
				.andExpect(method(HttpMethod.PATCH))
				.andExpect(content().json("{ \"situacao\": \"I\" }", true))
				.andRespond(withStatus(HttpStatus.NO_CONTENT));

		client.alterarSituacao(6423817757L, "I");
	}

	@Test
	void buscaSaldosComOsIdsRepetidos() {
		server.expect(requestTo(BASE + "/estoques/saldos/1?idsProdutos%5B%5D=6423817762&filtroSaldoEstoque=1"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("""
						{ "data": [ { "produto": { "id": 6423817762, "codigo": "000402" },
						              "saldoFisicoTotal": 2, "saldoVirtualTotal": 2 } ] }
						""", MediaType.APPLICATION_JSON));

		List<BlingSaldo> saldos = client.buscarSaldos(1L, List.of(6423817762L), 1);

		assertEquals(1, saldos.size());
		assertEquals(2, saldos.get(0).saldoFisicoTotal());
		assertEquals("000402", saldos.get(0).produto().codigo());
	}

	@Test
	void lancaEstoqueComOEnvelopeDoBling() {
		server.expect(requestTo(BASE + "/estoques"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().json("""
						{ "produto": { "id": 6423817762 }, "deposito": { "id": 1 }, "operacao": "S",
						  "quantidade": 1, "observacoes": "Portal Óttimos · Ronaldo · Avaria" }
						""", true))
				.andRespond(withStatus(HttpStatus.CREATED)
						.contentType(MediaType.APPLICATION_JSON)
						.body("{ \"data\": { \"id\": 9011 } }"));

		BlingLancamento lancamento = client.lancarEstoque(6423817762L, 1L, "S", 1,
				"Portal Óttimos · Ronaldo · Avaria");

		assertNotNull(lancamento);
		assertEquals(9011L, lancamento.id());
	}

	@Test
	void traduzErroDeValidacaoComOsCamposDoBling() {
		server.expect(requestTo(BASE + "/produtos"))
				.andRespond(withStatus(HttpStatus.BAD_REQUEST)
						.contentType(MediaType.APPLICATION_JSON)
						.body("""
								{ "error": { "type": "VALIDATION_ERROR", "message": "Valor inválido para codigo",
								  "description": "O código já está em uso.",
								  "fields": [ { "code": 400, "msg": "Código já usado", "element": "codigo" } ] } }
								"""));

		BlingException excecao = assertThrows(BlingException.class,
				() -> client.criarProduto(Map.of("codigo", "000402")));

		assertEquals(BlingException.Tipo.VALIDACAO, excecao.getTipo());
		assertEquals(1, excecao.getCampos().size());
		assertEquals("codigo", excecao.getCampos().get(0).campo());
		assertEquals("Código já usado", excecao.getCampos().get(0).mensagem());
	}

	@Test
	void traduzTokenRecusadoComoAutenticacao() {
		server.expect(requestTo(BASE + "/depositos?situacao=1"))
				.andRespond(withStatus(HttpStatus.UNAUTHORIZED)
						.contentType(MediaType.APPLICATION_JSON)
						.body("{ \"error\": { \"type\": \"AUTHORIZATION_ERROR\", \"message\": \"Token inválido\" } }"));

		BlingException excecao = assertThrows(BlingException.class, () -> client.listarDepositos(1));

		assertEquals(BlingException.Tipo.AUTENTICACAO, excecao.getTipo());
	}

	@Test
	void traduzRecursoInexistente() {
		server.expect(requestTo(BASE + "/produtos/1"))
				.andRespond(withStatus(HttpStatus.NOT_FOUND)
						.contentType(MediaType.APPLICATION_JSON)
						.body("{ \"error\": { \"type\": \"RESOURCE_NOT_FOUND\", \"message\": \"Produto não encontrado\" } }"));

		BlingException excecao = assertThrows(BlingException.class, () -> client.buscarProduto(1L));

		assertEquals(BlingException.Tipo.NAO_ENCONTRADO, excecao.getTipo());
	}

	@Test
	void traduzLimiteDeRequisicoes() {
		server.expect(requestTo(BASE + "/depositos?situacao=1"))
				.andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
						.contentType(MediaType.APPLICATION_JSON)
						.body("{ \"error\": { \"type\": \"TOO_MANY_REQUESTS\", \"message\": \"Cota excedida\" } }"));

		BlingException excecao = assertThrows(BlingException.class, () -> client.listarDepositos(1));

		assertEquals(BlingException.Tipo.COTA, excecao.getTipo());
	}

	@Test
	void traduzFalhaDeConexaoComoIndisponibilidade() {
		server.expect(requestTo(BASE + "/depositos?situacao=1"))
				.andRespond(withException(new ConnectException("Connection refused")));

		BlingException excecao = assertThrows(BlingException.class, () -> client.listarDepositos(1));

		assertEquals(BlingException.Tipo.INDISPONIVEL, excecao.getTipo());
	}

	@Test
	void traduzLeituraEsgotadaDepoisDoEnvioComoSemConfirmacao() {
		server.expect(requestTo(BASE + "/depositos?situacao=1"))
				.andRespond(withException(new HttpTimeoutException("request timed out")));

		BlingException excecao = assertThrows(BlingException.class, () -> client.listarDepositos(1));

		assertEquals(BlingException.Tipo.SEM_CONFIRMACAO, excecao.getTipo());
	}

	@Test
	void traduzTempoDeConexaoEsgotadoComoIndisponibilidade() {
		server.expect(requestTo(BASE + "/depositos?situacao=1"))
				.andRespond(withException(new HttpConnectTimeoutException("connect timed out")));

		BlingException excecao = assertThrows(BlingException.class, () -> client.listarDepositos(1));

		assertEquals(BlingException.Tipo.INDISPONIVEL, excecao.getTipo());
	}

	@Test
	void traduzErroInesperadoComoErroDeIntegracao() {
		server.expect(requestTo(BASE + "/depositos?situacao=1"))
				.andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
						.contentType(MediaType.APPLICATION_JSON)
						.body("{ \"error\": { \"type\": \"SERVER_ERROR\", \"message\": \"Falha inesperada\" } }"));

		BlingException excecao = assertThrows(BlingException.class, () -> client.listarDepositos(1));

		assertEquals(BlingException.Tipo.ERRO, excecao.getTipo());
	}

}
