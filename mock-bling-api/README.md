# Mock da API do Bling v3: Produtos, Depósitos e Estoques

Serviço local que simula as **nove operações da tag `Produtos`**, as **quatro de `Depósitos`** e as **quatro de `Estoques`** do Bling v3 para o Portal Óttimos. O mock segue a especificação oficial à risca: para usar o Bling real, o backend implementa o OAuth2 e troca a URL base; nenhuma rota precisa mudar.

- Base padrão: `http://127.0.0.1:3002/Api/v3`
- Token de teste: `bling-test-token`
- Persistência: `db.json` (criado a partir de `db.seed.json`)
- Contratos de referência: [`../tests/contract/bling-produtos/`](../tests/contract/bling-produtos/) e [`../tests/contract/bling-estoques/`](../tests/contract/bling-estoques/)
- Manual completo: [`../docs/mock-bling-api.md`](../docs/mock-bling-api.md)

> Escopo da V1: apenas **produtos simples** (`tipo: "P"` + `formato: "S"`). Sem variações, composições, serviços ou integrações fiscais.

---

## Tecnologias

| Tecnologia | Versão | Papel |
| --- | --- | --- |
| Node.js | >= 20 | Runtime. O pacote é ESM puro (`"type": "module"`), sem build e sem transpilação. |
| Express | ^5.1.0 | Servidor HTTP, parser JSON, montagem de rotas e tratador central de erros. |
| JSON Server | 0.17.4 | Usado **somente** como engine de leitura/gravação do arquivo JSON. O roteador CRUD genérico e a rota `/db` não são montados. |
| `node:test` | nativo | Suíte de testes, sem dependências de framework. |
| `fetch` | nativo | Cliente HTTP usado pelos testes de integração. |

Não há banco de dados, ORM ou dependência do Portal. O único estado é um arquivo JSON local. No Docker, o mock é o serviço `bling-mock` do compose da raiz (ver "Rodar no Docker").

## Requisitos

- Node.js 20 ou superior (`node --version`).
- Porta `3002` livre, ou outra definida por `BLING_MOCK_PORT`.

## Como rodar

```powershell
cd technical-repository/mock-bling-api
npm ci        # só na primeira vez
npm start
```

O processo imprime uma linha JSON com a porta efetiva, o caminho da base e se ela foi criada agora:

```json
{"event":"listening","host":"127.0.0.1","port":3002,"dbPath":"...\\db.json","dbCreated":true}
```

Verificação rápida:

```powershell
curl.exe http://127.0.0.1:3002/health
curl.exe -H "Authorization: Bearer bling-test-token" "http://127.0.0.1:3002/Api/v3/produtos?limite=2"
```

### Scripts

| Script | O que faz |
| --- | --- |
| `npm start` | Sobe o servidor com a configuração do ambiente. |
| `npm run reset` | Copia `db.seed.json` sobre a base configurada. **Exige o servidor parado.** |
| `npm test` | Roda os 67 testes de integração e unitários. |

### Configuração

Todas as variáveis são opcionais; os padrões servem para uso local.

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `BLING_MOCK_PORT` | `3002` | Porta HTTP. `0` escolhe uma porta livre (usado nos testes). |
| `BLING_MOCK_HOST` | `127.0.0.1` | Interface de escuta. |
| `BLING_MOCK_DB_PATH` | `db.json` do pacote | Caminho da base persistente. |
| `BLING_MOCK_TOKEN` | `bling-test-token` | Bearer fixo aceito. Não é emitido nem renovado. |
| `BLING_MOCK_DENIED_OPERATIONS` | vazio | Operações que respondem `403`, separadas por vírgula. |
| `BLING_MOCK_QUOTA` | `off` | `off`, `second` ou `day` para simular `429`. |

Operações que podem ser negadas: `GET /produtos/{idProduto}`, `POST /produtos`, `PUT /produtos/{idProduto}`, `PATCH /produtos/{idProduto}` — apenas as que declaram `403` no contrato.

```powershell
$env:BLING_MOCK_PORT = '3010'
$env:BLING_MOCK_DB_PATH = "$env:TEMP\bling-mock\db.json"
npm start
```

