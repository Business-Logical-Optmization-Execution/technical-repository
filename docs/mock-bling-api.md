# Mock local da API de Produtos do Bling v3

Serviço isolado que simula as nove operações da tag `Produtos` do Bling v3 para o
Portal Óttimos. O Portal troca apenas a URL base e as credenciais; nenhuma rota do
backend ou do frontend do Portal precisa mudar.

- Pacote: `technical-repository/mock-bling-api/`
- Base padrão: `http://127.0.0.1:3002/Api/v3`
- Persistência: `db.json` (JSON Server 0.17.4)
- Contrato de referência: `technical-repository/tests/contract/bling-produtos/`

## Requisitos

- Node.js 20 ou superior.
- Nenhuma dependência do Portal, do frontend ou da suíte de contrato. O pacote tem
  `package.json` e `package-lock.json` próprios.

## Instalação

No diretório do mock:

```powershell
cd technical-repository/mock-bling-api
npm ci
```

## Início

```powershell
npm start
```

O processo imprime uma linha JSON com a porta efetiva, o caminho da base e se ela
foi criada nesta inicialização. A base padrão fica em
`technical-repository/mock-bling-api/db.json` e é criada a partir de
`db.seed.json` na primeira execução.

Verificação rápida:

```powershell
curl.exe http://127.0.0.1:3002/health
curl.exe -H "Authorization: Bearer bling-test-token" "http://127.0.0.1:3002/Api/v3/produtos?limite=2"
```

## Configuração

Todas as variáveis são opcionais; os padrões servem para uso local.

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `BLING_MOCK_PORT` | `3002` | Porta HTTP. `0` escolhe uma porta livre (usado nos testes). |
| `BLING_MOCK_HOST` | `127.0.0.1` | Interface de escuta. |
| `BLING_MOCK_DB_PATH` | `db.json` do pacote | Caminho absoluto ou relativo ao pacote para a base persistente. |
| `BLING_MOCK_TOKEN` | `bling-test-token` | Bearer fixo aceito pelo mock. Não é emitido nem renovado. |
| `BLING_MOCK_DENIED_OPERATIONS` | vazio | Operações que respondem `403 insufficient_scope`, separadas por vírgula. |
| `BLING_MOCK_QUOTA` | `off` | `off`, `second` ou `day` para simular a cota da conta com `429`. |

Exemplo com outra porta e uma base descartável:

```powershell
$env:BLING_MOCK_PORT = '3010'
$env:BLING_MOCK_DB_PATH = "$env:TEMP\bling-mock\db.json"
npm start
```

Para voltar aos padrões em uma sessão PowerShell, remova as variáveis
(`Remove-Item Env:BLING_MOCK_PORT`) ou abra um novo terminal.

## Autenticação

Envie `Authorization: Bearer <token>` em todas as rotas sob `/Api/v3`.

| Situação | Status | `error.type` |
| --- | --- | --- |
| Cabeçalho ausente | `401` | `invalid_request` |
| Cabeçalho malformado | `401` | `invalid_request` |
| Token diferente do configurado | `401` | `invalid_token` |
| Operação negada por configuração | `403` | `insufficient_scope` |

O corpo de erro segue o envelope do Bling:

```json
{
  "error": {
    "type": "invalid_token",
    "message": "Token inválido",
    "description": "O token informado não corresponde ao token de teste configurado."
  }
}
```

## Simulação de cota

A cota real do Bling é de 3 requisições por segundo e 120.000 por dia. O mock não
conta requisições: ao ativar um modo, toda chamada sob `/Api/v3` responde `429`
depois da autenticação e do escopo, antes de executar a operação.

```powershell
# modo por segundo: limit=3, period="second"
$env:BLING_MOCK_QUOTA = 'second'
npm start
curl.exe -i -H "Authorization: Bearer bling-test-token" -H "Content-Type: application/json" `
  -d '{"nome":"Broca","tipo":"P","formato":"S","situacao":"A"}' `
  http://127.0.0.1:3002/Api/v3/produtos
```

```json
{
  "error": {
    "type": "TOO_MANY_REQUESTS",
    "message": "Limite de requisições excedido",
    "description": "A conta simulada atingiu o limite de 3 requisições por second.",
    "limit": 3,
    "period": "second"
  }
}
```

Use `BLING_MOCK_QUOTA=day` para `limit: 120000` e `period: "day"`. Para voltar ao
normal, remova a variável e reinicie: a falha por cota não grava nada, então a
mesma escrita pode ser reenviada com sucesso.

## Base de dados e seed

- `db.seed.json` é a carga inicial de ferragens: IDs numéricos, SKU e GTIN com
  zeros iniciais, situações `A`/`I`, categorias, vínculos de loja e saldos em dois
  depósitos. Há produtos com saldo total positivo, zero e negativo, e produtos
  excluídos para exercitar `criterio=4` e `criterio=5`.
