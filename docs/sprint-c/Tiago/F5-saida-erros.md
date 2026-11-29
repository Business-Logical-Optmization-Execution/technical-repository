# F5 — Saída e erros do Bling

**Cards:** #86, #88 · **Responsável:** Tiago  
**Contrato:** [F5, A.1 e A.6](../../PLANO-V1-BLING.md#exercício-f5--saída-e-erros-do-bling)  
**Entrega para:** Alexandre (B6 devolve o `resultado` que esta tela lê), Mauro (I2 de `movimentacoes`) e UAT

Agora a movimentação depende de um terceiro, o Bling. Os erros dele precisam de mensagem própria, não podem apagar o que a pessoa digitou e, principalmente, a tela **nunca** pode oferecer reenvio quando a escrita pode já ter sido aplicada.

## Posso começar quando

A fatia de movimentações do PR 2 de [F0](../Joao/F0-dados-api-mock.md) estiver na `development`. Os casos de erro são simulados no teste e não esperam o Spring.

## Posso concluir quando

Saída só tem Avaria e Outro, o modal usa `obterMensagemErro`, os dados sobrevivem a qualquer erro, "Tentar de novo" só aparece quando nada foi lançado, o 201 com aviso é tratado como sucesso e `e2e/movimentacoes.spec.js` passa.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Tiago/F5-saida-erros.md. Vou fazer o exercício F5."* |
| Enunciado guiado | *"Enunciado do exercício F5."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do F5."* |
| Dica | *"Dica para decidir a ação pelo resultado no passo 3 do F5, sem mostrar a resposta."* |
| Travei | *"Travei no passo 5 do F5. O teste deu este erro: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F5."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Modificar | `src/entities/movimentacao/config/motivos.js` (`MOTIVOS_SAIDA`) |
| Modificar | `src/features/registrar-movimentacao/ui/ModalConfirmarMovimentacao.jsx` (hoje lê `erro.response?.data?.mensagem`; erros de campo fecham o modal e os demais mostram "Tentar de novo") |
| Modificar | `src/features/registrar-movimentacao/model/useConfirmacaoMovimentacao.js` e `useRegistrarMovimentacao.js` |
| Criar | `e2e/movimentacoes.spec.js` |
| Usar sem mudar | `obterMensagemErro` e `obterErrosDeCampo` em `src/shared/api/erros.js`; `useToast` de `src/shared/ui` |

## Regras

**R1. Motivos.** Só `AVARIA` ("Avaria") e `OUTRO` ("Outro"); "Outro" continua exigindo descrição.

**R2. Mensagem.** O modal usa `obterMensagemErro`, não `erro.response.data` direto.

**R3. Formato das respostas (A.1).**

```json
{ "NAO_APLICADO": "erro (catch): status de A.1 (422, 400, 429, 503...), erros[] e resultado",
  "INCERTO": "erro (catch): 503 (tempo esgotado), resultado e produtoId",
  "PARCIAL": "sucesso (then): 201 com id null e aviso; o Bling lançou, o histórico do Portal não gravou",
  "semResposta": "erro sem response: tratar como INCERTO" }
```

Decida pelo campo `resultado` e pela ausência de resposta, não pelo número do status: um 503 pode ser `NAO_APLICADO` (conexão recusada) ou `INCERTO` (tempo esgotado).

**R4. Ação por caso.**

| Situação | Mensagem | Ação |
|---|---|---|
| 422 de regra ou `NAO_APLICADO` | A do back | "Tentar de novo" ou voltar e corrigir |
| `INCERTO` (503) | A do back | Conferir o saldo no Detalhe; **sem** reenvio |
| POST sem resposta | "Não foi possível confirmar se a movimentação foi registrada. Seus dados foram mantidos; confira a quantidade no Detalhe." | Conferir o saldo; **sem** reenvio |
| 201 com `aviso` (`PARCIAL`) | A `aviso.mensagem`, com a quantidade de `quantidadeDepois` | Fecha o modal como sucesso; **sem** reenvio |

**R5. Dados preservados.** Tipo, quantidade, motivo e observação continuam no modal em todo erro.

**R6. Divergência com o brief.** O brief oferece "Tentar de novo" no erro de rede (estado do modal e "Não foi possível registrar. Seus dados foram mantidos."). Para POST sem resposta, vale o A.1: a escrita pode ter sido aplicada. "Tentar de novo" continua valendo para leituras e para `NAO_APLICADO`.

## Passo a passo

**1. Motivos (R1).** Confira: a saída oferece só Avaria e Outro.

**2. Mensagem (R2).** Troque a leitura direta por `obterMensagemErro`. Pense: `obterMensagemErro` devolve "Tente de novo" quando não há resposta. Por que essa frase serve para uma leitura e não para este POST?

**3. Ação pelo resultado (R3, R4).** Crie uma função pequena que olha `erro.response?.data?.resultado` e a ausência de `erro.response`. Exemplos do que a tela recebe:

```json
[ { "status": 422, "corpo": { "status": 422, "mensagem": "Não dá para tirar 100 un.: a quantidade atual é 2 un.", "erros": [], "resultado": "NAO_APLICADO" }, "tela": "Tentar de novo ou corrigir" },
  { "status": 503, "corpo": { "status": 503, "mensagem": "O Bling não confirmou o lançamento. Confira a quantidade antes de registrar de novo.", "erros": [], "resultado": "INCERTO", "produtoId": 6423817762 }, "tela": "conferir, sem reenvio" },
  { "status": 201, "corpo": { "id": null, "quantidadeDepois": 1, "aviso": { "resultado": "PARCIAL", "mensagem": "Lançado no Bling, mas o histórico do Portal não foi gravado. Não registre de novo." } }, "tela": "sucesso com o aviso" } ]
```

Pense: onde o hook precisa olhar o `aviso`, no sucesso ou no erro?

**4. Dados preservados (R5).** Confira: depois do erro, "Voltar" mostra o formulário preenchido.

**5. Teste `e2e/movimentacoes.spec.js`.** O produto precisa carregar normalmente antes; por isso **não** use `MOCK_FALHA_BLING`, que derruba também a leitura. Abra o Detalhe com o mock normal e só então intercepte com `page.route` as chamadas a `/api/movimentacoes`: responda à de método POST com o caso do cenário e deixe as demais seguirem.

| Cenário | Confira |
|---|---|
| Entrada de 5 no Nível | Toast com "7 un." |
| Saída de 100 | Botão bloqueado |
| Motivo da saída | Só Avaria e Outro |
| POST responde `NAO_APLICADO` | Mensagem do back, "Tentar de novo", dados mantidos |
| POST responde `INCERTO` ou é abortado | Orientação de conferir, sem botão de reenvio |
| POST responde 201 com `aviso` | Mensagem do aviso, sem reenvio |

A entrada muda o saldo usado por F2, F4 e #81: no fim, ajuste de volta para 2 ou use um produto criado no cenário ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)).

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

Uma função pequena que decide a ação pelo `resultado`. Não crie biblioteca de repetição automática.
