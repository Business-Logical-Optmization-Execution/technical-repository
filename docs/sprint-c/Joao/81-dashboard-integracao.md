# #81 — Integração da página do Dashboard

**Cards:** #81, #86 · **Responsável:** João (página e dados)  
**Contrato:** [F12, A.5 e A.10](../../PLANO-V1-BLING.md#exercício-f12--dashboard)  
**Colegas no mesmo card:** [ClauDiana — indicadores](../ClauDiana/81-dashboard-indicadores.md) · [Tiago — reposição](../Tiago/81-dashboard-reposicao.md) · [Mauro — última movimentação e E2E](../Mauro/81-dashboard-e2e.md)

João cuida da página: busca os dados uma vez e entrega a cada parte o que ela consome. #81 é **só a tela do Dashboard**; não há relatório separado.

## Posso começar quando

O mock responder `GET /dashboard/resumo` e `GET /analise-estoque` (PR 2 de [F0](F0-dados-api-mock.md)) e [F2](../ClauDiana/F2-produto-bling.md) estiver na `development`.

## Posso concluir quando

A página busca os dados numa chamada por fonte, entrega cada dado ao seu consumidor, não recalcula os totais e foi validada contra o Spring depois de B7.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Joao/81-dashboard-integracao.md. Vou integrar o Dashboard."* |
| Enunciado guiado | *"Enunciado da integração da página do Dashboard (#81)."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 da integração do Dashboard."* |
| Dica | *"Dica para entregar a análise às partes de Tiago e Mauro, sem mostrar a resposta."* |
| Travei | *"Travei no passo 2 da integração do Dashboard. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija a integração do Dashboard."* |

## Arquivos

Base: `frontend/src/pages/dashboard/`.

| Ação | Arquivo |
|---|---|
| Modificar | `ui/DashboardPage.jsx` (`buscarComHorario` e entrega dos dados) |
| Usar sem mudar | `api/dashboardApi.js` (`buscarResumo`) e `listarAnaliseEstoque` (F0) |
| Não mexer | `ui/CardIndicador.jsx` (ClauDiana), `ui/ListaReposicao.jsx` e o cálculo de reposição (Tiago), `ui/ListaTempoZerado.jsx` (Mauro) |

## Regras

**R1. Fontes.**

| Dado | Fonte | Consumidor |
|---|---|---|
| `totalProdutosAtivos`, `produtosBaixoEstoque`, `produtosZerados`, `produtosNegativos`, `movimentacoesHoje` | `buscarResumo()` | ClauDiana, cards |
| `entradasSaidas7Dias`, `maisMovimentados` | `buscarResumo()` | Gráfico e lista que já existem |
| Itens `NEGATIVO`, `ZERADO` e `BAIXO` | `listarAnaliseEstoque()` | Tiago, reposição |
| Itens `NEGATIVO` e `ZERADO` | a mesma resposta da análise, filtrada na página | Mauro, última movimentação |

**R2. Uma chamada por fonte.** `listarProdutos()` sai da página; a análise é chamada uma vez e repartida.

**R3. Sem recálculo.** Os quatro totais vêm prontos do resumo.

**R4. Estados.** Carregando, erro com "Tentar de novo" e horário de atualização continuam.

**R5. Destino único na validação.** Contra o Spring, a última movimentação só vale com `movimentacoes` também no Spring ([I2](../Mauro/I2-integracao.md#endpoint-isolado--jornada)).

## Passo a passo

**1. Trocar a fonte (R2).** Em `buscarComHorario`, troque `listarProdutos()` por `listarAnaliseEstoque()`. Confira na aba Network: o Dashboard não chama mais `GET /api/produtos`.

**2. Cards (R3).**

```json
{ "resumo": { "totalProdutosAtivos": 9, "produtosBaixoEstoque": 5, "produtosZerados": 2, "produtosNegativos": 1 },
  "confira": "os mesmos números da Análise de estoque, sem cálculo no React" }
```

**3. Repartir a análise (R1).** Passe a lista às partes de Tiago e Mauro por propriedade. Pense: se cada um chamasse a API no seu componente, o que poderia ficar diferente entre as duas listas?

**4. Estados (R4).** Com `MOCK_FALHA_BLING=503`, a página mostra a mensagem de erro, não cards zerados.

**5. Combinar com Mauro.** Se `listarMovimentacoes()` continuar necessária para a última movimentação, ela fica no mesmo `Promise.all`.

**6. Validar contra o Spring (R5).** Depois de B7:

```json
ROTAS_NO_SPRING=auth,usuarios,perfis-acesso,analise-estoque,dashboard
```

Reinicie o Vite. Para confirmar o destino, rode só o Vite (`npm run dev`, sem o json-server) com o Spring no ar: uma chamada que ainda dependa do mock falha com erro de proxy (detalhes em [#95](95-proxy-ambientes.md)). Com seed limpo, os totais continuam 9/5/2/1 e batem com a Análise. Se divergirem, registre com B7 qual lado classificou diferente; não ajuste o front para "acertar".

```json
npm run lint
npm run build
```

## Alternativa simples

Um `Promise.all` na página e propriedades para os componentes. Não crie contexto global nem biblioteca de estado para uma tela.
