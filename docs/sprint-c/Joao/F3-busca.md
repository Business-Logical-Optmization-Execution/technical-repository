# F3 — Busca no back

**Cards:** #86, #88 · **Responsável:** João  
**Contrato:** [F3 e A.4](../../PLANO-V1-BLING.md#exercício-f3--busca-no-back)  
**Função de API:** `listarProdutos({ termo, pagina, limite })` em [`entities/produto/api`](../../../frontend/src/entities/produto/api/produtoApi.js)  
**Entrega para:** Alexandre (cenário de busca da UAT) e Mauro (I2 de `produtos`)

## Posso começar quando

O PR de leitura de [F0](F0-dados-api-mock.md) estiver na `development`.

## Posso concluir quando

A busca chama o servidor página a página, “Carregar mais” acrescenta itens sem perder os anteriores, `filtrarProdutos` saiu da entidade e `e2e/busca.spec.js` passa.

## Caminhos

- [`pages/busca/ui/BuscaPage.jsx`](../../../frontend/src/pages/busca/ui/BuscaPage.jsx) e `ResultadosBusca.jsx`
- `entities/produto/lib/buscarPorTermo.js` e [`entities/produto/index.js`](../../../frontend/src/entities/produto/index.js)

## Faça e confira

1. **Faça:** troque a lista inteira filtrada no navegador por `listarProdutos({ termo, pagina: 1, limite: 25 })`, refeita quando o termo da URL mudar.
   **Confira:** na aba Network, buscar “nivel” gera `GET /api/produtos?termo=nivel&pagina=1&limite=25`.
2. **Faça:** mantenha o mínimo de 2 letras, os estados de carregando e erro e a mensagem de lista vazia.
   **Confira:** “a” mostra o aviso e não faz requisição.
3. **Faça:** “Carregar mais” pede a página seguinte e **acrescenta** os itens; o botão some quando a página vier com menos de 25.
   **Confira:** com o termo trocado no meio, a lista recomeça na página 1.
   **Pense:** onde guardar a página atual para que um novo termo a reinicie?
4. **Faça:** remova `filtrarProdutos` e seu export.
   **Confira:** `npm run lint` e `npm run build` passam sem import quebrado.

## Exemplo verificável da paginação

O seed tem só 11 produtos. Para provar a paginação sem criar dados, use um limite menor no teste manual:

```text
listarProdutos({ termo: 'broca', pagina: 1, limite: 2 }) → Broca 3 mm, Broca 4 mm
listarProdutos({ termo: 'broca', pagina: 2, limite: 2 }) → Broca 5 mm, Broca 6 mm
listarProdutos({ termo: 'broca', pagina: 3, limite: 2 }) → Broca 8 mm (1 item: o botão some)
```

A tela usa 25. Para a validação do plano com mais de 25 resultados, prefira no E2E responder a primeira página com `page.route` (25 itens) e conferir que “Carregar mais” pede `pagina=2` e mantém os itens. Criar 26 produtos no mock compartilhado muda os totais do #81 e a ordem do Início; se criar, inative todos no fim, conforme a [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário).

## Teste

`e2e/busca.spec.js`: “nível”, “nivel”, “000402” e “D2” encontram o Nível de Alumínio; “a” mostra o aviso de 2 letras; termo sem resultado mostra a lista vazia; com mais de 25 resultados (simulados como acima), “Carregar mais” pede `pagina=2` e mantém os itens da primeira página. Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

Um estado com a lista acumulada e outro com a página bastam. Não instale biblioteca de cache de requisições nem de rolagem infinita.
