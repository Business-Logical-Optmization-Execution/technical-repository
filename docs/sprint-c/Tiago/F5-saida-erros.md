# F5 — Saída e erros do Bling

**Cards:** #86, #88 · **Responsável:** Tiago  
**Contrato:** [F5, A.1 e A.6](../../PLANO-V1-BLING.md#exercício-f5--saída-e-erros-do-bling)  
**Entrega para:** Alexandre (B6 devolve o `resultado` que esta tela lê), Mauro (I2 de `movimentacoes`) e UAT

## Posso começar quando

O PR de demais rotas de [F0](../Joao/F0-dados-api-mock.md) estiver na `development`. Os casos de erro são simulados no teste e não esperam o Spring.

## Posso concluir quando

Saída só tem Avaria e Outro, o modal usa `obterMensagemErro`, os dados digitados sobrevivem a qualquer erro, “Tentar de novo” só aparece quando o back confirmou que nada foi lançado e `e2e/movimentacoes.spec.js` passa.

## Caminhos

- [`entities/movimentacao/config/motivos.js`](../../../frontend/src/entities/movimentacao/config/motivos.js): hoje tem cinco motivos
- [`features/registrar-movimentacao/ui/ModalConfirmarMovimentacao.jsx`](../../../frontend/src/features/registrar-movimentacao/ui/ModalConfirmarMovimentacao.jsx): hoje lê `erro.response?.data?.mensagem`; erros de campo fecham o modal, e qualquer outro erro mostra “Tentar de novo”
- `features/registrar-movimentacao/model/useConfirmacaoMovimentacao.js` e [`shared/api/erros.js`](../../../frontend/src/shared/api/erros.js)

## Faça e confira

1. **Faça:** deixe só `AVARIA` (“Avaria”) e `OUTRO` (“Outro”) em `MOTIVOS_SAIDA`; “Outro” continua exigindo descrição.
   **Confira:** o seletor de motivo da saída mostra só as duas opções.
2. **Faça:** no modal, troque a leitura direta de `erro.response.data` por `obterMensagemErro`.
3. **Faça:** decida a ação pelo `resultado` do envelope de A.1:

| Situação | Mensagem | Ação oferecida |
|---|---|---|
| 422 de regra ou `resultado: "NAO_APLICADO"` | A do back | “Tentar de novo” ou voltar e corrigir |
| `resultado: "INCERTO"` (503) | A do back | Conferir o saldo no Detalhe; **sem** reenvio |
| **201** com `aviso` (`PARCIAL`) | A `aviso.mensagem` no lugar do toast normal, com a quantidade de `quantidadeDepois` | Fecha o modal como sucesso; **sem** reenvio |
| POST sem resposta (rede ou timeout) | “Não foi possível confirmar se a movimentação foi registrada. Seus dados foram mantidos; confira a quantidade no Detalhe.” | Conferir o saldo; **sem** reenvio |

   **Confira:** em nenhum caso incerto aparece um botão que repete o POST.
   **Pense:** `obterMensagemErro` devolve “Tente de novo” quando não há resposta. Por que essa frase está certa para uma leitura e errada aqui?
4. **Faça:** preserve tipo, quantidade, motivo e observação no modal em todos os erros.
   **Confira:** depois do erro, “Voltar” mostra o formulário preenchido.

## Divergência com o brief

O brief oferece “Tentar de novo” no erro de rede: no estado de erro do modal e na mensagem “Não foi possível registrar. Seus dados foram mantidos.”. Para POST sem resposta, siga o A.1 do plano: a escrita pode ter sido aplicada, então a tela orienta a conferência e não oferece reenvio. “Tentar de novo” continua valendo para leituras e para `NAO_APLICADO`.

## Formato das respostas

Decidido em 28/11 ([A.1](../../PLANO-V1-BLING.md#a1-formato-de-erro); resumo nas [decisões de contrato](../README.md#decisões-de-contrato)):

```text
NAO_APLICADO → erro (catch): status de A.1 (422, 400, 429, 503...), erros[] e resultado
INCERTO      → erro (catch): 503 (tempo esgotado), resultado e produtoId
PARCIAL      → sucesso (then): 201 com id: null e aviso; o Bling lançou, o histórico do Portal não gravou
Sem resposta → erro sem response: tratar como INCERTO
```

**Pense:** onde o seu hook precisa olhar o `aviso`, no sucesso ou no erro?

Decida pelo campo `resultado` e pela ausência de resposta, não pelo número do status: um 503 pode ser `NAO_APLICADO` (conexão recusada) ou `INCERTO` (tempo esgotado).

## Testar a falha só no POST

O produto precisa carregar normalmente antes; por isso **não** use `MOCK_FALHA_BLING`, que derruba também a leitura.

No teste, abra o Detalhe com o mock normal e só então intercepte com `page.route` as chamadas a `/api/movimentacoes`: responda à de método POST com o erro do cenário e deixe as demais seguirem. Escreva um cenário para `NAO_APLICADO` (com “Tentar de novo”), outro para `INCERTO` ou para a requisição abortada (sem reenvio) e um para o 201 com `aviso` (mensagem do aviso, sem reenvio). No corpo simulado, use o formato de A.1 mostrado acima. O `page.route` prova a tela; a escrita real é testada em I2.

## Teste

`e2e/movimentacoes.spec.js`: entrada de 5 no Nível de Alumínio mostra o toast com “7 un.”; saída de 100 bloqueia o botão; o motivo só oferece Avaria e Outro; os dois cenários de falha no POST acima.

A entrada muda o saldo usado por F2, F4 e #81: no fim, faça um ajuste de volta para 2 ou use um produto criado no cenário ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)). Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

Uma função pequena que olha `erro.response?.data?.resultado` e a ausência de `erro.response` decide a ação. Não crie biblioteca de repetição automática.
