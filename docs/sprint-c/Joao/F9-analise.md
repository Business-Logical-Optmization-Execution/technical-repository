# F9 — Análise de estoque

**Cards:** #86, #88 · **Responsável:** João  
**Contrato:** [F9 e A.5](../../PLANO-V1-BLING.md#exercício-f9--análise-de-estoque)  
**Função de API:** `listarAnaliseEstoque({ situacao })`, criada em [F0](F0-dados-api-mock.md)  
**Figma:** TL14 (`3:41693`), sem as colunas de Portal e Bling  
**Entrega para:** Mauro (I2 de `analise-estoque`) e Alexandre (UAT)

## Posso começar quando

O PR de demais rotas de F0 entregar `GET /analise-estoque`. Para validar o selo “Negativo”, [F2 de ClauDiana](../ClauDiana/F2-produto-bling.md) precisa estar na `development`; a página pode ser montada antes.

## Posso concluir quando

Rota `/analise` só para Admin, item de menu no lugar de Divergências, filtros guardados na URL, tabela com os cinco campos, três estados e `e2e/analise.spec.js` passando.

## Caminhos

- `pages/analise-estoque/` (nova)
- [`widgets/cabecalho/config/itensMenu.js`](../../../frontend/src/widgets/cabecalho/config/itensMenu.js) e `shared/config/rotas.js`

## Faça e confira

1. **Faça:** crie a rota `/analise` dentro de `ExigeAdmin` e o item “Análise de estoque” com selo ADMIN.
   **Confira:** Ronaldo vê “Acesso negado” ao abrir `/analise`; Márcia vê a página.
2. **Faça:** use o texto “Produtos do Bling com número inválido ou abaixo do mínimo. Resolva do mais crítico para o menos crítico.”.
   **Divergência com o brief:** a tela antiga de Divergências do brief tem outro texto e os filtros “Diferentes do Bling” e “Não encontrados no Bling”. Siga o plano: o texto acima e os filtros do passo 4.
3. **Faça:** monte a tabela: Produto (código – nome, link para o Detalhe) · Localização · Quantidade · Mínimo · Situação (selo). Use a ordem que o back devolve.
   **Confira:** o React não reordena nem reclassifica; a regra é de A.5. Em empate, o back já ordena pelo nome e depois pelo ID ([decisões de contrato](../README.md#decisões-de-contrato)); não reordene no front.
4. **Faça:** filtros como etiquetas “Todos”, “Negativos”, “Zerados” e “Baixo estoque”, guardados em `?situacao=` na URL e enviados à função de API.
   **Confira:** recarregar a página mantém o filtro escolhido.
   **Pense:** qual página do projeto já guarda filtros na URL e pode servir de exemplo?
5. **Faça:** estados de carregando, erro com “Tentar de novo” e vazio “Nenhum produto com número inválido agora.”.

## Exemplo verificável do filtro

```text
listarAnaliseEstoque({ situacao: 'NEGATIVO' }) → [ Broca 5 mm, quantidade -1 ]
listarAnaliseEstoque({ situacao: 'ZERADO' })   → [ Broca 4 mm, Broca 6 mm ]   (empate desfeito pelo nome)
listarAnaliseEstoque()                          → 8 itens: 1 negativo, 2 zerados e 5 baixos
```

O selo da Broca 5 mm mostra o texto “Negativo”, não só a cor.

## Teste

`e2e/analise.spec.js`: o filtro “Negativos” mostra só a Broca 5 mm; recarregar mantém o filtro; o nome do produto leva ao Detalhe. Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

`useSearchParams` do `react-router-dom` e os componentes de `shared/ui` resolvem filtros e tabela. Não adicione biblioteca de tabela.