### Rodar no Docker

Na raiz do repositório, `docker compose up --build bling-mock` sobe só o mock (ou `docker compose up --build` para o stack inteiro). O container escuta em `0.0.0.0:3002`, guarda a base no volume `bling-data` e aceita o token de `BLING_API_TOKEN` (padrão `bling-test-token`). Na rede do compose, o backend usa `http://bling-mock:3002/Api/v3`; a porta 3002 fica publicada no host só para depuração.

Para voltar ao seed: `docker compose down -v` apaga os volumes do banco e do mock juntos. Para zerar só o mock, pare o serviço e remova o volume `bling-data`.

---

## Endpoints

Tudo sob `/Api/v3` exige `Authorization: Bearer <token>`. `/health` fica fora do prefixo e não exige token.

| # | Método | Rota | Sucesso | Entrada |
| --- | --- | --- | --- | --- |
| 1 | `GET` | `/produtos` | `200` `{ data: [...] }` | Query: filtros e paginação |
| 2 | `POST` | `/produtos` | `201` `{ data: { id } }` | Corpo JSON |
| 3 | `DELETE` | `/produtos` | `204` ou `200` `{ data: { alertas } }` | Query `idsProdutos[]` |
| 4 | `POST` | `/produtos/situacoes` | `204` ou `200` `{ data: { alertas } }` | Corpo: `idsProdutos`, `situacao` |
| 5 | `GET` | `/produtos/{idProduto}` | `200` `{ data: {...} }` | — |
| 6 | `PUT` | `/produtos/{idProduto}` | `200` `{ data: { id } }` | Corpo completo |
| 7 | `PATCH` | `/produtos/{idProduto}` | `200` `{ data: { id } }` | Corpo parcial |
| 8 | `DELETE` | `/produtos/{idProduto}` | `204` | — |
| 9 | `PATCH` | `/produtos/{idProduto}/situacoes` | `204` | Corpo: `situacao` |
| 10 | `GET` | `/depositos` | `200` `{ data: [...] }` | Query: `pagina`, `limite`, `descricao`, `situacao` (padrão `1`) |
| 11 | `POST` | `/depositos` | `201` `{ data: { id } }` | Corpo: `descricao`, `situacao`, `padrao`, `desconsiderarSaldo` |
| 12 | `GET` | `/depositos/{idDeposito}` | `200` `{ data: {...} }` | — |
| 13 | `PUT` | `/depositos/{idDeposito}` | `200` `{ id, alertas }` (sem `data`, como declara a especificação) | Corpo completo |
| 14 | `GET` | `/estoques/saldos` | `200` `{ data: [...] }`, com `depositos` em cada item | Query: `idsProdutos[]` (obrigatório), `codigos[]`, `filtroSaldoEstoque` |
| 15 | `GET` | `/estoques/saldos/{idDeposito}` | `200` `{ data: [...] }` | Os mesmos |
| 16 | `POST` | `/estoques` | `201` `{ data: { id } }` | Corpo: `produto.id`, `deposito.id`, `operacao` (`E`, `S`, `B`), `quantidade`; opcionais `preco`, `custo`, `observacoes` |
| 17 | `PUT` | `/estoques/{idEstoque}` | `204` | Corpo: `preco`, `precoCusto`, `observacoes` |

Extra: `GET /health` → `200 { "status": "ok" }`.

### Parâmetros de listagem

| Parâmetro | Padrão | Valores |
| --- | --- | --- |
| `pagina` | `1` | Inteiro >= 1 |
| `limite` | `100` | Inteiro >= 1 |
| `criterio` | `1` | `1` incluídos, `2` ativos, `3` inativos, `4` excluídos, `5` todos |
| `tipo` | `T` | `PS` (produto simples), `P`, `T` |
| `filtroSaldoEstoque` | `1` | `0` zero, `1` positivo, `2` negativo |
| `filtroSaldoEstoqueDeposito` | — | ID do depósito |
| `idsProdutos[]`, `codigos[]`, `gtins[]` | — | Repita a chave para vários valores |
| `nome`, `idCategoria`, `idLoja`, `idComponente` | — | Filtros de vínculo |
| `dataInclusaoInicial/Final`, `dataAlteracaoInicial/Final` | — | `AAAA-MM-DD HH:mm:ss`, janela de até 1 ano |

