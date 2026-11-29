# F11 — Histórico com produtos do histórico

**Cards:** #86, #88 · **Responsável:** João  
**Contrato:** [F11 e A.6](../../PLANO-V1-BLING.md#exercício-f11--histórico-com-produtos-do-histórico)  
**Função de API:** `listarProdutosMovimentados()` em `entities/movimentacao`, criada em [F0](F0-dados-api-mock.md)  
**Entrega para:** Mauro (I2 de `movimentacoes`) e Alexandre (UAT de produto inativo)

## Posso começar quando

O PR de demais rotas de F0 entregar `GET /movimentacoes/produtos` e o seed com movimentações que já tragam a cópia `produto: { id, sku, nome }`.

## Posso concluir quando

O filtro de produto lista só quem teve movimentação, as frases usam o nome gravado na operação, o link abre o Detalhe também de produto inativo e `e2e/historico.spec.js` passa.

## Caminhos

- [`pages/historico/ui/FiltrosHistorico.jsx`](../../../frontend/src/pages/historico/ui/FiltrosHistorico.jsx): hoje usa `listarProdutos({ incluirInativos: true })`
- [`pages/historico/ui/ListaHistorico.jsx`](../../../frontend/src/pages/historico/ui/ListaHistorico.jsx) e `entities/movimentacao/lib/frases.js`

## Faça e confira

1. **Faça:** no filtro de produto, troque o catálogo inteiro por `listarProdutosMovimentados()`.
   **Confira:** a lista do filtro tem só os produtos presentes no seed de movimentações, ordenados por nome.
2. **Faça:** confira que `fraseHistorico` lê `movimentacao.produto.nome` (a cópia) e não busca o produto atual.
   **Confira:** nenhuma chamada a `GET /produtos/{id}` aparece para montar as frases.
3. **Faça:** o link da frase leva a `/produtos/{id}` usando o `id` da cópia.
   **Confira:** o Detalhe de um produto inativo abre, porque `GET /produtos/{id}` também devolve inativos (A.4).
4. **Faça:** retire das frases qualquer referência a `origem` ou estorno que F1 ainda não tenha removido.

## Exemplo verificável com produto inativo

O contrato não tem reativação de produto. Por isso, não inative um produto do seed no mock compartilhado.

1. Como Márcia, crie um produto de teste com código exclusivo (pela API no próprio teste, com o `request` do Playwright, ou pela tela de [F6](../Tiago/F6-cadastrar-produto.md) se já existir), registre uma saída de 1 e inative-o.
2. Abra o Histórico.

```text
Esperado: a frase antiga continua com o nome do produto de teste;
o filtro de produto ainda lista esse produto;
o link abre o Detalhe sem erro 404.
```

Para repetir o cenário à mão com um produto do seed, como a Fita Métrica, use uma base descartável e depois restaure: pare o mock, rode `npm run mock:reset` e suba de novo. A Fita Métrica é usada por [F8](../Tiago/F8-avisos.md).

## Teste

`e2e/historico.spec.js`: o filtro de produto lista só produtos com movimentação; filtrar por um deles mostra só as frases dele; o produto de teste inativado continua nas frases antigas. Siga a [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário). Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

Troque a fonte do filtro e mantenha o restante da página. Não crie um cache local de produtos para “completar” as frases.
