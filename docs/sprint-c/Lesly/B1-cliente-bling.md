# B1 — Cliente do Bling e Adapter

**Cards:** #92, #96, #88 · **Responsável:** Lesly  
**Contrato:** [B1, A.1 e Apêndice B](../../PLANO-V1-BLING.md#exercício-b1--cliente-do-bling)  
**Entrega para:** B2, B4–B8 e Mauro (I1)

Um único ponto do back conversa com o Bling: monta as requisições, envia o token, lê o envelope `data` e traduz os erros do Bling para o formato do Portal (A.1). Esse ponto é o **Adapter** do projeto: o resto do back fala só a língua do Portal. Leitura de apoio: [Adapter](https://refactoring.guru/pt-br/design-patterns/adapter).

## Posso começar quando

Alexandre anunciar a [base comum](../Alexandre/00-base-comum.md). B1 independe de B0 e B3; se B0 ainda não entrou, use as propriedades de R1 do B0 localmente.

## Posso concluir quando

O cliente cobre as chamadas do Apêndice B, os erros viram a resposta certa de A.1, `GET /bling/status` responde conforme a validação do plano e os testes com `MockRestServiceServer` e `@WebMvcTest` passam.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B1 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Lesly/B1-cliente-bling.md. Vou fazer o exercício B1."* |
| Enunciado guiado | *"Enunciado do exercício B1."* |
| Enunciado de um passo | *"Enunciado guiado do passo 4 do B1."* |
| Dica | *"Dica para o passo 5 do B1, sem mostrar a resposta."* |
| Travei | *"Travei no passo 6 do B1. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B1."* |

## Arquivos

Base: `backend/backend/blox/src/`.

| Ação | Arquivo |
|---|---|
| Criar | `main/java/com/portalblox/bling/BlingProperties.java` |
| Criar | `main/java/com/portalblox/bling/BlingClient.java` |
| Criar | `main/java/com/portalblox/bling/BlingProduto.java`, `BlingSaldo.java`, `BlingDeposito.java`, `BlingLancamento.java` (records) |
| Criar | `main/java/com/portalblox/bling/BlingException.java` |
| Criar | `main/java/com/portalblox/controller/BlingController.java` (`GET /bling/status`) |
| Modificar | `main/java/com/portalblox/exception/GlobalExceptionHandler.java` |
| Criar | `test/java/com/portalblox/bling/BlingClientTest.java` |
| Criar | `test/java/com/portalblox/controller/BlingControllerTest.java` |
| Não mexer | Services de produto e movimentação (B4–B6 usam o cliente depois) |

## Regras

**R1. Só o cliente conhece o Bling.** Controllers e services nunca leem `codigo`, `saldoFisicoTotal` ou o envelope `data`. O Portal fala em `Produto`, `sku` e `quantidade`.

**R2. Configuração.** `BlingProperties` com `@ConfigurationProperties("bling.api")`; um `RestClient` com a URL base, o cabeçalho `Authorization: Bearer <token>` e os dois tempos limite. O `RestClient` já vem no Spring.

**R3. Métodos do Apêndice B.** Listar, buscar, criar e alterar produto; alterar situação; listar depósitos; buscar saldos; lançar estoque. Os records espelham só os campos que o Portal usa.

**R4. Envelope.** O Bling responde dentro de `data`; nas rotas de saldo, `data` é uma lista, e no detalhe do produto, um objeto. O cliente desembrulha e devolve os records.

**R5. Tradução de erros (A.1).**

| O Bling respondeu | O Portal responde |
|---|---|
| 400 com `fields` | 400 "Confira os campos destacados.", com `fields[].element` virando `erros[].campo` |
| 401 ou 403 | 502 "A integração com o Bling não está configurada corretamente." |
| 404 | 404 do recurso (quem chamou decide a mensagem) |
| 429 | 429 "O Bling atingiu o limite de requisições. Tente de novo em alguns segundos." |
| Conexão recusada ou tempo esgotado | 503 "Não foi possível falar com o Bling. Tente de novo." |
| Outro erro | 502 |

**R6. `GET /bling/status`.** Chama `GET /depositos?situacao=1` e responde se a conexão funciona. O depósito padrão entra em B2.

## Passo a passo

**1. Propriedades e `RestClient` (R2).** Crie `BlingProperties` e o `RestClient` configurado.

**2. Records (R3, R4).** Modele os records a partir das respostas reais. Exemplo do saldo e da diferença para o Portal:

```json
{ "bling": { "data": [ { "produto": { "id": 6423817762, "codigo": "000402" }, "saldoFisicoTotal": 2, "saldoVirtualTotal": 2 } ] },
  "portal": { "id": 6423817762, "sku": "000402", "quantidade": 2 } }
```

**3. Métodos do cliente (R3).** Um método por chamada do Apêndice B. Confira os parâmetros contra o mock:

```json
curl.exe -H "Authorization: Bearer bling-test-token" http://localhost:3002/Api/v3/depositos
```

```json
{ "data": [ { "id": 1, "descricao": "Depósito Geral", "situacao": 1, "padrao": true, "desconsiderarSaldo": false },
            { "id": 2, "descricao": "Depósito Loja 2", "situacao": 1, "padrao": false, "desconsiderarSaldo": false } ] }
```

**4. `BlingException` e tradução (R5).** O cliente transforma cada erro do Bling numa `BlingException` com o tipo certo; o `GlobalExceptionHandler` converte em A.1. Envelope de erro do Bling e o que o Portal devolve:

```json
{ "bling": { "error": { "type": "VALIDATION_ERROR", "message": "Valor inválido para codigo", "description": "...",
             "fields": [ { "code": 400, "msg": "Código já usado", "element": "codigo" } ] } },
  "portal": { "status": 400, "mensagem": "Confira os campos destacados.", "erros": [ { "campo": "codigo", "mensagem": "Código já usado" } ] } }
```

**5. `GET /bling/status` (R6).**

```json
{ "requisicao": "GET /bling/status", "resposta": { "conectado": true } }
```

**6. Testes.** Em `BlingClientTest`, ligue o `MockRestServiceServer` ao `RestClient.Builder` (sem rede de verdade):

| Caso | Confira |
|---|---|
| Qualquer chamada | Cabeçalho `Authorization: Bearer bling-test-token` |
| 200 com `data` | O record vem preenchido |
| 400 com `fields` | `BlingException` de campo, com `codigo` no campo |
| 401 | `BlingException` de autenticação |
| 404 | `BlingException` de recurso inexistente |
| 429 | `BlingException` de cota |
| Conexão recusada | `BlingException` de indisponibilidade |

Em `BlingControllerTest` (`@WebMvcTest`), simule o cliente e confira o JSON de A.1 para 429, 502 e 503.

**7. Conferência com o mock.**

```json
cd mock-bling-api
npm start
```

| Situação | `GET /bling/status` |
|---|---|
| Mock no ar | 200, `conectado: true` |
| Token errado (`BLING_API_TOKEN=errado`) | 502 |
| Mock parado | 503 |
| Mock com `BLING_MOCK_QUOTA=second` | 429 desde a primeira chamada (o mock injeta a falha, não conta chamadas) |

**Se travar:**
- `RestClient.Builder` é um builder pronto do Spring; não crie um Builder próprio.
- Falha de conexão chega como `ResourceAccessException`, não como resposta HTTP: trate separado.

## Alternativa simples

Um cliente concreto com métodos explícitos e um mapper direto passam no teste. Não use Feign nem MapStruct; para biblioteca nova, siga a [regra de dependências](../README.md#regra-comum-de-cada-guia).