Arrays usam colchetes na chave (`codigos[]`). Os filtros são combinados com **E** e aplicados antes da paginação.

### Autenticação e erros

| Situação | Status | `error.type` |
| --- | --- | --- |
| Cabeçalho ausente ou malformado | `401` | `invalid_request` |
| Token divergente | `401` | `invalid_token` |
| Operação negada por configuração | `403` | `insufficient_scope` |
| Campo obrigatório ausente | `400` | `MISSING_REQUIRED_FIELD_ERROR` |
| Valor inválido | `400` | `VALIDATION_ERROR` |
| Produto, depósito ou lançamento inexistente na rota | `404` | `RESOURCE_NOT_FOUND` |
| Produto ou depósito inexistente no corpo de `POST /estoques` | `400` | `VALIDATION_ERROR` (a operação só declara 201 e 400) |
| `PUT /estoques/{idEstoque}` sem campos | `400` | `EMPTY_REQUEST_BODY` |
| Cota simulada ativa | `429` | `TOO_MANY_REQUESTS` |

Envelope único:

```json
{
  "error": {
    "type": "invalid_token",
    "message": "Token inválido",
    "description": "O token informado não corresponde ao token de teste configurado."
  }
}
```

---

## Estrutura

```text
mock-bling-api/
├── db.seed.json              # carga inicial: 13 produtos, 2 depósitos, lançamentos vazios
├── Dockerfile                # imagem do serviço bling-mock do compose
├── db.json                   # estado persistido (gerado, ignorado pelo Git)
├── package.json              # scripts e dependências do pacote
├── scripts/
│   └── reset-db.mjs          # restaura a base a partir do seed
├── src/
│   ├── server.mjs            # entrada: config, store, app, listen, shutdown
│   ├── app.mjs               # montagem Express, /health, auth, 404, erros
│   ├── config.mjs            # leitura e validação do ambiente
│   ├── db/
│   │   ├── json-store.mjs    # adaptador sobre o JSON Server
│   │   └── seed.mjs          # carrega e valida db.seed.json
│   ├── http/
│   │   ├── auth.mjs          # middleware Bearer
│   │   ├── errors.mjs        # envelope público de erro
│   │   └── guard.mjs         # 403 por operação e 429 de cota
│   ├── routes/
│   │   ├── health.mjs        # GET /health
│   │   ├── handle.mjs        # leva exceções ao tratador central
│   │   ├── produtos.mjs      # as 9 rotas, validação de entrada e status
│   │   ├── depositos.mjs     # as 4 rotas de depósitos
│   │   └── estoques.mjs      # as 4 rotas de estoques
│   └── domain/
│       ├── dates.mjs         # datas do Bling em UTC
│       ├── errors.mjs        # ApiProblem + fábricas de erro
│       ├── depositos/
│       │   └── service.mjs   # listagem, cadastro, alteração e depósito padrão
│       ├── estoques/
│       │   └── service.mjs   # saldos e lançamentos E, S e B
│       └── produtos/
│           ├── service.mjs   # regras de negócio e lotes
│           ├── filters.mjs   # query, filtros e paginação
│           ├── validation.mjs# normalização e merge de campos
│           └── projections.mjs# DTO de resumo e de detalhe
├── test/                     # 67 testes (node:test)
└── test-support/             # sobe o mock em processo separado
```

## Arquitetura

Fluxo de uma requisição:

```text
cliente HTTP
   │
   ▼
app.mjs ................ parser JSON, /health, auth Bearer, 404, tratador de erros
   │
   ▼
routes/produtos.mjs .... valida query/corpo, escolhe o status, chama o serviço
   │
   ▼
domain/produtos ........ service (regras) + filters + validation + projections
   │
   ▼
db/json-store.mjs ...... leitura isolada e gravação única via JSON Server
   │
   ▼
db.json ................ estado persistido (nasce de db.seed.json)
```

