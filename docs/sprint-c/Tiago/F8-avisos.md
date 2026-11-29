# F8 — Avisos de falta

**Cards:** #86, #88 · **Responsável:** Tiago  
**Contrato:** [F8 e A.7](../../PLANO-V1-BLING.md#exercício-f8--avisos-de-falta) · checklist do exercício 4.1 do [`PLANO-FRONTEND.md`](../../PLANO-FRONTEND.md), com o ID do produto do Bling  
**Figma:** `3:41399`  
**Entrega para:** Alexandre (B8 responde as mesmas rotas no Spring), Mauro (I2 de `avisos-falta`) e UAT

Um widget que reage a uma ação de outra parte da tela: o Operador avisa que um produto acabou, e o Administrador vê o aviso no Início e o resolve. Tiago cria as três funções de API da entidade `aviso-falta` e as telas; João mantém as rotas no mock.

## Posso começar quando

Alexandre anunciar a [base comum](../Alexandre/00-base-comum.md): a branch parte desse hash. As funções e as telas podem ser escritas contra as rotas de avisos que já existem no `server.cjs`; a validação final espera a fatia de avisos do PR 2 de [F0](../Joao/F0-dados-api-mock.md), que coloca os avisos com IDs do Bling.

## Posso concluir quando

`listarAvisos`, `criarAviso` e `resolverAviso` existem e foram testadas contra as rotas de João; o modal, o widget do Início e o botão de resolver seguem o checklist; `e2e/avisos.spec.js` passa.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, docs/PLANO-FRONTEND.md (exercício 4.1), frontend/CLAUDE.md e docs/sprint-c/Tiago/F8-avisos.md. Vou fazer o exercício F8."* |
| Enunciado guiado | *"Enunciado do exercício F8."* |
| Enunciado de um passo | *"Enunciado guiado do passo 4 do F8."* |
| Dica | *"Dica para recarregar o widget depois de resolver, no passo 5 do F8, sem mostrar a resposta."* |
| Travei | *"Travei no passo 2 do F8. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F8."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Criar | `src/entities/aviso-falta/api/avisoFaltaApi.js` e exportar em `src/entities/aviso-falta/index.js` |
| Criar | `src/features/avisar-falta/ui/ModalAvisarFalta.jsx` (+ `.module.css`) e exportar no `index.js` |
| Criar | `src/features/resolver-aviso/ui/BotaoResolverAviso.jsx` e exportar no `index.js` |
| Criar | `src/widgets/avisos-falta/ui/AvisosFalta.jsx` (+ `.module.css`) e exportar no `index.js` |
| Modificar | `src/pages/produto-detalhe/ui/ProdutoDetalhePage.jsx` (habilitar "Avisar que está em falta") |
| Modificar | `src/pages/inicio/ui/InicioPage.jsx` (widget abaixo do baixo estoque) |
| Criar | `e2e/avisos.spec.js` |
| Usar como modelo | `src/entities/produto/api/produtoApi.js` |
| Não mexer | `mock/server.cjs` (rotas de João) |

## Regras

**R1. Funções da entidade.** `listarAvisos(filtros)`, `criarAviso(dados)` e `resolverAviso(id)`, no padrão de `produtoApi.js`, para `GET /avisos-falta?status=ABERTO`, `POST /avisos-falta` e `PATCH /avisos-falta/{id}/resolver`.

**R2. Autor.** O `usuarioId` do corpo é sempre o do usuário logado: o Spring responde 400 se ele divergir do `X-Usuario-Id` (A.2).

**R3. Modal.** "Avisar que está em falta": produto (código – nome), "Observação (opcional)" com o placeholder "Ex.: acabou na prateleira, cliente pediu 3", "Cancelar" e "Enviar aviso".

**R4. Toast pelo `somado`.** "Aviso enviado ao responsável." ou, com `somado: true`, "Já existe um aviso aberto para este produto. Seu aviso foi somado.".

**R5. Widget.** No Início, abaixo do baixo estoque, título "Avisos de falta"; cada linha com produto, quem avisou, quando e a observação; "+1 pessoa avisou" quando `quantidadeAvisos > 1`; nome leva ao Detalhe; vazio "Nenhum aviso de falta aberto.".

**R6. Resolver.** Só Admin vê "Marcar como resolvido"; ao resolver, a linha some e aparece "Aviso marcado como resolvido.". O widget recarrega a lista sem recarregar a página.

**R7. Inativo.** `POST` para produto inativo responde 422; a mensagem aparece no modal.

## Passo a passo

**1. Funções (R1, R2).** Confira contra o mock de João, cada chamada com o usuário logado:

```json
[ { "logado": "Valdir (4)", "chamada": "listarAvisos({ status: 'ABERTO' })", "resposta": "lista; cada aviso traz produto { id, sku, nome }" },
  { "logado": "Valdir (4)", "chamada": "criarAviso({ produtoId: 6423817761, usuarioId: 4 })", "resposta": { "status": 201, "somado": false } },
  { "logado": "Ronaldo (3)", "chamada": "criarAviso({ produtoId: 6423817761, usuarioId: 3 })", "resposta": { "status": 200, "somado": true, "quantidadeAvisos": 2 } },
  { "logado": "Márcia (1)", "chamada": "resolverAviso(idDoAviso)", "resposta": { "status": "RESOLVIDO" } },
  { "logado": "Valdir (4)", "chamada": "criarAviso({ produtoId: 6423817761, usuarioId: 4 })", "resposta": { "status": 201, "somado": false } } ]
```

**2. Modal e botão no Detalhe (R3, R7).** Habilite o botão (hoje "Em breve") e abra o modal.

**3. Toast (R4).** Pense: quem decide qual toast mostrar, a tela ou o campo que a API devolve?

**4. Widget (R5).**

```json
{ "aviso": { "id": 1, "status": "ABERTO", "observacao": "acabou na prateleira", "quantidadeAvisos": 2, "criadoEm": "2026-11-28T10:15:00",
             "produto": { "id": 6423817761, "sku": "000401", "nome": "Fita Métrica 5 m" }, "usuario": { "id": 4, "nome": "Valdir" } },
  "linha": "000401 – Fita Métrica 5 m · avisado por Valdir, hoje 10:15 · \"acabou na prateleira\" · +1 pessoa avisou" }
```

**5. Resolver (R6).** Confira: a linha some sem recarregar a página.

**6. Teste `e2e/avisos.spec.js`.**

| Cenário | Confira |
|---|---|
| Valdir avisa falta da Fita Métrica | Toast "Aviso enviado ao responsável." |
| Segundo aviso | Toast de aviso somado |
| Márcia no Início | Vê o aviso, resolve, a linha some |

O teste depende da Fita Métrica e do Valdir ativos; pela [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário), nenhum outro teste os altera. Resolva o aviso no fim para não deixar aviso aberto para a próxima execução. A concorrência real é testada por [Alexandre em B8](../Alexandre/B8-avisos.md).

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

Três funções de uma linha com `http` e `useRequisicao` no widget. Não crie estado global para avisos.
