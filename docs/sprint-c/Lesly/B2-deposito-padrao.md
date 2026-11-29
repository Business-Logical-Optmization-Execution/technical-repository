# B2 — Depósito padrão

**Card:** #96 · **Responsável:** Lesly  
**Contrato:** [B2](../../PLANO-V1-BLING.md#exercício-b2--depósito-padrão)  
**Entrega para:** B4, B5, B6 e I1

O saldo do Bling é por depósito, e o Portal sempre usa o depósito marcado como padrão na conta. O back descobre esse depósito no Bling e guarda em memória, porque ele quase nunca muda.

## Posso começar quando

B1 listar depósitos do mock.

## Posso concluir quando

O service escolhe o depósito com `padrao: true` entre os ativos, usa o valor guardado nas consultas normais, atualiza o valor em `GET /bling/status` e nunca escolhe "o primeiro" como substituto.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B2 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Lesly/B2-deposito-padrao.md. Vou fazer o exercício B2."* |
| Enunciado guiado | *"Enunciado do exercício B2."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do B2."* |
| Dica | *"Dica para o passo 3 do B2, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do B2. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B2."* |

## Arquivos

Base: `backend/backend/blox/src/`.

| Ação | Arquivo |
|---|---|
| Criar | `main/java/com/portalblox/bling/DepositoService.java` |
| Modificar | `main/java/com/portalblox/controller/BlingController.java` (status com o depósito) |
| Criar | `test/java/com/portalblox/bling/DepositoServiceTest.java` |
| Usar sem mudar | `bling/BlingClient.java` (B1) |

## Regras

**R1. Escolha.** Consulte `GET /depositos?situacao=1` e use o que tem `padrao: true`.

**R2. Sem padrão é erro.** Responda 502 "Nenhum depósito padrão configurado no Bling.". Nunca escolha outro depósito em silêncio.

**R3. Memória.** `depositoPadrao()` consulta o Bling só na primeira vez; as chamadas seguintes usam o valor guardado.

**R4. Status atualiza.** `GET /bling/status` consulta o Bling **toda vez** e atualiza o valor guardado. Com o mock parado, responde 503 mesmo com valor guardado.

## Passo a passo

**1. `depositoPadrao()` (R1, R2).** Crie o service usando o cliente de B1.

```json
{ "bling": { "data": [ { "id": 1, "descricao": "Depósito Geral", "situacao": 1, "padrao": true },
                       { "id": 2, "descricao": "Depósito Loja 2", "situacao": 1, "padrao": false } ] },
  "escolhido": { "id": 1, "descricao": "Depósito Geral" } }
```

**2. Guardar em memória (R3).** Um campo no service basta para a POC.

**3. Status (R4).** `GET /bling/status` passa a devolver o depósito:

```json
{ "requisicao": "GET /bling/status",
  "resposta": { "conectado": true, "depositoPadrao": { "id": 1, "descricao": "Depósito Geral" } } }
```

**4. Testes com Mockito.** Simule o `BlingClient`:

| Caso | Confira |
|---|---|
| Lista com padrão no depósito 1 | Devolve o depósito 1, não o 2 |
| Duas chamadas a `depositoPadrao()` | O cliente foi chamado uma vez só (`verify(..., times(1))`) |
| Lista sem padrão | 502 com a mensagem de R2 |

**5. Conferência.** Com o back e o mock no ar, chame o status; depois pare o mock e chame de novo.

```json
[ { "mock": "no ar", "status": 200 },
  { "mock": "parado", "status": 503, "corpo": { "status": 503, "mensagem": "Não foi possível falar com o Bling. Tente de novo.", "erros": [] } } ]
```

**Se travar:** se o status responde 200 com o mock parado, ele está lendo o valor guardado em vez de consultar o Bling (R4).

## Alternativa simples

Um campo em memória no service basta. Não use cache distribuído.