Camadas e responsabilidades:

- **`server.mjs`** — composição e ciclo de vida. Não contém regra de negócio. O log `listening` é JSON para os testes descobrirem a porta efêmera.
- **`app.mjs`** — pipeline HTTP: `express.json` (limite de 1 MB), health, autenticação em `/Api/v3`, rotas e conversão de `ApiProblem` no envelope público. Qualquer rota desconhecida vira `404` com o mesmo envelope.
- **`routes/`** — camada fina: traduz HTTP para chamadas de serviço e define status (`201`, `204`, `200`). Valida o formato da entrada (IDs, situação, corpo objeto) antes de qualquer gravação.
- **`domain/produtos/`** — regras puras, sem conhecer Express: filtros, validação/normalização, projeções de leitura e operações de escrita. Não importa nada de `http/`.
- **`db/`** — adaptador de persistência. `state()` e `collection()` devolvem cópias (`structuredClone`), então quem lê não altera o estado por acidente. `replaceState()` grava o arquivo **uma única vez** por operação e incrementa um contador de gravações.
- **`http/`** — preocupações transversais: autenticação, guarda de escopo/cota e serialização de erro.

Decisões que valem conhecer:

1. **Erro centralizado.** O domínio lança `ApiProblem(status, details)`; só `app.mjs` decide como virar JSON. Nenhuma rota monta envelope de erro manualmente.
2. **Ordem de bloqueio:** autenticação → escopo (`403`) → cota (`429`) → execução. Uma falha de acesso nunca grava.
3. **Gravação única.** Cada operação lê o estado, calcula em memória e grava no máximo uma vez. Um lote com dez sucessos grava uma vez; um lote sem mudança não grava.
4. **Projeções separadas.** A lista usa `ProdutosDadosBaseDTO` (resumo) e o detalhe usa `ProdutosDadosDTO`. Metadados internos (`_local`) nunca são expostos.
5. **Exclusão lógica.** Excluir marca `_local.excluido = true` e atualiza `dataAlteracao`. Não há remoção física, o que permite `criterio=4` e `criterio=5`.
6. **Datas em UTC.** `dataInclusao`/`dataAlteracao` usam `AAAA-MM-DD HH:mm:ss` em UTC, independente do fuso da máquina.
7. **JSON Server sem CRUD.** Ele é usado como engine de arquivo; nenhuma rota genérica é montada, então a superfície HTTP é exatamente a do contrato.

### Modelo de dados

Campos graváveis validados: `nome`, `codigo`, `gtin`, `gtinEmbalagem`, `marca`, `unidade`, descrições, `linkExterno`, `observacoes`, preços e pesos, `volumes`, `itensPorCaixa`, `tipo`, `formato`, `situacao`, `tipoProducao`, `condicao`, `actionEstoque`, `freteGratis`, `artigoPerigoso`, `dataValidade`, `categoria`, `estoque`, `dimensoes`, `fornecedor`, `tributacao`, `midia`, `linhaProduto`, `estrutura`, `camposCustomizados`. Campos desconhecidos são ignorados; `duns` é descartado.

Estado interno, invisível na API:

```json
{
  "id": 6423817751,
  "nome": "Broca Aço Rápido 3 mm",
  "tipo": "P",
  "formato": "S",
  "situacao": "A",
  "dataInclusao": "2025-01-15 10:00:00",
  "dataAlteracao": "2025-02-01 09:00:00",
  "_local": {
    "excluido": false,
    "lojas": [1],
    "saldos": { "1": 5, "2": 0 }
  }
}
```

- `_local.saldos` guarda o saldo por depósito, indexado pelo id da coleção `depositos`; `saldoVirtualTotal` é a soma. `POST /estoques` altera esse saldo.
- A coleção `depositos` tem os depósitos da conta, com exatamente um `padrao: true` no seed. A coleção `estoques` guarda cada lançamento, com o saldo anterior e o posterior em `_local`.
- `_local.lojas` alimenta o filtro `idLoja`.
- `_local.excluido` é a exclusão lógica.
- `PUT` substitui o registro (campo omitido deixa de existir); `PATCH` faz merge profundo, preservando o que não foi enviado.
- IDs novos são `maior ID + 1`, com validação de inteiro seguro (IDs do Bling podem passar de 32 bits).

