# F2 — Produto do Bling

**Cards:** #86, #88 · **Responsável:** ClauDiana  
**Contrato:** [F2 e A.4](../../PLANO-V1-BLING.md#exercício-f2--produto-do-bling)  
**Entrega para:** ClauDiana (F4, F7), João (F9, #81) e Tiago (#81, reposição)

O produto mudou de forma: a localização virou um texto só, o saldo pode ser negativo e o mínimo pode ser herdado. O ajuste fica concentrado na entidade `produto`, e as telas que a usam nem percebem.

## Posso começar quando

Agora, preparando as mudanças pelo exemplo de A.4. A branch parte do hash da [base comum](../Alexandre/00-base-comum.md), e a validação no navegador usa o PR de leitura de [F0](../Joao/F0-dados-api-mock.md).

## Posso concluir quando

A entidade trabalha com uma localização em texto, reconhece saldo negativo, o selo "Negativo" tem texto e ícone, o cartão mostra o mínimo herdado e `e2e/produto.spec.js` passa. Termine F2 **antes** de integrar a edição de [F7](F7-editar-inativar.md): os dois mexem no `CartaoProduto`.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/ClauDiana/F2-produto-bling.md. Vou fazer o exercício F2."* |
| Enunciado guiado | *"Enunciado do exercício F2."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do F2."* |
| Dica | *"Dica para o passo 3 do F2, sem mostrar a resposta."* |
| Travei | *"Travei no passo 1 do F2. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F2."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Modificar | `src/entities/produto/model/situacao.js` (`calcularSituacao` e `ordenarPorCriticidade`) |
| Criar | `src/entities/produto/lib/formatarLocalizacao.js` |
| Deletar | `src/entities/produto/lib/formatarLocalizacoes.js` |
| Modificar | `src/entities/produto/index.js` (exports novos) |
| Modificar | `src/entities/produto/ui/SeloSituacao.jsx` (selo "Negativo") |
| Modificar | `src/widgets/cartao-produto/ui/CartaoProduto.jsx` e quem usava `formatarLocalizacoes` |
| Criar | `e2e/produto.spec.js` |

## Regras

**R1. Localização é texto.** `localizacoes` (lista) vira `localizacao` (texto ou `null`). A função passa a se chamar `formatarLocalizacao`.

**R2. Situações.** `NEGATIVO` se `quantidade < 0` (antes de `ZERADO`); `ZERADO` se `== 0`; `BAIXO` se `0 < quantidade <= estoqueMinimoEfetivo`; senão `OK`. Em `ordenarPorCriticidade`, `NEGATIVO` vem antes de `ZERADO`; em empate, nome e depois ID (como A.5).

**R3. Selo sem depender de cor.** "Negativo" com variante de erro, ícone e texto oculto "(estoque negativo)".

**R4. Cartão.** Mostra a localização única; quantidade com sinal ("−1 un."); "Padrão: N un." quando `estoqueMinimo` é `null` (isso já existe: confira que continua).

## Passo a passo

**1. Localização (R1).** Renomeie a função, atualize o `index.js` e quem a usa. Confira: o Detalhe do Nível mostra "D2"; produto sem localização mostra o texto de ausência do cartão, não "null".

**2. Situações (R2).**

```json
[ { "entrada": { "quantidade": -1, "estoqueMinimoEfetivo": 10 }, "calcularSituacao": "NEGATIVO" },
  { "entrada": { "quantidade": 0, "estoqueMinimoEfetivo": 10 }, "calcularSituacao": "ZERADO" },
  { "entrada": { "quantidade": 2, "estoqueMinimoEfetivo": 3 }, "calcularSituacao": "BAIXO" },
  { "entrada": { "quantidade": 15, "estoqueMinimoEfetivo": 5 }, "calcularSituacao": "OK" } ]
```

Pense: quem mais chama `calcularSituacao` e passaria a deixar os negativos de fora? Procure no projeto e avise o dono (por exemplo, a lista de zerados do Dashboard, de [Mauro](../Mauro/81-dashboard-e2e.md)).

**3. Selo (R3).** Confira com o filtro de escala de cinza do DevTools: o estado continua legível pelo texto.

**4. Cartão (R4).**

```json
[ { "produto": "Broca Aço Rápido 5 mm (000103)", "mostra": { "quantidade": "−1 un.", "selo": "Negativo", "minimo": "10 un." } },
  { "produto": "Nível de Alumínio 60 cm (000402)", "mostra": { "localizacao": "D2", "selo": "Baixo", "minimo": "3 un." } },
  { "produto": "com estoqueMinimo null e global 5", "mostra": { "minimo": "Padrão: 5 un." } } ]
```

No seed todos têm mínimo próprio. Para ver o herdado, edite um produto pelo mock (`PATCH /produtos/{id}` com `estoqueMinimo: null`) e restaure depois ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)).

**5. Teste `e2e/produto.spec.js`.**

| Cenário | Confira |
|---|---|
| Detalhe da Broca 5 mm | "−1 un." e selo "Negativo" |
| Detalhe do Nível | "D2" e selo "Baixo" |

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

Mude as funções da entidade; não crie um segundo modelo de produto. A classificação do front e a do back (A.5) devem dar o mesmo resultado.
