# F3 — Busca no back

**Cards:** #86, #88 · **Responsável:** João  
**Contrato:** [F3 e A.4](../../PLANO-V1-BLING.md#exercício-f3--busca-no-back)  
**Entrega para:** Alexandre (cenário de busca da UAT) e Mauro (I2 de `produtos`)

Com um catálogo grande, filtrar no navegador deixa de servir. A busca passa a ser feita no servidor, página por página, e "Carregar mais" acrescenta a próxima página.

## Posso começar quando

O PR de leitura de [F0](F0-dados-api-mock.md) estiver na `development`.

## Posso concluir quando

A busca chama o servidor página por página, "Carregar mais" acrescenta itens sem perder os anteriores, `filtrarProdutos` saiu da entidade e `e2e/busca.spec.js` passa.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Joao/F3-busca.md. Vou fazer o exercício F3."* |
| Enunciado guiado | *"Enunciado do exercício F3."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do F3."* |
| Dica | *"Dica para o passo 3 do F3, sem mostrar a resposta."* |
| Travei | *"Travei no passo 2 do F3. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F3."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Modificar | `src/pages/busca/ui/BuscaPage.jsx` e `src/pages/busca/ui/ResultadosBusca.jsx` |
| Deletar | `src/entities/produto/lib/buscarPorTermo.js` |
| Modificar | `src/entities/produto/index.js` (tirar o export de `filtrarProdutos`) |
| Criar | `e2e/busca.spec.js` |
| Usar sem mudar | `listarProdutos` em `src/entities/produto/api/produtoApi.js` e `useRequisicao` em `src/shared/lib/` |

## Regras

**R1. Busca no servidor.** `listarProdutos({ termo, pagina, limite: 25 })`, refeita quando o termo da URL (`?q=`) mudar.

**R2. Carregar mais.** Pede a página seguinte e **acrescenta** os itens. O botão some quando a página vier com menos de 25.

**R3. Termo novo recomeça.** Trocar o termo volta para a página 1 e limpa a lista.

**R4. Regras de tela mantidas.** Mínimo de 2 letras (sem requisição antes disso), mensagem de lista vazia, carregando e erro.

## Passo a passo

**1. Primeira página (R1).** Troque a lista inteira filtrada no navegador pela chamada ao servidor.

```json
{ "acao": "buscar nivel", "networkRequest": "GET /api/produtos?termo=nivel&pagina=1&limite=25" }
```

**2. Regras de tela (R4).** Confira: "a" mostra o aviso de 2 letras e não faz requisição.

**3. Carregar mais (R2, R3).** Guarde a página atual e a lista acumulada. Pense: onde guardar a página para que um termo novo a reinicie?

```json
[ { "chamada": "listarProdutos({ termo: 'broca', pagina: 1, limite: 2 })", "itens": ["Broca 3 mm", "Broca 4 mm"] },
  { "chamada": "listarProdutos({ termo: 'broca', pagina: 2, limite: 2 })", "itens": ["Broca 5 mm", "Broca 6 mm"] },
  { "chamada": "listarProdutos({ termo: 'broca', pagina: 3, limite: 2 })", "itens": ["Broca 8 mm"], "botao": "some" } ]
```

O seed tem só 11 produtos; use `limite: 2` no teste manual para ver a paginação. A tela usa 25.

**4. Remover `filtrarProdutos`.** Apague o arquivo e o export.

```json
npm run lint
npm run build
```

**5. Teste `e2e/busca.spec.js`.**

| Cenário | Confira |
|---|---|
| "nível", "nivel", "000402" e "D2" | Acham o Nível de Alumínio |
| "a" | Aviso de 2 letras |
| Termo sem resultado | Mensagem de lista vazia |
| Mais de 25 resultados | "Carregar mais" pede `pagina=2` e mantém os itens da página 1 |

Para o último cenário, responda a primeira página com `page.route` (25 itens), sem criar 26 produtos no mock compartilhado ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)).

## Alternativa simples

Um estado com a lista acumulada e outro com a página bastam. Não instale biblioteca de cache ou de rolagem infinita.
