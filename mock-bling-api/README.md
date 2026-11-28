# Mock da API de Produtos do Bling v3

Serviço local que simula as **nove operações da tag `Produtos`** do Bling v3 para o Portal Óttimos. O Portal troca apenas a URL base e as credenciais; nenhuma rota do backend ou do frontend precisa mudar.

- Base padrão: `http://127.0.0.1:3002/Api/v3`
- Token de teste: `bling-test-token`
- Persistência: `db.json` (criado a partir de `db.seed.json`)
- Contrato de referência: [`../tests/contract/bling-produtos/`](../tests/contract/bling-produtos/)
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

Não há banco de dados, Docker, ORM ou dependência do Portal. O único estado é um arquivo JSON local.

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
| `npm test` | Roda os 49 testes de integração e unitários. |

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
| Produto inexistente | `404` | `RESOURCE_NOT_FOUND` |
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
├── db.seed.json              # carga inicial de ferragens (13 produtos)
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
│   │   └── produtos.mjs      # as 9 rotas, validação de entrada e status
│   └── domain/
│       ├── dates.mjs         # datas do Bling em UTC
│       ├── errors.mjs        # ApiProblem + fábricas de erro
│       └── produtos/
│           ├── service.mjs   # regras de negócio e lotes
│           ├── filters.mjs   # query, filtros e paginação
│           ├── validation.mjs# normalização e merge de campos
│           └── projections.mjs# DTO de resumo e de detalhe
├── test/                     # 49 testes (node:test)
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

- `_local.saldos` guarda o saldo por depósito; `saldoVirtualTotal` é a soma.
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

## Exemplos

```powershell
# cadastrar
curl.exe -X POST -H "Authorization: Bearer bling-test-token" -H "Content-Type: application/json" `
  -d '{\"nome\":\"Broca 10 mm\",\"codigo\":\"000999\",\"tipo\":\"P\",\"formato\":\"S\",\"situacao\":\"A\",\"preco\":29.9}' `
  http://127.0.0.1:3002/Api/v3/produtos

# listar produtos simples com saldo zero
curl.exe -H "Authorization: Bearer bling-test-token" `
  "http://127.0.0.1:3002/Api/v3/produtos?tipo=PS&filtroSaldoEstoque=0&limite=10"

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
- Sem variações, composições, serviços, fiscais ou estoque real; sem upload de mídia.
- `db.json` é estado de uso manual e não deve ser editado com o servidor rodando: o JSON Server mantém o estado em memória e a próxima gravação sobrescreve alterações externas.

## Problemas comuns

| Sintoma | Causa provável | Solução |
| --- | --- | --- |
| `EADDRINUSE` | Porta 3002 ocupada | Defina `BLING_MOCK_PORT` ou encerre o processo antigo. |
| `401 invalid_request` | Sem `Authorization` | Envie `Bearer <token>`. |
| `401 invalid_token` | Token diferente do configurado | Use `bling-test-token` ou o valor de `BLING_MOCK_TOKEN`. |
| Lista vazia após cadastrar | Produto novo tem saldo zero | Use `filtroSaldoEstoque=0`. |
| Alterações externas sumiram | `db.json` editado com o servidor rodando | Pare o processo, rode `npm run reset` e reinicie. |
