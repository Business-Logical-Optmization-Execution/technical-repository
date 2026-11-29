# #81 — Indicadores do Dashboard

**Cards:** #81, #86 · **Responsável:** ClauDiana (cards de indicadores)  
**Contrato:** [F12, A.5 e A.10](../../PLANO-V1-BLING.md#exercício-f12--dashboard)  
**Recebe de:** [João, integração da página](../Joao/81-dashboard-integracao.md), que entrega o `resumo` · **Regra de origem:** [B7 de Lesly](../Lesly/B7-analise-dashboard.md)  
**Entrega para:** Mauro, que confere os totais no [E2E do Dashboard](../Mauro/81-dashboard-e2e.md)

## Posso começar quando

O mock responder `GET /dashboard/resumo` com `produtosNegativos` (PR de demais rotas de [F0](../Joao/F0-dados-api-mock.md)). A integração de João pode chegar depois; os cards recebem o resumo por propriedade.

## Posso concluir quando

Os quatro cards mostram os números do resumo sem recalcular nem somar classes, o card “Zerados” mostra também os negativos em texto, os estados não dependem só de cor e os totais batem com a Análise de estoque.

## Caminhos

- [`pages/dashboard/ui/CardIndicador.jsx`](../../../frontend/src/pages/dashboard/ui/CardIndicador.jsx) e `CardIndicador.module.css`
- Uso dos cards em [`DashboardPage.jsx`](../../../frontend/src/pages/dashboard/ui/DashboardPage.jsx), coordenado com João

## Regra sem duplicação

Negativo, zerado e baixo são **classes distintas** (A.5). Um produto está em uma só.

```text
resumo = { totalProdutosAtivos: 9, produtosBaixoEstoque: 5, produtosZerados: 2, produtosNegativos: 1 }

Card "Zerados" → "2 zerados · 1 negativo"
  2 = Broca 4 mm e Broca 6 mm
  1 = Broca 5 mm
  Errado: "3 zerados", ou "2 zerados" em que um deles é a Broca 5 mm
```

O front lê os números prontos; não cria outra função de classificação e não conta a lista da análise para conferir o card.

## Faça e confira

1. **Faça:** passe `produtosZerados` e `produtosNegativos` ao card “Zerados” e mostre o texto “2 zerados · 1 negativo”.
   **Confira:** com `produtosNegativos: 0`, o card não exibe “· 0 negativo” de forma confusa; combine o texto com o tom do brief.
   **Pense:** o `CardIndicador` hoje recebe um `valor`. É melhor aceitar um complemento em texto ou montar o texto na página?
2. **Faça:** mantenha “Com estoque baixo” com ícone e “Produtos ativos” e “Movimentações hoje” sem mudança de regra.
   **Confira:** cada card tem rótulo visível; o ícone é `aria-hidden` porque o rótulo já diz o estado.
3. **Faça:** confira contraste e leitura sem cor: o tom de erro ou alerta reforça o texto, não o substitui.
   **Confira:** com o leitor de tela, o card é lido como “Zerados, 2 zerados, 1 negativo”, ou equivalente.
4. **Faça:** compare os números com a [Análise de estoque](../Joao/F9-analise.md) no mesmo seed.
   **Confira:** Negativos 1 e Zerados 2 nos dois lugares.

## Teste

O E2E dos totais é de [Mauro](../Mauro/81-dashboard-e2e.md). ClauDiana confere manualmente o leitor de tela e roda `npm run lint` e `npm run build`.

## Alternativa simples

Uma propriedade a mais no `CardIndicador` ou o texto montado na página. Não crie um card novo só para o caso negativo.