- Se a base configurada não existir, ela é criada com o seed.
- Se a base já existir, ela é preservada; o seed não é reaplicado.
- A restauração é explícita e exige o processo **parado**:

```powershell
# pare o processo (Ctrl+C) antes de executar
npm run reset
```

`npm run reset` copia o seed sobre `BLING_MOCK_DB_PATH` (ou sobre o `db.json`
padrão), criando os diretórios necessários. Para usar outra base:

```powershell
$env:BLING_MOCK_DB_PATH = "$env:TEMP\bling-mock\db.json"
npm run reset
```

Não edite `db.json` com o servidor em execução: o JSON Server mantém o estado em
memória e a próxima gravação sobrescreve alterações externas.

## Escopo da V1

- Somente produtos simples: `tipo: "P"` e `formato: "S"` no corpo; `tipo=PS` na
  listagem.
- A conta simulada não tem o módulo Checkin de Recebimentos: `duns` é descartado
  na escrita e o detalhe devolve `duns: []`.
- Sem variações, composições, serviços ou integrações fiscais/estoque reais.
- A lista usa o DTO de resumo; o detalhe usa o DTO completo.


## Exemplo com Axios (`tipo:"P"` + `formato:"S"` e busca `tipo=PS`)

```js
import axios from 'axios';

const api = axios.create({
  baseURL: 'http://127.0.0.1:3002/Api/v3',
  headers: { Authorization: 'Bearer bling-test-token' },
});

const cadastro = await api.post('/produtos', {
  nome: 'Broca para Concreto 12 mm',
  codigo: '000930',
  tipo: 'P',
  formato: 'S',
  situacao: 'A',
  preco: 59.9,
});

const id = cadastro.data.data.id;

await api.patch(`/produtos/${id}`, { preco: 64.9 });

const lista = await api.get('/produtos', {
  params: { tipo: 'PS', filtroSaldoEstoque: 0, codigos: ['000930'] },
  paramsSerializer: { indexes: false },
});

console.log({ id, precoAlterado: 64.9, idsEncontrados: lista.data.data.map((p) => p.id) });
```

Esse fluxo confirma:

- cadastro de produto simples no formato esperado da V1;
- retorno de `data.id` no `POST`;
- altera��o de pre�o por `PATCH` no mesmo ID;
- busca do mesmo item em `GET /produtos?tipo=PS&filtroSaldoEstoque=0`.

## Exce��o `duns` na conta simulada

Na V1, a conta simulada est� sem Checkin de Recebimentos. Por isso:

- `POST`, `PUT` e `PATCH` ignoram `duns` (omitido, `null`, `[]` ou lista v�lida);
- os demais campos v�lidos continuam sendo processados normalmente;
- o detalhe (`GET /produtos/{idProduto}`) sempre devolve `duns: []`;
- a lista (`GET /produtos`) n�o exp�e o campo `duns`.

## Sucesso parcial em opera��es em lote

As opera��es de lote de Produtos da V1 s�o:

- `DELETE /Api/v3/produtos?idsProdutos[]=...` (IDs na **query**);
- `POST /Api/v3/produtos/situacoes` com `idsProdutos` + `situacao` no **corpo**.

Resultados poss�veis:

- `204` sem corpo: todos os IDs v�lidos foram aplicados;
- `200` com `data.alertas`: sucesso parcial (alguns IDs aplicados, outros rejeitados);
- `400` com `error`: entrada inv�lida, sem muta��o.

Exemplo de sucesso parcial:

```json
{
  "data": {
    "alertas": [
      {
        "id": 999999,
        "error": {
          "type": "RESOURCE_NOT_FOUND",
          "message": "Produto n�o encontrado",
          "description": "O produto 999999 n�o existe ou j� foi exclu�do para exclus�o."
        }
      }
    ]
  }
}
```

Como consultar exclu�dos ap�s remo��o/situa��o `E`:

- `criterio=4`: somente exclu�dos;
- `criterio=5`: todos (inclui exclu�dos, respeitando os demais filtros).

Conven��es locais da V1 (pendentes de homologa��o em conta real):

- o resumo de exclu�dos mant�m a �ltima situa��o `A`/`I`;
- `GET /produtos/{idProduto}` retorna `404` para item exclu�do.
## Testes

```powershell
npm test
```

Os testes sobem o servidor em processos separados, com base temporária e porta
efêmera, e não tocam no `db.json` de uso manual.

## Limitações e pendências de homologação

- A omissão de `filtroSaldoEstoque` é tratada como `1` (saldo positivo), conforme
  o `default` do snapshot. O comportamento real ainda precisa ser confirmado.
- `PUT`/`PATCH` com ID inexistente respondem `400` com erro de validação
  (hipótese local). O snapshot lista `400` sem associar a causa; o status real
  precisa ser confirmado.
- O detalhe de produto excluído responde `404` e o resumo preserva a última
  situação `A`/`I` (convenções locais). Confirmar no Bling antes de depender
  disso.


