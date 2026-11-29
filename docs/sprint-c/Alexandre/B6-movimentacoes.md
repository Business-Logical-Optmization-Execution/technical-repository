# B6 — Movimentações

**Cards:** #96, #88 · **Responsável:** Alexandre  
**Contrato:** [B6, A.1, A.2 e A.6](../../PLANO-V1-BLING.md#exercício-b6--movimentações)  
**Entrega para:** Lesly (B5), João (F11) e Tiago (F5)

Entrada, saída e ajuste passam a ser lançados no Bling. O back confere a regra (saída maior que o saldo), lança no Bling e só grava o histórico depois da confirmação. O histórico guarda quem fez, por quê, o saldo antes e depois e o ID do lançamento.

## Posso começar quando

B2 fornecer o depósito padrão e B3 o histórico v6. M3 (lançamentos no mock) já está pronto.

## Posso concluir quando

Entrada, saída, ajuste, histórico e lista de produtos movimentados seguem as regras; a concorrência local por produto foi tratada; nenhuma falha causa reenvio automático; os testes passam.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B6 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Alexandre/B6-movimentacoes.md. Vou fazer o exercício B6."* |
| Enunciado guiado | *"Enunciado do exercício B6."* |
| Enunciado de um passo | *"Enunciado guiado do passo 4 do B6."* |
| Dica | *"Dica para serializar operações do mesmo produto no passo 5 do B6, sem mostrar a resposta."* |
| Travei | *"Travei no passo 3 do B6. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B6."* |

## Arquivos

Base: `backend/backend/blox/src/`.

| Ação | Arquivo |
|---|---|
| Modificar | `main/java/com/portalblox/service/MovimentacaoService.java` (criar e listar) |
| Modificar | `main/java/com/portalblox/service/MovimentacaoEstoqueService.java` (registro reutilizável, inclusive `SALDO_INICIAL` para B5) |
| Modificar | `main/java/com/portalblox/controller/MovimentacaoController.java` e `controller/docs/MovimentacaoApi.java` (novo `GET /movimentacoes/produtos`) |
| Modificar | `main/java/com/portalblox/dto/MovimentacaoRequestDto.java`, `MovimentacaoResponseDto.java`, `MovimentacaoFiltro.java` (`Long`) |
| Criar | `main/java/com/portalblox/dto/ProdutoMovimentadoResponseDto.java` (`id`, `sku`, `nome`) |
| Modificar | `main/java/com/portalblox/mapper/MovimentacaoMapper.java` e `repository/MovimentacaoEstoqueRepository.java` |
| Usar sem mudar | `exception/SaldoInsuficienteException.java`, `ProdutoInativoException.java`, `UsuarioInativoException.java`; `bling/BlingClient.java` e `bling/DepositoService.java` |
| Criar | `test/java/com/portalblox/service/MovimentacaoServiceTest.java` |

## Regras

**R1. Ordem (A.6).** Valida os campos → confere usuário ativo → busca o produto no Bling (404, ou 422 se inativo) → lê o saldo físico → na saída, recusa quantidade maior que o saldo (422) → lança no Bling (`E`, `S` ou `B`) → grava a movimentação.

**R2. Campos.** `quantidade` > 0 na entrada e na saída; no ajuste, é o saldo contado (≥ 0). `motivo` (`AVARIA` ou `OUTRO`) obrigatório na saída. `observacao` (até 255) obrigatória com `OUTRO` e com pelo menos 10 caracteres no ajuste. `usuarioId` no corpo obrigatório; se o `X-Usuario-Id` vier diferente, 400 antes de escrever (A.2).

**R3. Texto enviado ao Bling.** `Portal Óttimos · <nome do usuário> · <tipo ou motivo> · <observação> · <documento>`, sem as partes vazias, cortado em 255 caracteres.

**R4. Antes e depois.** `quantidadeAntes` é o saldo lido; `quantidadeDepois` é o calculado. Não é uma leitura certificada depois do POST.

**R5. Concorrência.** Operações do Portal no mesmo produto e depósito são serializadas na instância (leitura, validação, lançamento e registro). Isso não bloqueia vendas feitas no Bling.

**R6. Resultado das escritas (A.1).**

| Caso | Resposta |
|---|---|
| Recusa antes do efeito (422, 400, 429, conexão recusada) | Erro com `erros` e `resultado: "NAO_APLICADO"` |
| Tempo esgotado depois do `POST /estoques` | 503, `resultado: "INCERTO"`, `produtoId` |
| Bling confirmou e a gravação do histórico falhou | 201, `Movimentacao` com `id: null`, `blingLancamentoId`, quantidades e `aviso` `PARCIAL` |

Nunca reenvie automaticamente. No último caso, registre no log o `blingLancamentoId` para conferência.

**R7. Leituras.** `GET /movimentacoes` devolve o produto pela cópia gravada. `GET /movimentacoes/produtos` lista os produtos que já tiveram movimentação, por nome.

**R8. Saldo inicial para B5.** Uma operação reutilizável registra `SALDO_INICIAL` depois de um balanço confirmado. Entregue cedo: B5 depende dela.

## Passo a passo

**1. Saldo inicial reutilizável (R8).** Comece por ele e avise Lesly quando entrar na `development`.

**2. Validações e ordem (R1, R2).**

```json
[ { "pedido": { "produtoId": 6423817762, "usuarioId": 3, "tipo": "SAIDA", "quantidade": 100, "motivo": "AVARIA" },
    "resposta": { "status": 422, "mensagem": "Não dá para tirar 100 un.: a quantidade atual é 2 un.", "erros": [], "resultado": "NAO_APLICADO" },
    "chamouPostEstoques": false },
  { "pedido": { "produtoId": 6423817762, "usuarioId": 3, "tipo": "SAIDA", "quantidade": 1, "motivo": "OUTRO" },
    "resposta": { "status": 400, "mensagem": "Confira os campos destacados.", "erros": [ { "campo": "observacao", "mensagem": "Descreva o motivo." } ] } } ]
```

A mensagem do campo `observacao` é um exemplo.

**3. Lançamento e texto (R3).** Corpo enviado ao Bling numa saída de 1 do Nível:

```json
{ "produto": { "id": 6423817762 }, "deposito": { "id": 1 }, "operacao": "S", "quantidade": 1,
  "observacoes": "Portal Óttimos · Ronaldo · Avaria · Bolha trincada" }
```

**4. Gravação e resposta (R4, R6).** Entrada de 5 no Nível:

```json
{ "status": 201, "corpo": { "id": 12, "tipo": "ENTRADA", "quantidade": 5, "quantidadeAntes": 2, "quantidadeDepois": 7,
  "blingLancamentoId": 9011, "produto": { "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm" },
  "usuario": { "id": 3, "nome": "Ronaldo" } } }
```

Os valores de `id`, `blingLancamentoId` e data dependem da execução. Confira no mock que o saldo passou a 7.

**5. Concorrência (R5).** Serialize por produto e depósito. Teste duas saídas disputando a última unidade: só uma é aprovada.

**6. Leituras (R7).**

```json
[ { "requisicao": "GET /movimentacoes?produtoId=6423817753", "confira": "filtra pelo ID grande sem truncar" },
  { "requisicao": "GET /movimentacoes/produtos", "resposta": [ { "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm" } ] } ]
```

**7. Testes com Mockito.**

| Caso | Confira |
|---|---|
| Saída maior que o saldo | 422 e `verify(blingClient, never())` no lançamento |
| Entrada, saída e ajuste | Antes e depois calculados |
| Texto de `observacoes` | Sem partes vazias, no máximo 255 caracteres |
| Falha no Bling | Nenhuma movimentação gravada |
| Tempo esgotado depois do envio | 503 `INCERTO`, sem nova chamada |
| Histórico falhou depois da confirmação | 201 com `aviso` `PARCIAL` e `id` nulo |

**8. Conferência.**

```json
cd backend/backend/blox
mvnw.cmd verify
```

Feche também o aceite pendente de B3: ajuste da Broca 5 mm de −1 para 0, consultado pelo ID `6423817753`.

## Alternativa simples

Use Mockito e o que o Spring já fornece. Uma fábrica de corpo de teste só vale se vários casos repetirem o mesmo preparo; para um caso, o objeto literal basta.
