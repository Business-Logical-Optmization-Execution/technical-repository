# F0 — Dados, funções de API e rotas do mock 🧱

**Cards:** #86, #88 · **Responsável:** João (parte de dados) · **Parte de testes:** [Mauro](../Mauro/F0-playwright.md)  
**Contrato:** [F0 e Apêndice A](../../PLANO-V1-BLING.md#exercício-f0--mock-do-front-e-funções-de-api-)  
**Entrega para:** ClauDiana (F2), João (F3), Tiago (F5, F6, F8), Mauro (sessão no E2E) e todas as telas F5–F11

O mock do front (json-server) passa a imitar o contrato V1, para as telas avançarem antes do back. As funções de API ficam prontas junto com as rotas, para os exercícios não disputarem os mesmos arquivos. O front também passa a enviar `X-Usuario-Id` em toda requisição depois do login.

## Posso começar quando

Alexandre anunciar a [base comum](../Alexandre/00-base-comum.md): a branch parte desse hash. Antes disso, dá para ler o contrato e o seed do mock do Bling e esboçar o seed novo. A regra 8 do [frontend/CLAUDE.md](../../../frontend/CLAUDE.md) está suspensa para este exercício.

## Posso concluir quando

Os três PRs estão na `development`, `npm run dev:mock` sobe sem erro, e o teste de sessão de Mauro passa com o cabeçalho enviado pelo interceptor.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. F0 é infraestrutura (🧱): pode pedir a implementação, mas leia o que foi feito, porque o grupo inteiro depende dele.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Joao/F0-dados-api-mock.md. Vou fazer o exercício F0."* |
| Enunciado guiado | *"Enunciado do exercício F0."* |
| Enunciado de um passo | *"Enunciado guiado do passo 4 do F0."* |
| Dica | *"Dica para a busca sem acento do passo 4 do F0, sem mostrar a resposta."* |
| Travei | *"Travei no passo 7 do F0. O erro é este: (cole o erro inteiro)."* |
| Implementação | *"Pode implementar o PR 1 do exercício F0."* |
| Correção | *"Corrija o exercício F0."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Modificar | `mock/db.seed.json` (refeito a partir do seed do Bling) |
| Modificar | `mock/server.cjs` (rotas do Apêndice A; saem as de A.13) |
| Modificar | `src/entities/produto/api/produtoApi.js` e `src/entities/produto/index.js` |
| Modificar | `src/entities/movimentacao/api/movimentacaoApi.js` e `src/entities/movimentacao/index.js` |
| Criar | `src/entities/auditoria/api/auditoriaApi.js` e `src/entities/auditoria/index.js` |
| Modificar | `src/shared/api/http.js` e `src/shared/api/index.js` (`definirUsuarioAtual` e interceptor) |
| Modificar | `src/entities/sessao/model/SessaoProvider.jsx` |
| Não mexer | `src/entities/aviso-falta/` (Tiago cria as funções em F8) |

## Regras

**R1. Seed.** Os produtos com `_local.excluido: false` do [seed do Bling](../../../mock-bling-api/db.seed.json), com os mesmos IDs, códigos e situação. A quantidade é o saldo do **depósito 1**. Formato `Produto` de A.4. Movimentações, avisos e auditoria de exemplo usam a cópia `produto: { id, sku, nome }` e IDs do Bling. Deixe pelo menos um produto zerado ou negativo **sem** movimentação (cenário "Sem data registrada" do #81).

**R2. Mínimo.** `estoque.minimo` 0 ou ausente vira `estoqueMinimo: null`; `estoqueMinimoEfetivo` usa o global das configurações do mock.

**R3. Busca.** Sem acento e sem diferença de caixa em nome, SKU e localização; cada palavra do termo precisa aparecer. Ordem por nome e ID antes de paginar. Parâmetros `termo`, `situacao` (`ATIVOS` padrão, `INATIVOS`, `TODOS`), `pagina`, `limite`.

**R4. Rotas.** Cadastro, edição, inativação, análise, movimentações com `/produtos`, avisos, auditoria e dashboard no formato de A.4–A.11. Saem as rotas da prévia do Bling (A.13).

**R5. Falha simulada.** Com `MOCK_FALHA_BLING` (`429` ou `503`), as rotas que no back falariam com o Bling respondem esse erro no formato de A.1. Login e usuários continuam funcionando.

**R6. Funções de API.** Cada fatia de rotas entra junto com a função correspondente:

```json
{ "entities/produto": ["criarProduto(dados)", "editarProduto(id, campos)", "inativarProduto(id)", "listarAnaliseEstoque(filtros)"],
  "entities/movimentacao": ["listarProdutosMovimentados()"],
  "entities/auditoria": ["listarAuditoria(filtros)"] }
```

`listarProdutos` já repassa os filtros como parâmetros e não muda. `listarAvisos`, `criarAviso` e `resolverAviso` são de Tiago (F8).

**R7. Autoria declarada.** `definirUsuarioAtual(id)` em `http.js` guarda o usuário; um interceptor envia `X-Usuario-Id` quando houver usuário. O `SessaoProvider` chama a função ao entrar, ao restaurar a sessão e ao sair. O `shared` não importa a sessão: a sessão avisa o `shared`.

## PRs menores

| PR | Conteúdo | Libera |
|---|---|---|
| 1. Seed e leitura | R1, R2, R3 (`GET /produtos` e `GET /produtos/{id}`) | ClauDiana (F2) e João (F3) |
| 2. Demais rotas e funções (fatiável) | R4, R5 e R6, uma fatia por grupo de rotas | A tela de cada grupo (F5–F11) |
| 3. Autoria | R7 | Mauro fecha `e2e/sessao.spec.js` |

## Passo a passo

**1. Seed (R1, R2).** Converta os produtos do seed do Bling. Confira: 11 produtos (9 ativos e 2 inativos); o Martelo e o Serrote (excluídos) não entram; a Broca 4 mm fica com 0 (as 3 unidades estão no depósito 2).

```json
{ "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm", "preco": 49.9, "descricao": "Nível com três bolhas",
  "marca": "Ferragens Óttimos", "unidade": "UN", "fotoUrl": null, "localizacao": "D2",
  "estoqueMinimo": 3, "estoqueMinimoEfetivo": 3, "quantidade": 2, "ativo": true }
```

**2. Movimentações, avisos e auditoria de exemplo (R1).** Nenhuma movimentação usa `origem`; nenhum aviso aponta para ID antigo.

```json
{ "produto": { "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm" }, "tipo": "ENTRADA", "quantidade": 5,
  "quantidadeAntes": 2, "quantidadeDepois": 7, "usuario": { "id": 3, "nome": "Ronaldo" } }
```

**3. Leitura (R3).** Reescreva `GET /produtos` e `GET /produtos/{id}`. Para tirar acentos sem biblioteca, use `normalize('NFD')` e remova as marcas.

```json
[ { "requisicao": "GET /produtos?termo=D2", "resposta": "só o 000402, quantidade 2" },
  { "requisicao": "GET /produtos?termo=nivel", "resposta": "o mesmo produto" },
  { "requisicao": "GET /produtos?termo=broca&limite=2&pagina=3", "resposta": "1 broca (a de 8 mm)" },
  { "requisicao": "GET /produtos?situacao=INATIVOS", "resposta": "Arruela e Chave de Fenda" } ]
```

**4. Demais rotas, uma fatia por vez (R4, R6).** Por exemplo: escrita de produto para F6/F7, análise para F4/F9, auditoria para F10. Cada fatia leva a rota e a função.

```json
[ { "requisicao": "GET /dashboard/resumo", "resposta": { "totalProdutosAtivos": 9, "produtosBaixoEstoque": 5, "produtosZerados": 2, "produtosNegativos": 1 } },
  { "requisicao": "GET /divergencias", "resposta": { "status": 404 } } ]
```

**5. Avisos.** Ajuste as rotas que já existem no `server.cjs` para o ID do Bling e para recusar produto inativo com 422.

```json
[ { "requisicao": "POST /avisos-falta", "corpo": { "produtoId": 6423817761, "usuarioId": 4 }, "status": 201, "somado": false },
  { "requisicao": "POST /avisos-falta", "corpo": { "produtoId": 6423817761, "usuarioId": 3 }, "status": 200, "somado": true } ]
```

**6. Falha simulada (R5).**

```json
MOCK_FALHA_BLING=503 npm run mock
$env:MOCK_FALHA_BLING='503'; npm run mock
Remove-Item Env:MOCK_FALHA_BLING
```

A primeira linha é para o Git Bash; as duas seguintes, para o PowerShell. Confira: a busca falha; o login funciona.

**7. Autoria (R7).**

```json
{ "acao": "Ronaldo entra e a tela chama GET /api/produtos", "networkRequestHeaders": { "X-Usuario-Id": "3" },
  "depoisDeSair": "a requisição seguinte não leva o cabeçalho" }
```

**8. Conferência.**

```json
npm run mock:reset
npm run dev:mock
npm run lint
npm run build
```

O `db.json` é carregado quando o mock sobe: para voltar ao seed, pare o mock, rode `npm run mock:reset` e suba de novo.

## Alternativa simples

Use as funções de `json-server` e `lodash` que o `server.cjs` já usa. Não crie uma segunda versão do DTO: o formato é o de A.4.