## Regras da V1

- Somente `tipo: "P"` e `formato: "S"`. `tipo: "S"`/`"N"` e formatos `V`/`E` são rejeitados com `400` explícito.
- `situacao` no cadastro aceita `A` ou `I`; `E` só via rota de situações.
- `duns` é ignorado na escrita e o detalhe devolve `duns: []` (conta sem Checkin de Recebimentos).
- Omitir `filtroSaldoEstoque` equivale a `1` (saldo positivo), conforme o `default` do snapshot.
- Produto recém-criado nasce com saldo zero: aparece com `filtroSaldoEstoque=0`, não na busca padrão.
- Lotes: `204` quando todos os IDs existem; `200` com `data.alertas` em sucesso parcial; `400` para entrada inválida, sem mutação.
- Exclusão em lote lê `idsProdutos[]` da **query**; situação em lote lê `idsProdutos` do **corpo**.
- **Saldos:** `filtroSaldoEstoque` também tem padrão `1` (positivo). Para ler o saldo de qualquer produto, consulte com `1` e com `2` e trate como 0 o que não vier. Produto inexistente ou excluído não aparece. Sem reservas, `saldoVirtualTotal` é igual a `saldoFisicoTotal`, e `saldoMultiempresa` não aparece.
- **Lançamentos:** `E` soma, `S` subtrai (o saldo pode ficar negativo) e `B` define o saldo. A quantidade é maior que zero em `E` e `S` e maior ou igual a zero em `B`. Depósito inativo é recusado.
- **Depósitos:** marcar um depósito como padrão desmarca o anterior. Até 100 depósitos podem ser criados.
- **Fornecedor:** 11 produtos do seed têm `fornecedor` no formato `ProdutoFornecedorDTO`; ele aparece só no detalhe.

## Testes

```powershell
npm test
```

Os testes sobem o mock em **processo separado**, com base temporária (`os.tmpdir()`) e porta efêmera (`BLING_MOCK_PORT=0`), e não tocam no `db.json` de uso manual.

| Arquivo | Testes | Cobre |
| --- | --- | --- |
| `test/leitura.test.mjs` | 16 | Filtros, paginação, datas, saldo e projeções |
| `test/auth.test.mjs` | 6 | Bearer ausente, malformado, inválido e escopo |
| `test/escrita.test.mjs` | 6 | `POST`, `PUT`, `PATCH`, validação e `duns` |
| `test/config.test.mjs` | 5 | Variáveis de ambiente e padrões |
| `test/quota.test.mjs` | 4 | `429` por segundo e por dia |
| `test/seed.test.mjs` | 4 | Carga, validação e reset da base |
| `test/server.test.mjs` | 4 | Início, `/health`, 404 e shutdown |
| `test/situacoes-lotes.test.mjs` | 4 | Situações e exclusões em lote |
| `test/estoques.test.mjs` | 10 | Saldos, filtro de saldo, lançamentos E, S e B, alteração, persistência e cota |
| `test/depositos.test.mjs` | 7 | Listagem, filtros, detalhe, cadastro, alteração, depósito padrão, token e cota |
| `test/fornecedor.test.mjs` | 1 | Fornecedor no detalhe e fora da listagem |

A conformidade com a especificação oficial de Depósitos e Estoques fica em [`../tests/contract/bling-estoques/`](../tests/contract/bling-estoques/): a suíte chama cada operação e valida o status e o corpo contra os schemas do recorte.

## Exemplos

