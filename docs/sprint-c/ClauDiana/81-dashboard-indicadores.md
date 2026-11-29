# #81 — Indicadores do Dashboard

**Cards:** #81, #86 · **Responsável:** ClauDiana (cards de indicadores)  
**Contrato:** [F12, A.5 e A.10](../../PLANO-V1-BLING.md#exercício-f12--dashboard)  
**Recebe de:** [João, integração da página](../Joao/81-dashboard-integracao.md) · **Regra de origem:** [B7 de Lesly](../Lesly/B7-analise-dashboard.md)  
**Entrega para:** Mauro, que confere os totais no [E2E do Dashboard](../Mauro/81-dashboard-e2e.md)

Os quatro cards do topo do Dashboard passam a mostrar também os produtos negativos. Negativo, zerado e baixo são classes diferentes: um produto está em uma só, e o front só lê os números prontos.

## Posso começar quando

O mock responder `GET /dashboard/resumo` com `produtosNegativos` (PR 2 de [F0](../Joao/F0-dados-api-mock.md)). Os cards recebem o resumo por propriedade, então podem ficar prontos antes da integração de João.

## Posso concluir quando

Os quatro cards mostram os números do resumo sem recalcular, o card "Zerados" mostra também os negativos em texto, os estados não dependem só de cor e os totais batem com a Análise de estoque.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/ClauDiana/81-dashboard-indicadores.md. Vou fazer os indicadores do Dashboard."* |
| Enunciado guiado | *"Enunciado dos indicadores do Dashboard (#81)."* |
| Enunciado de um passo | *"Enunciado guiado do passo 1 dos indicadores do Dashboard."* |
| Dica | *"Dica para mostrar zerados e negativos no mesmo card, sem mostrar a resposta."* |
| Travei | *"Travei no passo 2 dos indicadores. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija os indicadores do Dashboard."* |

## Arquivos

Base: `frontend/src/pages/dashboard/ui/`.

| Ação | Arquivo |
|---|---|
| Modificar | `CardIndicador.jsx` e `CardIndicador.module.css` |
| Modificar | `DashboardPage.jsx`, só no trecho dos cards (combine com João, que mexe no resto da página) |

## Regras

**R1. Números prontos.** O front lê `totalProdutosAtivos`, `produtosBaixoEstoque`, `produtosZerados`, `produtosNegativos` e `movimentacoesHoje` do resumo. Não conta a lista da análise nem cria outra classificação.

**R2. Sem dupla contagem.** "2 zerados · 1 negativo": 2 = Brocas 4 e 6 mm; 1 = Broca 5 mm. Errado: "3 zerados", ou um "2 zerados" que inclua a Broca 5 mm.

**R3. Acessível.** Cada card tem rótulo visível; o ícone é decorativo (`aria-hidden`) porque o texto já diz o estado; a cor reforça o texto, não o substitui.

## Passo a passo

**1. Card "Zerados" com negativos (R1, R2).** Pense: o `CardIndicador` hoje recebe um `valor`. É melhor aceitar um complemento em texto ou montar o texto na página?

```json
{ "resumo": { "totalProdutosAtivos": 9, "produtosBaixoEstoque": 5, "produtosZerados": 2, "produtosNegativos": 1, "movimentacoesHoje": 0 },
  "cards": [ { "rotulo": "Produtos ativos", "texto": "9" },
             { "rotulo": "Com estoque baixo", "texto": "5" },
             { "rotulo": "Zerados", "texto": "2 zerados · 1 negativo" },
             { "rotulo": "Movimentações hoje", "texto": "0" } ] }
```

Com `produtosNegativos: 0`, combine com o tom do brief um texto que não fique confuso (por exemplo, sem "· 0 negativo").

**2. Acessibilidade (R3).** Confira com o leitor de tela: o card é lido como "Zerados, 2 zerados, 1 negativo", ou equivalente.

**3. Coerência.** Compare com a [Análise de estoque](../Joao/F9-analise.md) no mesmo seed: 1 negativo e 2 zerados nos dois lugares.

**4. Conferência.**

```json
npm run lint
npm run build
```

O E2E dos totais é de [Mauro](../Mauro/81-dashboard-e2e.md).

## Alternativa simples

Uma propriedade a mais no `CardIndicador` ou o texto montado na página. Não crie um card novo só para os negativos.
