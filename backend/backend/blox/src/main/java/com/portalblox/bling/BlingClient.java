package com.portalblox.bling;

import com.portalblox.bling.BlingException.Campo;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Único ponto do back que fala com o Bling. Monta as requisições, envia o
 * token, desembrulha o envelope {@code data} e traduz os erros do Bling para
 * {@link BlingException}.
 */
public class BlingClient {

	private static final String MENSAGEM_VALIDACAO = "Confira os campos destacados.";
	private static final String MENSAGEM_AUTENTICACAO = "A integração com o Bling não está configurada corretamente.";
	private static final String MENSAGEM_COTA = "O Bling atingiu o limite de requisições. Tente de novo em alguns segundos.";
	private static final String MENSAGEM_INDISPONIVEL = "Não foi possível falar com o Bling. Tente de novo.";
	private static final String MENSAGEM_SEM_CONFIRMACAO = "O Bling não respondeu a tempo depois do envio.";
	private static final String MENSAGEM_NAO_ENCONTRADO = "Recurso não encontrado no Bling.";

	private final RestClient restClient;

	private final JsonMapper jsonMapper = JsonMapper.builder().build();

	public BlingClient(RestClient restClient) {
		this.restClient = restClient;
	}

	/** GET /depositos com o filtro padrão do Bling (situação ativa). */
	public List<BlingDeposito> listarDepositos() {
		return listarDepositos(1);
	}

	/** GET /depositos?situacao=... */
	public List<BlingDeposito> listarDepositos(Integer situacao) {
		Resposta<List<BlingDeposito>> resposta = executar(() -> restClient.get()
				.uri(uri -> {
					uri.path("/depositos");
					if (situacao != null) {
						uri.queryParam("situacao", situacao);
					}
					return uri.build();
				})
				.retrieve()
				.body(new ParameterizedTypeReference<Resposta<List<BlingDeposito>>>() {
				}));
		return resposta == null || resposta.data() == null ? List.of() : resposta.data();
	}

	/** GET /produtos de uma página. */
	public List<BlingProduto> listarProdutos(int pagina, int limite, String tipo, int criterio,
			int filtroSaldoEstoque) {
		Resposta<List<BlingProduto>> resposta = executar(() -> restClient.get()
				.uri(uri -> uri.path("/produtos")
						.queryParam("pagina", pagina)
						.queryParam("limite", limite)
						.queryParam("tipo", tipo)
						.queryParam("criterio", criterio)
						.queryParam("filtroSaldoEstoque", filtroSaldoEstoque)
						.build())
				.retrieve()
				.body(new ParameterizedTypeReference<Resposta<List<BlingProduto>>>() {
				}));
		return resposta == null || resposta.data() == null ? List.of() : resposta.data();
	}

	/** GET /produtos?codigos[]=... — usado para conferir se o SKU já existe. */
	public List<BlingProduto> listarProdutosPorCodigo(String codigo, int criterio, int filtroSaldoEstoque) {
		Resposta<List<BlingProduto>> resposta = executar(() -> restClient.get()
				.uri(uri -> uri.path("/produtos")
						.queryParam("codigos[]", codigo)
						.queryParam("criterio", criterio)
						.queryParam("filtroSaldoEstoque", filtroSaldoEstoque)
						.queryParam("pagina", 1)
						.queryParam("limite", 100)
						.build())
				.retrieve()
				.body(new ParameterizedTypeReference<Resposta<List<BlingProduto>>>() {
				}));
		return resposta == null || resposta.data() == null ? List.of() : resposta.data();
	}

	/** GET /produtos/{id} */
	public BlingProduto buscarProduto(Long id) {
		Resposta<BlingProduto> resposta = executar(() -> restClient.get()
				.uri("/produtos/{id}", id)
				.retrieve()
				.body(new ParameterizedTypeReference<Resposta<BlingProduto>>() {
				}));
		return resposta == null ? null : resposta.data();
	}

	/** POST /produtos — devolve o ID criado. */
	public Long criarProduto(Map<String, Object> corpo) {
		Resposta<IdBling> resposta = executar(() -> restClient.post()
				.uri("/produtos")
				.contentType(MediaType.APPLICATION_JSON)
				.body(corpo)
				.retrieve()
				.body(new ParameterizedTypeReference<Resposta<IdBling>>() {
				}));
		return resposta == null || resposta.data() == null ? null : resposta.data().id();
	}

	/** PATCH /produtos/{id} — devolve o ID alterado. */
	public Long alterarProduto(Long id, Map<String, Object> corpo) {
		Resposta<IdBling> resposta = executar(() -> restClient.patch()
				.uri("/produtos/{id}", id)
				.contentType(MediaType.APPLICATION_JSON)
				.body(corpo)
				.retrieve()
				.body(new ParameterizedTypeReference<Resposta<IdBling>>() {
				}));
		return resposta == null || resposta.data() == null ? null : resposta.data().id();
	}

	/** PATCH /produtos/{id}/situacoes — resposta 204 sem corpo. */
	public void alterarSituacao(Long id, String situacao) {
		executar(() -> restClient.patch()
				.uri("/produtos/{id}/situacoes", id)
				.contentType(MediaType.APPLICATION_JSON)
				.body(Map.of("situacao", situacao))
				.retrieve()
				.toBodilessEntity());
	}

