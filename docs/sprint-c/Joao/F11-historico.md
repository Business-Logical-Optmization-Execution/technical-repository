# F11 — Histórico com produtos do histórico

**Cards:** #86, #88 · **Responsável:** João  
**Contrato:** [F11 e A.6](../../PLANO-V1-BLING.md#exercício-f11--histórico-com-produtos-do-histórico)  
**Entrega para:** Mauro (I2 de `movimentacoes`) e Alexandre (UAT de produto inativo)

O filtro de produto do Histórico passa a listar só os produtos que tiveram movimentação, e as frases usam o nome gravado no momento da operação. Assim, um produto inativado continua legível no histórico.

## Posso começar quando

A fatia de movimentações do PR 2 de [F0](F0-dados-api-mock.md) entregar `GET /movimentacoes/produtos`, `listarProdutosMovimentados` e o seed com a cópia `produto: { id, sku, nome }`.

## Posso concluir quando

O filtro lista só quem teve movimentação, as frases usam a cópia gravada, o link abre o Detalhe também de produto inativo e `e2e/historico.spec.js` passa.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Joao/F11-historico.md. Vou fazer o exercício F11."* |
| Enunciado guiado | *"Enunciado do exercício F11."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do F11."* |
| Dica | *"Dica para o passo 1 do F11, sem mostrar a resposta."* |
| Travei | *"Travei no passo 3 do F11. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F11."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Modificar | `src/pages/historico/ui/FiltrosHistorico.jsx` (hoje usa `listarProdutos({ incluirInativos: true })`) |
| Modificar | `src/entities/movimentacao/lib/frases.js` (se ainda ler algo além da cópia) |
| Criar | `e2e/historico.spec.js` |
| Usar sem mudar | `src/pages/historico/ui/ListaHistorico.jsx`, `listarProdutosMovimentados` (F0) |

## Regras

**R1. Filtro.** Usa `listarProdutosMovimentados()`, não o catálogo inteiro.

**R2. Frases pela cópia.** `fraseHistorico` lê `movimentacao.produto.nome`; nenhuma chamada a `GET /produtos/{id}` para montar frases.

**R3. Link.** Leva a `/produtos/{id}` com o `id` da cópia. O Detalhe abre também para inativo, porque `GET /produtos/{id}` devolve inativos (A.4).

**R4. Sem origem.** Nenhuma referência a `origem` ou estorno nas frases (F1 remove o resto).

## Passo a passo

**1. Fonte do filtro (R1).**

```json
{ "chamada": "listarProdutosMovimentados()", "resposta": [ { "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm" } ],
  "confira": "o filtro lista só os produtos presentes nas movimentações do seed, por nome" }
```

**2. Frases (R2).** Confira na aba Network: abrir o Histórico não dispara `GET /api/produtos/{id}`.

**3. Link para inativo (R3).** Cenário com produto criado no teste (não há reativação; não inative um produto do seed):

```json
{ "passos": ["cadastrar produto de teste", "registrar saída de 1", "inativar o produto", "abrir o Histórico"],
  "espera": { "frase": "continua com o nome do produto de teste", "filtro": "ainda lista o produto", "link": "abre o Detalhe sem 404" } }
```

Crie o produto pela API no próprio teste (`request` do Playwright) ou pela tela de [F6](../Tiago/F6-cadastrar-produto.md), se já existir. Para repetir à mão com a Fita Métrica, use uma base descartável e depois pare o mock, rode `npm run mock:reset` e suba de novo: a Fita é usada por F8.

**4. Teste `e2e/historico.spec.js`.**

| Cenário | Confira |
|---|---|
| Abrir o filtro de produto | Só produtos com movimentação |
| Filtrar por um produto | Só as frases dele |
| Produto de teste inativado | Continua nas frases antigas |

Siga a [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário).

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

Troque a fonte do filtro e mantenha o resto da página. Não crie cache local de produtos para "completar" as frases.
