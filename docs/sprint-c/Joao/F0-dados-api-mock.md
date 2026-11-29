# F0 — Dados, funções de API e rotas do mock

**Cards:** #86, #88 · **Responsável:** João (parte de dados) · **Parte de testes:** [Mauro](../Mauro/F0-playwright.md)  
**Contrato:** [F0 e Apêndice A](../../PLANO-V1-BLING.md#exercício-f0--mock-do-front-e-funções-de-api-)  
**Entrega para:** ClauDiana (F2), João (F3), Tiago (F5, F6, F8), Mauro (sessão no E2E) e todas as telas F5–F11

## Posso começar quando

Alexandre anunciar a [base comum](../Alexandre/00-base-comum.md): a branch parte desse hash. Antes disso, dá para ler o contrato e o seed do mock do Bling e esboçar o seed novo. A regra 8 do [frontend/CLAUDE.md](../../../frontend/CLAUDE.md) está suspensa para este exercício.

## Posso concluir quando

As três entregas abaixo estiverem na `development`, `npm run dev:mock` subir sem erro, e o teste de sessão de Mauro passar com o cabeçalho enviado pelo interceptor.

## PRs menores

F0 é uma das exceções combinadas à regra de uma branch por exercício. Cada PR tem teste e consumidor; o aceite final de F0 continua único.

| PR | Conteúdo | Teste mínimo | Quem começa depois do merge |
|---|---|---|---|
| 1. Seed e leitura | `mock/db.seed.json` refeito; `GET /produtos` com `termo`, `situacao`, `pagina`, `limite`; `GET /produtos/{id}` | `D2` devolve só o `000402`, saldo 2; `broca` devolve as cinco brocas | ClauDiana (F2) e João (F3) |
| 2. Demais rotas **e funções** (pode ser fatiado) | Cada grupo de rotas com a sua função de API: escrita de produto, análise e dashboard, movimentações, avisos (só as rotas), auditoria; `MOCK_FALHA_BLING` | Cada rota responde o formato do Apêndice A e a função correspondente está exportada | A tela que usa aquele grupo (F5–F11) |
| 3. Autoria | `definirUsuarioAtual` e interceptor `X-Usuario-Id` | Após o login, a aba Network mostra o cabeçalho | Mauro fecha `e2e/sessao.spec.js` |

Cada fatia do PR 2 leva a rota e a função juntas, para nenhuma tela esperar o PR 3. Fatie conforme as telas precisarem, por exemplo: escrita de produto para F6/F7, análise para F4/F9, auditoria para F10.

## Caminhos

- [`frontend/mock/db.seed.json`](../../../frontend/mock/db.seed.json) e [`frontend/mock/server.cjs`](../../../frontend/mock/server.cjs)
- `frontend/src/entities/*/api` e `entities/*/index.js`; entidade nova `entities/auditoria`
- [`frontend/src/shared/api/http.js`](../../../frontend/src/shared/api/http.js)
- [`frontend/src/entities/sessao/model/SessaoProvider.jsx`](../../../frontend/src/entities/sessao/model/SessaoProvider.jsx)

## PR 1 — Seed e leitura

1. **Faça:** copie do [seed do mock do Bling](../../../mock-bling-api/db.seed.json) os produtos com `_local.excluido: false`, mantendo IDs, códigos e situação. A quantidade é o saldo do **depósito 1** (padrão). Converta cada um para o `Produto` de A.4.
   **Confira:** 11 produtos (9 ativos e 2 inativos); o Martelo e o Serrote, excluídos no Bling, não entram. A Broca 4 mm fica com 0, mesmo tendo 3 no depósito 2.
2. **Faça:** aplique a regra do mínimo: `estoque.minimo` 0 ou ausente vira `estoqueMinimo: null`, e `estoqueMinimoEfetivo` usa o mínimo global das configurações do mock.
   **Confira:** no seed atual todos têm mínimo próprio; para testar a herança, F2 altera um produto pela rota de edição, sem mudar o seed.
3. **Faça:** inclua movimentações, avisos e eventos de auditoria de exemplo com a cópia `produto: { id, sku, nome }` e IDs do Bling.
   **Confira:** nenhuma movimentação usa o campo `origem` (A.6) e nenhum aviso aponta para um ID antigo. Deixe pelo menos um produto zerado ou negativo **sem** movimentação, para o cenário “Sem data registrada” do [#81](../Mauro/81-dashboard-e2e.md).
4. **Faça:** reescreva `GET /produtos` com busca sem acento e sem diferença de caixa em nome, SKU e localização; cada palavra do termo precisa aparecer. Ordene por nome e ID antes de paginar.
   **Confira:**

```text
GET /produtos?termo=D2                → [ { id: 6423817762, sku: "000402", quantidade: 2, ... } ]
GET /produtos?termo=nivel             → o mesmo produto
GET /produtos?termo=broca&limite=2    → 2 brocas; &pagina=3 → 1 broca
GET /produtos?situacao=INATIVOS       → Arruela e Chave de Fenda
```

## PR 2 — Demais rotas e funções de API

5. **Faça:** reescreva cadastro (`POST /produtos`), edição (`PATCH`), inativação (`POST /produtos/{id}/inativar`), `GET /analise-estoque`, `GET /movimentacoes/produtos`, `GET /auditoria` e `GET /dashboard/resumo` conforme A.4–A.11. Remova as rotas de A.13.
   **Confira:** `GET /dashboard/resumo` no seed limpo devolve 9 ativos, 5 baixos, 2 zerados e 1 negativo; `GET /divergencias` responde 404.
6. **Faça:** junto de cada grupo de rotas, crie a função de API correspondente e exporte-a no `index.js` do slice. As assinaturas abaixo são as que os outros guias usam:

```js
// entities/produto
criarProduto(dados)              // POST /produtos
editarProduto(id, campos)        // PATCH /produtos/{id}, só os campos alterados
inativarProduto(id)              // POST /produtos/{id}/inativar
listarAnaliseEstoque(filtros)    // GET /analise-estoque; filtros opcionais: { situacao: 'NEGATIVO,ZERADO' }
// entities/movimentacao
listarProdutosMovimentados()     // GET /movimentacoes/produtos
// entities/auditoria (nova)
listarAuditoria(filtros)         // GET /auditoria; filtros: { usuarioId, acao, de, ate, limite }
```

   **Confira:** as telas importam pela API pública, por exemplo `import { listarAnaliseEstoque } from '@/entities/produto'`. `listarProdutos` já repassa os filtros como parâmetros e não precisa mudar.
7. **Faça:** ajuste as rotas de avisos que já existem em `server.cjs` (listar com `status`, criar/somar, `PATCH /avisos-falta/{id}/resolver`) para o ID do Bling e para recusar produto inativo com 422.
   **Confira:** o segundo `POST` para a Fita Métrica responde 200 com `somado: true`; depois de resolver, um novo `POST` responde 201. As funções `listarAvisos`, `criarAviso` e `resolverAviso` **não** fazem parte deste PR: [Tiago as cria em F8](../Tiago/F8-avisos.md).
8. **Faça:** leia `MOCK_FALHA_BLING` (`429` ou `503`) e, quando definida, responda esse erro nas rotas que no back falariam com o Bling, no formato de A.1.
   **Confira:** com a variável definida, a busca falha; login e usuários continuam funcionando.

```text
Git Bash:    MOCK_FALHA_BLING=503 npm run mock
PowerShell:  $env:MOCK_FALHA_BLING='503'; npm run mock
             (depois: Remove-Item Env:MOCK_FALHA_BLING)
```

## PR 3 — Autoria declarada

9. **Faça:** em `http.js`, guarde o usuário atual com `definirUsuarioAtual(id)` e envie `X-Usuario-Id` por interceptor de requisição quando houver usuário. O `SessaoProvider` chama a função ao entrar, ao restaurar a sessão e ao sair.
   **Confira:** depois do login, `GET /produtos` leva `X-Usuario-Id: 3` para o Ronaldo; depois de sair, a requisição seguinte não leva o cabeçalho.
   **Pense:** por que o `shared` não pode importar a sessão?

Exemplo de uso, sem resolver o interceptor:

```js
definirUsuarioAtual(3)   // chamada pela sessão
await listarProdutos({ termo: 'nivel' })
// Network → Request Headers: X-Usuario-Id: 3
```

## Teste

O PR 1 e o PR 2 são conferidos pelas chamadas acima, no navegador ou com `curl` em `http://localhost:3001`. O teste automatizado de sessão está no [guia de Mauro](../Mauro/F0-playwright.md).

O `db.json` é carregado quando o mock sobe. Para voltar ao seed, pare o mock, rode `npm run mock:reset` e suba de novo; com o mock rodando, o reset não tem efeito.

## Alternativa simples

Use as funções de `json-server` e `lodash` que o `server.cjs` já usa. Normalizar texto com `normalize('NFD')` e remover os acentos resolve a busca sem biblioteca. Não crie uma segunda versão do DTO: o formato é o de A.4.