	/** GET /estoques/saldos/{deposito}?idsProdutos[]=...&filtroSaldoEstoque=... */
	public List<BlingSaldo> buscarSaldos(Long depositoId, List<Long> idsProdutos, int filtroSaldoEstoque) {
		Resposta<List<BlingSaldo>> resposta = executar(() -> restClient.get()
				.uri(uri -> uri.path("/estoques/saldos/{deposito}")
						.queryParam("idsProdutos[]", idsProdutos.toArray())
						.queryParam("filtroSaldoEstoque", filtroSaldoEstoque)
						.build(depositoId))
				.retrieve()
				.body(new ParameterizedTypeReference<Resposta<List<BlingSaldo>>>() {
				}));
		return resposta == null || resposta.data() == null ? List.of() : resposta.data();
	}

	/** POST /estoques — entrada (E), saída (S) ou balanço (B). */
	public BlingLancamento lancarEstoque(Long produtoId, Long depositoId, String operacao, Integer quantidade,
			String observacoes) {
		Map<String, Object> corpo = new LinkedHashMap<>();
		corpo.put("produto", Map.of("id", produtoId));
		corpo.put("deposito", Map.of("id", depositoId));
		corpo.put("operacao", operacao);
		corpo.put("quantidade", quantidade);
		if (observacoes != null && !observacoes.isBlank()) {
			corpo.put("observacoes", observacoes);
		}
		Resposta<BlingLancamento> resposta = executar(() -> restClient.post()
				.uri("/estoques")
				.contentType(MediaType.APPLICATION_JSON)
				.body(corpo)
				.retrieve()
				.body(new ParameterizedTypeReference<Resposta<BlingLancamento>>() {
				}));
		return resposta == null ? null : resposta.data();
	}

	private <T> T executar(java.util.function.Supplier<T> chamada) {
		try {
			return chamada.get();
		}
		catch (RestClientResponseException excecao) {
			throw traduzir(excecao);
		}
		catch (ResourceAccessException excecao) {
			throw traduzirFalhaDeRede(excecao);
		}
		catch (RestClientException excecao) {
			throw new BlingException(BlingException.Tipo.ERRO, MENSAGEM_AUTENTICACAO);
		}
	}

	private BlingException traduzirFalhaDeRede(ResourceAccessException excecao) {
		if (foiEnviadoSemConfirmacao(excecao)) {
			return new BlingException(BlingException.Tipo.SEM_CONFIRMACAO, MENSAGEM_SEM_CONFIRMACAO);
		}
		return new BlingException(BlingException.Tipo.INDISPONIVEL, MENSAGEM_INDISPONIVEL);
	}

	// Tempo de leitura esgotado depois do envio: o Bling pode ter aplicado o pedido.
	// Tempo de conexao esgotado (HttpConnectTimeoutException herda de HttpTimeoutException) nao chegou a enviar.
	private boolean foiEnviadoSemConfirmacao(Throwable causa) {
		if (causa == null || causa instanceof HttpConnectTimeoutException) {
			return false;
		}
		if (causa instanceof HttpTimeoutException) {
			return true;
		}
		return foiEnviadoSemConfirmacao(causa.getCause());
	}

	private BlingException traduzir(RestClientResponseException excecao) {
		int status = excecao.getStatusCode().value();
		JsonNode erro = lerErro(excecao.getResponseBodyAsString());
		return switch (status) {
			case 400 -> new BlingException(BlingException.Tipo.VALIDACAO, MENSAGEM_VALIDACAO, campos(erro));
			case 401, 403 -> new BlingException(BlingException.Tipo.AUTENTICACAO, MENSAGEM_AUTENTICACAO);
			case 404 -> new BlingException(BlingException.Tipo.NAO_ENCONTRADO,
					mensagem(erro, MENSAGEM_NAO_ENCONTRADO));
			case 429 -> new BlingException(BlingException.Tipo.COTA, MENSAGEM_COTA);
			default -> new BlingException(BlingException.Tipo.ERRO, MENSAGEM_AUTENTICACAO);
		};
	}

	private JsonNode lerErro(String corpo) {
		if (corpo == null || corpo.isBlank()) {
			return null;
		}
		try {
			return jsonMapper.readTree(corpo);
		}
		catch (RuntimeException excecao) {
			return null;
		}
	}

	private List<Campo> campos(JsonNode raiz) {
		if (raiz == null) {
			return List.of();
		}
		JsonNode fields = raiz.path("error").path("fields");
		if (!fields.isArray()) {
			return List.of();
		}
		List<Campo> campos = new ArrayList<>();
		for (JsonNode field : fields.values()) {
			String elemento = texto(field.path("element"));
			String mensagem = texto(field.path("msg"));
			if (elemento != null || mensagem != null) {
				campos.add(new Campo(elemento, mensagem));
			}
		}
		return campos;
	}

	private String mensagem(JsonNode raiz, String padrao) {
		if (raiz == null) {
			return padrao;
		}
		String mensagem = texto(raiz.path("error").path("message"));
		return mensagem == null ? padrao : mensagem;
	}

	private String texto(JsonNode no) {
		if (no == null || no.isMissingNode() || no.isNull()) {
			return null;
		}
		String texto = no.asString(null);
		return texto == null || texto.isBlank() ? null : texto;
	}

	record Resposta<T>(T data) {
	}

	record IdBling(Long id) {
	}

}
