# #81 — Integração da página do Dashboard

**Cards:** #81, #86 · **Responsável:** João (página e dados)  
**Contrato:** [F12, A.5 e A.10](../../PLANO-V1-BLING.md#exercício-f12--dashboard)  
**Colegas no mesmo card:** [ClauDiana — indicadores](../ClauDiana/81-dashboard-indicadores.md) · [Tiago — reposição](../Tiago/81-dashboard-reposicao.md) · [Mauro — última movimentação e E2E](../Mauro/81-dashboard-e2e.md)

#81 é **só a tela do Dashboard**. Não há relatório separado.

## Posso começar quando

As rotas `GET /dashboard/resumo` e `GET /analise-estoque` estiverem no mock (PR de demais rotas de [F0](F0-dados-api-mock.md)) e [F2](../ClauDiana/F2-produto-bling.md) estiver na `development`, porque a página usa a situação `NEGATIVO`.

## Posso concluir quando

A página busca os dados uma vez, entrega a cada parte o que ela consome, não recalcula os totais do resumo e foi validada contra o Spring depois de B7.

## Caminhos

- [`pages/dashboard/ui/DashboardPage.jsx`](../../../frontend/src/pages/dashboard/ui/DashboardPage.jsx): hoje chama `buscarResumo`, `listarProdutos` e `listarMovimentacoes`
- [`pages/dashboard/api/dashboardApi.js`](../../../frontend/src/pages/dashboard/api/dashboardApi.js) e [`lib/indicadoresEstoque.js`](../../../frontend/src/pages/dashboard/lib/indicadoresEstoque.js)

## Quem consome cada dado

| Dado | Fonte | Consumidor |
|---|---|---|
| `totalProdutosAtivos`, `produtosBaixoEstoque`, `produtosZerados`, `produtosNegativos`, `movimentacoesHoje` | `buscarResumo()` | ClauDiana, nos cards de indicadores |
| `entradasSaidas7Dias`, `maisMovimentados` | `buscarResumo()` | Gráfico e lista que já existem |
| Itens `NEGATIVO`, `ZERADO` e `BAIXO` com mínimo efetivo | `listarAnaliseEstoque()` | Tiago, na lista de reposição |
| Itens `NEGATIVO` e `ZERADO` | A mesma resposta de `listarAnaliseEstoque()`, filtrada na página | Mauro, na última movimentação |

## Faça e confira

1. **Faça:** troque `listarProdutos()` por `listarAnaliseEstoque()` em `buscarComHorario`.
   **Confira:** na aba Network, o Dashboard não chama mais `GET /api/produtos`.
2. **Faça:** passe o resumo aos cards sem recalcular os quatro totais no React.
   **Confira:** seed limpo → 9 ativos, 5 baixos, 2 zerados, 1 negativo, os mesmos números que a [Análise de estoque](F9-analise.md) mostra.
3. **Faça:** entregue a lista da análise às partes de Tiago e Mauro como propriedade; cada um transforma os dados na sua parte.
   **Confira:** existe uma única chamada à análise por carregamento da página.
   **Pense:** se Tiago e Mauro chamassem a API cada um no seu componente, o que poderia ficar diferente entre as duas listas?
4. **Faça:** mantenha os estados de carregando, erro com “Tentar de novo” e horário de atualização.
   **Confira:** com `MOCK_FALHA_BLING=503`, a página mostra a mensagem do erro, não cards zerados.
5. **Faça:** combine com Mauro se `listarMovimentacoes()` continua necessária para a última movimentação; se continuar, ela fica no mesmo `Promise.all`.

## Validação após apontar para o Spring

Quando B7 estiver pronto ([guia de Lesly](../Lesly/B7-analise-dashboard.md)):

1. Em `frontend/.env.local`, acrescente `analise-estoque,dashboard` a `ROTAS_NO_SPRING` e reinicie o Vite.
2. Para confirmar o destino, rode só o Vite (`npm run dev`, sem o json-server) com o Spring no ar e o login também no Spring, como no E.4: uma chamada que ainda dependa do mock falha com erro de proxy. A aba Network não mostra para onde o proxy mandou a chamada, e parar o mock dentro do `npm run dev:mock` derruba o Vite junto (`concurrently -k`). Detalhes em [#95](95-proxy-ambientes.md).
3. **Confira:** com seed limpo, os totais continuam 9/5/2/1 e batem com a Análise.
4. A última movimentação vem de `GET /movimentacoes`. Enquanto `movimentacoes` estiver no mock, as datas vêm do json-server, não do histórico do Portal. Valide essa parte só depois de B6, com `movimentacoes` também no Spring, seguindo a [regra de destino único de I2](../Mauro/I2-integracao.md#endpoint-isolado--jornada).
5. Se os números divergirem, registre com B7 qual lado classificou diferente. Não ajuste o front para “acertar” o total.

## Teste

O E2E da página está com [Mauro](../Mauro/81-dashboard-e2e.md). João confere manualmente os passos acima e roda `npm run lint` e `npm run build`.

## Alternativa simples

Um `Promise.all` na página e propriedades para os componentes são suficientes. Não crie contexto global nem biblioteca de estado para uma tela.
