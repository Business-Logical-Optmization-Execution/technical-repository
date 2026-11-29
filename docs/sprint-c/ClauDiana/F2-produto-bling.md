# F2 — Produto do Bling

**Cards:** #86, #88 · **Responsável:** ClauDiana  
**Contrato:** [F2 e A.4](../../PLANO-V1-BLING.md#exercício-f2--produto-do-bling)  
**Entrega para:** ClauDiana (F4, F7), João (F9, #81) e Tiago (#81, reposição)

## Posso começar quando

Agora, preparando as mudanças pelo exemplo de A.4. A branch parte do hash da [base comum](../Alexandre/00-base-comum.md), e a validação no navegador usa o PR de leitura de [F0 de João](../Joao/F0-dados-api-mock.md).

## Posso concluir quando

A entidade trabalha com uma localização em texto, reconhece saldo negativo, o selo “Negativo” tem texto e ícone, o cartão mostra o mínimo herdado e `e2e/produto.spec.js` passa. Conclua a mudança de formato do `CartaoProduto` **antes** de integrar a edição de [F7](F7-editar-inativar.md).

## Caminhos

- [`entities/produto/model/situacao.js`](../../../frontend/src/entities/produto/model/situacao.js): hoje `quantidade <= 0` vira `ZERADO`
- `entities/produto/lib/formatarLocalizacoes.js` e [`entities/produto/ui/SeloSituacao.jsx`](../../../frontend/src/entities/produto/ui/SeloSituacao.jsx)
- [`widgets/cartao-produto/ui/CartaoProduto.jsx`](../../../frontend/src/widgets/cartao-produto/ui/CartaoProduto.jsx)

## Faça e confira

1. **Faça:** troque `localizacoes` (lista) por `localizacao` (texto). Renomeie `formatarLocalizacoes` para `formatarLocalizacao`, atualize o `index.js` e quem a usa.
   **Confira:** o Detalhe do Nível de Alumínio mostra “D2”; produto com `localizacao: null` mostra o texto de ausência já usado no cartão, não “null”.
2. **Faça:** em `calcularSituacao`, acrescente `NEGATIVO` para quantidade menor que zero, antes de `ZERADO`; em `ordenarPorCriticidade`, ponha `NEGATIVO` antes de `ZERADO` e, em empate, ordene pelo nome e depois pelo ID, como o back faz em A.5.
   **Confira:**

```js
calcularSituacao({ quantidade: -1, estoqueMinimoEfetivo: 10 }) // 'NEGATIVO'
calcularSituacao({ quantidade: 0,  estoqueMinimoEfetivo: 10 }) // 'ZERADO'
calcularSituacao({ quantidade: 2,  estoqueMinimoEfetivo: 3 })  // 'BAIXO'
```

   **Pense:** quem mais chama `calcularSituacao` e passaria a deixar os negativos de fora? Procure no projeto e avise o dono daquela parte (por exemplo, a lista de zerados do Dashboard, de [Mauro](../Mauro/81-dashboard-e2e.md)).
3. **Faça:** no `SeloSituacao`, acrescente o selo de erro “Negativo”, com ícone e texto oculto “(estoque negativo)”.
   **Confira:** o selo é entendido sem cor: tem a palavra ou o texto oculto, e o ícone tem rótulo ou fica decorativo ao lado do texto.
4. **Faça:** no `CartaoProduto`, mostre a localização única. O “Padrão: N un.” para `estoqueMinimo: null` já existe no cartão; só confira que continua funcionando com o formato novo.
   **Confira:** a quantidade negativa aparece com sinal: “−1 un.”.

## Exemplos verificáveis

```text
Broca 5 mm (000103): "−1 un." · selo "Negativo" · mínimo "10 un."
Nível de Alumínio (000402): "D2" · selo "Baixo" · mínimo "3 un."
Mínimo herdado: com estoqueMinimo null e mínimo global 5 → "Padrão: 5 un."
```

No seed todos os produtos têm mínimo próprio. Para ver o mínimo herdado, use no teste a edição do mock (`PATCH /produtos/{id}` com `estoqueMinimo: null`, PR de demais rotas de F0) ou `page.route` só na leitura. Restaure o dado depois, porque F4 e #81 usam os mínimos do seed ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)).

## Teste

`e2e/produto.spec.js`: o Detalhe da Broca 5 mm mostra “−1 un.” e o selo “Negativo”; o do Nível de Alumínio mostra “D2” e o selo “Baixo”. Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

Mude as funções existentes da entidade; não crie um segundo modelo de produto para o Bling. A classificação do back (A.5) e a do front devem dar o mesmo resultado para o mesmo produto.
