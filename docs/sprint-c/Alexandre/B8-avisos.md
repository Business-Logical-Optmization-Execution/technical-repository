# B8 — Avisos de falta

**Cards:** #96, #88 · **Responsável:** Alexandre  
**Contrato:** [B8 e A.7](../../PLANO-V1-BLING.md#exercício-b8--avisos-de-falta)  
**Entrega para:** João (rotas do mock) e Tiago (F8)

O aviso de falta continua sendo nosso, no MySQL, mas o produto agora é validado no Bling e copiado (código e nome) no momento do aviso. O formato da API não muda.

## Posso começar quando

B3 entregar a persistência v6 (com a unicidade condicional no DDL) e B4 a leitura de produto do Bling.

## Posso concluir quando

O produto é validado no Bling, a cópia é gravada, o teste concorrente real no MySQL prova que só existe um aviso aberto por produto, e os testes com Mockito passam.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B8 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Alexandre/B8-avisos.md. Vou fazer o exercício B8."* |
| Enunciado guiado | *"Enunciado do exercício B8."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do B8."* |
| Dica | *"Dica para tratar a disputa de inserção no passo 3 do B8, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do B8. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B8."* |

## Arquivos

Base: `backend/backend/blox/src/`.

| Ação | Arquivo |
|---|---|
| Modificar | `main/java/com/portalblox/service/AvisoFaltaService.java` |
| Modificar | `main/java/com/portalblox/repository/AvisoFaltaRepository.java` (incremento atômico) |
| Modificar | `main/java/com/portalblox/dto/AvisoFaltaRequestDto.java` (`produtoId` `Long`) e `AvisoFaltaResponseDto.java` |
| Modificar | `main/java/com/portalblox/mapper/AvisoFaltaMapper.java` |
| Usar sem mudar | `controller/AvisoFaltaController.java` (contrato igual), `exception/AvisoFaltaNaoEncontradoException.java`, `ProdutoNaoEncontradoException.java`, `ProdutoInativoException.java` |
| Usar sem mudar | `entity/AvisoFalta.java` e o DDL v6 (B3) |
| Criar | `test/java/com/portalblox/service/AvisoFaltaServiceTest.java` |

## Regras

**R1. Validação no Bling.** Produto inexistente: 404. Inativo: 422. Nenhum aviso é gravado nesses casos.

**R2. Cópia.** Grave `produto_sku` e `produto_nome` do momento do aviso. O DTO continua legível mesmo se o produto for inativado depois.

**R3. Um aberto por produto, garantido pelo banco.** A unicidade condicional do DDL de B3 impede dois `ABERTO`. Um `if` no service sozinho não basta: duas requisições ao mesmo tempo passam pelo `if` juntas.

**R4. Somar em vez de duplicar.** Com um aviso aberto, o segundo responde 200 com `somado: true` e incrementa `quantidadeAvisos` de forma atômica. Se a inserção perder a disputa para outra, trate como soma (não devolva erro).

**R5. Resolver.** `PATCH /avisos-falta/{id}/resolver` marca `RESOLVIDO`, não registra quem resolveu e permite um novo aviso aberto depois.

**R6. Autor.** `usuarioId` no corpo é obrigatório; se o `X-Usuario-Id` vier diferente, 400 antes de escrever (A.2).

## Passo a passo

**1. Validar e copiar (R1, R2).**

```json
[ { "pedido": { "produtoId": 6423817761, "usuarioId": 4 }, "status": 201,
    "corpo": { "status": "ABERTO", "quantidadeAvisos": 1, "somado": false, "produto": { "id": 6423817761, "sku": "000401", "nome": "Fita Métrica 5 m" } } },
  { "pedido": { "produtoId": 6423817757, "usuarioId": 4 }, "status": 422, "motivo": "Arruela Lisa está inativa" },
  { "pedido": { "produtoId": 1, "usuarioId": 4 }, "status": 404 } ]
```

**2. Soma sequencial (R4).** Um segundo aviso para a Fita Métrica, com Ronaldo logado:

```json
{ "pedido": { "produtoId": 6423817761, "usuarioId": 3 }, "status": 200, "corpo": { "status": "ABERTO", "quantidadeAvisos": 2, "somado": true } }
```

**3. Disputa de inserção (R3, R4).** Incremente com uma atualização atômica no banco (por exemplo, um `UPDATE ... SET quantidade_avisos = quantidade_avisos + 1`). Se a inserção bater na unicidade, capture o erro de integridade e faça a soma.

**4. Teste concorrente no MySQL.** Num stack próprio, sem aviso aberto para a Fita Métrica, dispare dois POSTs ao mesmo tempo (Git Bash):

```json
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/avisos-falta -H "Content-Type: application/json" -H "X-Usuario-Id: 4" -d "{\"produtoId\":6423817761,\"usuarioId\":4}" &
curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/avisos-falta -H "Content-Type: application/json" -H "X-Usuario-Id: 3" -d "{\"produtoId\":6423817761,\"usuarioId\":3}" &
wait
```

Confira:

```json
{ "codigos": [201, 200], "banco": { "abertosDaFitaMetrica": 1, "quantidadeAvisos": 2 } }
```

**5. Resolver e abrir de novo (R5).**

```json
[ { "requisicao": "PATCH /avisos-falta/{id}/resolver", "corpo": { "status": "RESOLVIDO" } },
  { "requisicao": "POST /avisos-falta", "pedido": { "produtoId": 6423817761, "usuarioId": 4 }, "status": 201, "corpo": { "status": "ABERTO", "quantidadeAvisos": 1 } } ]
```

**6. Testes com Mockito.**

| Caso | Confira |
|---|---|
| Produto inexistente | 404 e nada gravado |
| Produto inativo | 422 e nada gravado |
| Segundo aviso aberto | Soma, `somado: true` |
| Cópia | SKU e nome gravados |

**7. Conferência.**

```json
cd backend/backend/blox
mvnw.cmd verify
```

Avise João (o mock do front espelha o mesmo contrato) e Tiago (F8).

## Alternativa simples

Use a unicidade do DDL e a transação do banco. Não adicione fila ou trava distribuída.