```powershell
# cadastrar
curl.exe -X POST -H "Authorization: Bearer bling-test-token" -H "Content-Type: application/json" `
  -d '{\"nome\":\"Broca 10 mm\",\"codigo\":\"000999\",\"tipo\":\"P\",\"formato\":\"S\",\"situacao\":\"A\",\"preco\":29.9}' `
  http://127.0.0.1:3002/Api/v3/produtos

# listar produtos simples com saldo zero
curl.exe -H "Authorization: Bearer bling-test-token" `
  "http://127.0.0.1:3002/Api/v3/produtos?tipo=PS&filtroSaldoEstoque=0&limite=10"

# lançar uma entrada de 5 unidades no depósito padrão
curl.exe -X POST -H "Authorization: Bearer bling-test-token" -H "Content-Type: application/json" `
  -d '{\"produto\":{\"id\":6423817762},\"deposito\":{\"id\":1},\"operacao\":\"E\",\"quantidade\":5}' `
  http://127.0.0.1:3002/Api/v3/estoques

# saldo negativo no depósito padrão
curl.exe -H "Authorization: Bearer bling-test-token" `
  "http://127.0.0.1:3002/Api/v3/estoques/saldos/1?idsProdutos[]=6423817753&filtroSaldoEstoque=2"

# excluir em lote (IDs na query)
curl.exe -X DELETE -H "Authorization: Bearer bling-test-token" `
  "http://127.0.0.1:3002/Api/v3/produtos?idsProdutos[]=6423817751&idsProdutos[]=6423817752"
```

```js
import axios from 'axios';

const api = axios.create({
  baseURL: 'http://127.0.0.1:3002/Api/v3',
  headers: { Authorization: 'Bearer bling-test-token' },
});

const { data } = await api.post('/produtos', {
  nome: 'Broca para Concreto 12 mm',
  codigo: '000930',
  tipo: 'P',
  formato: 'S',
  situacao: 'A',
  preco: 59.9,
});

await api.patch(`/produtos/${data.data.id}`, { preco: 64.9 });
```

Mais exemplos, tabela de cota e detalhes de `duns` e sucesso parcial: [`../docs/mock-bling-api.md`](../docs/mock-bling-api.md).

## Limitações e pendências

- Omissão de `filtroSaldoEstoque` tratada como `1` — decisão baseada no snapshot, pendente de homologação em conta real.
- `PUT`/`PATCH` com ID inexistente respondem `400` (hipótese local; o snapshot lista `400` sem associar a causa).
- Detalhe de produto excluído responde `404` e o resumo preserva a última situação `A`/`I` (convenções locais).
- Sem variações, composições, serviços, fiscais, reservas de estoque, lotes ou multiempresa; sem upload de mídia.
- `POST /estoques` com produto ou depósito inexistente responde `400 VALIDATION_ERROR` (hipótese local: a operação só declara 201 e 400). Depósito inativo também é recusado com 400.
- Saída que deixa o saldo negativo é aceita (hipótese local: no Bling, isso depende da configuração da conta).
- Depósitos com `desconsiderarSaldo: true` não entram no total de `GET /estoques/saldos` (hipótese local). A listagem de produtos continua somando todos os depósitos.
- A especificação não define listagem de lançamentos, então o mock não expõe uma.
- Uma base `db.json` criada antes das rotas de estoque não tem as coleções `depositos` e `estoques`: rode `npm run reset` com o servidor parado, ou recrie o volume no Docker.
- `db.json` é estado de uso manual e não deve ser editado com o servidor rodando: o JSON Server mantém o estado em memória e a próxima gravação sobrescreve alterações externas.

## Problemas comuns

| Sintoma | Causa provável | Solução |
| --- | --- | --- |
| `EADDRINUSE` | Porta 3002 ocupada | Defina `BLING_MOCK_PORT` ou encerre o processo antigo. |
| `401 invalid_request` | Sem `Authorization` | Envie `Bearer <token>`. |
| `401 invalid_token` | Token diferente do configurado | Use `bling-test-token` ou o valor de `BLING_MOCK_TOKEN`. |
| Lista vazia após cadastrar | Produto novo tem saldo zero | Use `filtroSaldoEstoque=0`. |
| Alterações externas sumiram | `db.json` editado com o servidor rodando | Pare o processo, rode `npm run reset` e reinicie. |
