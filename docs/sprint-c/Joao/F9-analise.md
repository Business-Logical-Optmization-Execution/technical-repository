# F9 — Análise de estoque

**Cards:** #86, #88 · **Responsável:** João  
**Contrato:** [F9 e A.5](../../PLANO-V1-BLING.md#exercício-f9--análise-de-estoque)  
**Figma:** TL14 (`3:41693`), sem as colunas de Portal e Bling  
**Entrega para:** Mauro (I2 de `analise-estoque`) e Alexandre (UAT)

Uma tela nova, só para Administrador, que lista os produtos com número inválido ou abaixo do mínimo, do mais crítico para o menos crítico, com filtros guardados na URL.

## Posso começar quando

A fatia de análise do PR 2 de [F0](F0-dados-api-mock.md) entregar `GET /analise-estoque` e `listarAnaliseEstoque`. Para validar o selo "Negativo", [F2](../ClauDiana/F2-produto-bling.md) precisa estar na `development`; a página pode ser montada antes.

## Posso concluir quando

Rota `/analise` só para Admin, item de menu no lugar de Divergências, filtros na URL, tabela com os cinco campos, três estados e `e2e/analise.spec.js` passando.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Joao/F9-analise.md. Vou fazer o exercício F9."* |
| Enunciado guiado | *"Enunciado do exercício F9."* |
| Enunciado de um passo | *"Enunciado guiado do passo 4 do F9."* |
| Dica | *"Dica para guardar o filtro na URL no passo 4 do F9, sem mostrar a resposta."* |
| Travei | *"Travei no passo 3 do F9. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F9."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Criar | `src/pages/analise-estoque/index.js` e `src/pages/analise-estoque/ui/AnaliseEstoquePage.jsx` (+ `.module.css`) |
| Modificar | `src/app/router/router.jsx` (rota dentro de `ExigeAdmin`) |
| Modificar | `src/shared/config/rotas.js` (`analise: '/analise'`) |
| Modificar | `src/widgets/cabecalho/config/itensMenu.js` (item "Análise de estoque") |
| Criar | `e2e/analise.spec.js` |
| Usar sem mudar | `listarAnaliseEstoque` (F0), `SeloSituacao` (F2), `Tabela` e `GrupoOpcoes` de `src/shared/ui` |

## Regras

**R1. Acesso.** Rota `/analise` só para Admin; item "Análise de estoque" com selo ADMIN, no lugar de Divergências.

**R2. Texto.** "Produtos do Bling com número inválido ou abaixo do mínimo. Resolva do mais crítico para o menos crítico." O brief (tela de Divergências) tem outro texto e filtros "Diferentes do Bling"; siga o plano.

**R3. Ordem do back.** A tela não reordena nem reclassifica: a regra é de A.5 (empate pelo nome e ID, já resolvido no back).

**R4. Filtros na URL.** Etiquetas "Todos", "Negativos", "Zerados" e "Baixo estoque", guardadas em `?situacao=` e enviadas à função de API. Recarregar mantém o filtro.

**R5. Tabela.** Produto (código – nome, link para o Detalhe) · Localização · Quantidade · Mínimo · Situação (selo com texto, não só cor).

**R6. Estados.** Carregando; erro com "Tentar de novo"; vazio "Nenhum produto com número inválido agora.".

## Passo a passo

**1. Rota e menu (R1).** Confira: Ronaldo vê "Acesso negado" em `/analise`; Márcia vê a página.

**2. Página com a lista (R2, R3).**

```json
{ "chamada": "listarAnaliseEstoque()", "resultado": "8 itens: 1 negativo, 2 zerados e 5 baixos",
  "primeiros": ["Broca Aço Rápido 5 mm", "Broca Aço Rápido 4 mm", "Broca Aço Rápido 6 mm", "Broca Aço Rápido 8 mm"] }
```

**3. Tabela (R5).** Use o `Tabela` de `shared/ui` e o `SeloSituacao` da entidade produto.

**4. Filtros (R4).** Pense: qual página do projeto já guarda filtros na URL e pode servir de exemplo?

```json
[ { "url": "/analise?situacao=NEGATIVO", "chamada": "listarAnaliseEstoque({ situacao: 'NEGATIVO' })", "itens": ["Broca Aço Rápido 5 mm"] },
  { "url": "/analise?situacao=ZERADO", "chamada": "listarAnaliseEstoque({ situacao: 'ZERADO' })", "itens": ["Broca Aço Rápido 4 mm", "Broca Aço Rápido 6 mm"] } ]
```

**5. Estados (R6).** Simule o erro com `MOCK_FALHA_BLING=503` (veja o passo 6 do F0).

**6. Teste `e2e/analise.spec.js`.**

| Cenário | Confira |
|---|---|
| Filtro "Negativos" | Só a Broca 5 mm |
| Recarregar a página | O filtro continua |
| Clicar no nome | Abre o Detalhe |

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

`useSearchParams` do `react-router-dom` e os componentes de `shared/ui` resolvem filtros e tabela. Não adicione biblioteca de tabela.
