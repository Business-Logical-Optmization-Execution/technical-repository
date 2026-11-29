# B5 — Produtos: escrita

**Cards:** #96, #88 · **Responsável:** Lesly  
**Contrato:** [B5, A.1, A.4 e Apêndice B](../../PLANO-V1-BLING.md#exercício-b5--produtos-escrita)  
**Entrega para:** Tiago (F6), ClauDiana (F7/F10) e Alexandre (UAT)

Cadastrar, editar e inativar passam a ser feitos **no Bling**, pelo back. Cadastro com quantidade inicial são duas chamadas: criar o produto e lançar um balanço, que vira a primeira linha do histórico (`SALDO_INICIAL`). Cada ação confirmada gera auditoria.

## Posso começar quando

B4 ler produtos, B6 entregar o registro de saldo inicial e o primeiro PR de B9 entregar o registro de auditoria. Antes disso, dá para fazer os passos 1 e 2 (DTOs e consulta de SKU).

## Posso concluir quando

Cadastro, edição e inativação seguem as regras abaixo; o SKU duplicado é achado em qualquer saldo; o cadastro parcial responde 201 com aviso e não é repetido; a foto gravada aparece depois de reler; a auditoria registra os efeitos confirmados; os testes passam.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B5 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Lesly/B5-produtos-escrita.md. Vou fazer o exercício B5."* |
| Enunciado guiado | *"Enunciado do exercício B5."* |
| Enunciado de um passo | *"Enunciado guiado do passo 4 do B5."* |
| Dica | *"Dica para o passo 3 do B5, sem mostrar a resposta."* |
| Travei | *"Travei no passo 6 do B5. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B5."* |

## Arquivos

Base: `backend/backend/blox/src/` (exceto as linhas do mock).

| Ação | Arquivo |
|---|---|
| Modificar | `main/java/com/portalblox/dto/ProdutoRequestDto.java` (campos de cadastro de A.4) |
| Modificar | `main/java/com/portalblox/dto/ProdutoAtualizacaoRequestDto.java` (vira o corpo do PATCH) |
| Modificar | `main/java/com/portalblox/service/ProdutoService.java` (criar, editar, inativar) |
| Modificar | `main/java/com/portalblox/controller/ProdutoController.java` e `controller/docs/ProdutoApi.java` (POST, PATCH, POST `/{id}/inativar`) |
| Modificar | `main/java/com/portalblox/mapper/ProdutoMapper.java` (pedido do Portal → corpo do Bling) |
| Deletar | `main/java/com/portalblox/dto/ProdutoQuantidadeRequestDto.java` e as rotas `PUT /produtos/{id}` e `PATCH /produtos/{id}/quantidade` (A.13) |
| Usar sem mudar | `exception/ProdutoJaExisteException.java` (409), `ProdutoInativoException.java` e `ProdutoJaInativoException.java` (422) |
| Usar sem mudar | Registro de saldo inicial (B6) e `AuditoriaService.registrar(...)` (B9) |
| Modificar | `mock-bling-api/src/domain/produtos/projections.mjs` (imagem principal a partir da mídia) e testes em `mock-bling-api/test/` e `tests/contract/bling-produtos/` |
| Modificar | `test/java/com/portalblox/service/ProdutoServiceTest.java` (casos de escrita) |

## Regras

**R1. SKU único.** Antes de criar ou trocar o código, consulte `GET /produtos?codigos[]=<sku>&criterio=1` com cada `filtroSaldoEstoque` 0, 1 e 2. Achou: 409 "Já existe um produto com o código 000402.". Na edição, ignore o próprio ID.

**R2. Cadastro.** Crie com `tipo: "P"`, `formato: "S"`, `situacao: "A"`. Mínimo vazio vai como `estoque.minimo: 0`. Se `quantidadeInicial > 0`, lance um balanço (`B`) no depósito padrão e, com a confirmação, registre `SALDO_INICIAL` (B6).

**R3. Resultado das escritas (A.1).**

| Caso | Resposta |
|---|---|
| Recusa antes de qualquer efeito (campo, SKU, recusa do Bling, cota) | Erro, `erros` e `resultado: "NAO_APLICADO"` |
| Produto criado, balanço recusado | 201 `Produto` (quantidade 0) com `aviso` "Produto cadastrado; saldo inicial não lançado." |
| Produto criado, balanço sem resposta | 201 `Produto` (releitura) com `aviso` "Produto cadastrado; saldo inicial não confirmado." |
| Bling confirmou, gravação local (auditoria ou histórico) falhou | 201 com `aviso` `PARCIAL` |
| Tempo esgotado na criação ou na edição | 503, `resultado: "INCERTO"` e o identificador (`sku` ou `produtoId`) |

Nunca repita uma escrita automaticamente.

**R4. Edição.** `PATCH` envia ao Bling **só os campos recebidos**. `estoqueMinimo: null` volta ao mínimo global (envia `estoque.minimo: 0`). Produto inativo: 422.

**R5. Inativação.** `PATCH /produtos/{id}/situacoes` com `situacao: "I"` no Bling. Já inativo: 422. Resposta 204.

**R6. Foto.** `imagemURL` é só de leitura no Bling. Para gravar, envie `midia.imagens.imagensURL` com `{ "link": "<URL>" }`. Depois de POST ou PATCH, **releia** o detalhe e o saldo para montar a resposta.

**R7. Auditoria.** Registre `PRODUTO_CRIADO`, `PRODUTO_EDITADO` e `PRODUTO_INATIVADO` depois do efeito confirmado, inclusive a criação quando o balanço falhar. O `X-Usuario-Id` é exigido nas três rotas (B9).

## Passo a passo

**1. DTOs.** Ajuste os dois DTOs de entrada aos campos de A.4 (cadastro com `sku` e `nome` obrigatórios; PATCH com qualquer subconjunto). Apague o DTO e as rotas de A.13.

**2. Consulta de SKU (R1).** Crie o método que procura o código nos três filtros de saldo.

```json
[ { "sku": "000402", "resultado": "existe (Nível, saldo 2)" },
  { "sku": "000103", "resultado": "existe (Broca 5 mm, saldo -1)" },
  { "sku": "000104", "resultado": "existe (Broca 6 mm, saldo 0)" },
  { "sku": "000403", "resultado": "livre" } ]
```

Se `000103` ou `000104` passar como livre, faltou o filtro 2 ou o 0.

**3. Cadastro (R2, R3, R7).** Pedido do Portal, corpo enviado ao Bling e resposta:

```json
{ "pedido": { "sku": "000403", "nome": "Trena 3 m", "preco": 24.9, "unidade": "UN", "marca": "Ferragens Óttimos",
              "descricao": "Trena com trava", "localizacao": "D3", "quantidadeInicial": 4 },
  "bling": { "nome": "Trena 3 m", "codigo": "000403", "tipo": "P", "formato": "S", "situacao": "A", "preco": 24.9,
             "unidade": "UN", "marca": "Ferragens Óttimos", "descricaoCurta": "Trena com trava",
             "estoque": { "minimo": 0, "localizacao": "D3" } },
  "resposta": { "status": 201, "corpo": { "sku": "000403", "nome": "Trena 3 m", "quantidade": 4, "estoqueMinimo": null, "estoqueMinimoEfetivo": 5 } } }
```

Com o balanço recusado:

```json
{ "status": 201, "corpo": { "sku": "000403", "quantidade": 0,
  "aviso": { "resultado": "PARCIAL", "mensagem": "Produto cadastrado; saldo inicial não lançado." } } }
```

**4. Edição (R4, R6, R7).**

```json
[ { "requisicao": "PATCH /produtos/6423817762", "corpo": { "estoqueMinimo": 1 }, "bling": { "estoque": { "minimo": 1 } }, "status": 200 },
  { "requisicao": "PATCH /produtos/6423817762", "corpo": { "estoqueMinimo": null }, "bling": { "estoque": { "minimo": 0 } }, "status": 200 },
  { "requisicao": "PATCH /produtos/6423817757", "corpo": { "nome": "Arruela" }, "status": 422 } ]
```

A auditoria da edição descreve a mudança, por exemplo `"Estoque mínimo: padrão → 6"`.

**5. Inativação (R5).**

```json
[ { "requisicao": "POST /produtos/<id da Trena 3 m criada no passo 3>/inativar", "status": 204 },
  { "requisicao": "POST /produtos/6423817757/inativar", "status": 422, "motivo": "Arruela já está inativa" } ]
```

**6. Foto (R6).** Ajuste o mock para projetar a primeira imagem da mídia em `imagemURL` na releitura, com teste no mock e no contrato de Produtos.

```json
{ "pedido": { "fotoUrl": "https://exemplo.local/imagens/trena.jpg" },
  "bling": { "midia": { "imagens": { "imagensURL": [ { "link": "https://exemplo.local/imagens/trena.jpg" } ] } } },
  "releitura": { "fotoUrl": "https://exemplo.local/imagens/trena.jpg" } }
```

**7. Testes com Mockito.**

| Caso | Confira |
|---|---|
| SKU repetido | 409 e nenhuma chamada de criação ao Bling |
| `quantidadeInicial` 4 | Lançamento `B` com 4 e `SALDO_INICIAL` registrado |
| `quantidadeInicial` 0 | Nenhum lançamento |
| Balanço recusado | 201 com `aviso` `PARCIAL`; auditoria de criação registrada |
| PATCH com um campo | Só esse campo vai ao Bling |
| Inativar inativo | 422 |

**8. Conferência.**

```json
cd backend/backend/blox
mvnw.cmd verify
```

Com o back e o mock no ar: cadastrar a Trena 3 m com 4 un. faz ela aparecer na busca com 4 e no histórico como saldo inicial; inativá-la a tira da busca.

## Alternativa simples

Métodos diretos no service, reaproveitando B4, B6 e B9. Não crie saga nem framework para duas chamadas.
