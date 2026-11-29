# B7 — Análise de estoque e Dashboard

**Cards:** #96, #81, #88 · **Responsável:** Lesly  
**Contrato:** [B7, A.5, A.8 e A.10](../../PLANO-V1-BLING.md#exercício-b7--análise-de-estoque-e-dashboard)  
**Entrega para:** João, ClauDiana, Tiago e Mauro (#81)

A análise percorre o catálogo ativo do Bling e aponta os produtos com número inválido ou de atenção. A mesma classificação alimenta o resumo do Dashboard e a contagem de produtos com mínimo próprio das Configurações.

## Posso começar quando

B4 estiver disponível. Pode avançar enquanto B5 aguarda B6 e B9.

## Posso concluir quando

Análise, resumo do Dashboard e Configurações usam a mesma classificação, sem dupla contagem; o seed limpo dá 9 ativos, 5 baixos, 2 zerados e 1 negativo; os testes passam.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B7 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Lesly/B7-analise-dashboard.md. Vou fazer o exercício B7."* |
| Enunciado guiado | *"Enunciado do exercício B7."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do B7."* |
| Dica | *"Dica para o passo 2 do B7, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do B7. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B7."* |

## Arquivos

Base: `backend/backend/blox/src/`.

| Ação | Arquivo |
|---|---|
| Criar | `main/java/com/portalblox/entity/SituacaoEstoque.java` (enum, junto dos outros enums do projeto) |
| Criar | `main/java/com/portalblox/service/AnaliseEstoqueService.java` |
| Criar | `main/java/com/portalblox/controller/AnaliseEstoqueController.java` (`GET /analise-estoque`) |
| Criar | `main/java/com/portalblox/dto/ItemAnaliseResponseDto.java` (`Produto` + `situacao`) |
| Modificar | `main/java/com/portalblox/service/DashboardService.java`, `DashboardResumo.java`, `dto/DashboardResumoResponseDto.java`, `mapper/DashboardMapper.java` (`produtosNegativos`) |
| Modificar | `main/java/com/portalblox/service/ConfiguracaoService.java` (`contarProdutosComMinimoProprio()`) |
| Usar sem mudar | Catálogo e mapper de produto (B4) |
| Criar | `test/java/com/portalblox/service/AnaliseEstoqueServiceTest.java` e `DashboardServiceTest.java` |

## Regras

**R1. Classificação (uma função só, usada pelos três consumidores).**

| Situação | Quando |
|---|---|
| `NEGATIVO` | `quantidade < 0` |
| `ZERADO` | `quantidade == 0` |
| `BAIXO` | `0 < quantidade <= estoqueMinimoEfetivo` (igual ao mínimo é baixo) |
| `OK` | acima do mínimo; não entra na análise |

**R2. Catálogo.** Só produtos ativos: `criterio=2`, `tipo=PS`, filtros de saldo 0, 1 e 2, detalhes e saldos em lotes. Reaproveite o percurso do B4.

**R3. Ordem (A.5).** Negativos, depois zerados, depois baixos da menor para a maior proporção `quantidade / estoqueMinimoEfetivo`. Empate: nome normalizado e depois ID.

**R4. Filtro.** `GET /analise-estoque?situacao=NEGATIVO,ZERADO` (lista separada por vírgula); sem parâmetro, os três.

**R5. Dashboard (A.10).** Os quatro primeiros números (`totalProdutosAtivos`, `produtosBaixoEstoque`, `produtosZerados`, `produtosNegativos`) vêm da classificação. Os demais continuam vindo do banco, só com operações do Portal.

**R6. Configurações (A.8).** `produtosComMinimoProprio` conta os ativos com `estoque.minimo > 0`.

**R7. Opcional.** `fornecedor: { id, nome }` a partir de `fornecedor.contato`. O `fornecedor.id` do Bling é o vínculo e não serve para agrupar. É o primeiro corte se faltar tempo.

## Passo a passo

**1. Enum e função de classificação (R1).** Crie o enum e um método que recebe quantidade e mínimo efetivo e devolve a situação.

**2. Análise (R2, R3, R4).** `GET /analise-estoque` com o seed limpo:

```json
[ { "sku": "000103", "nome": "Broca Aço Rápido 5 mm", "quantidade": -1, "estoqueMinimoEfetivo": 10, "situacao": "NEGATIVO" },
  { "sku": "000102", "nome": "Broca Aço Rápido 4 mm", "quantidade": 0, "estoqueMinimoEfetivo": 10, "situacao": "ZERADO" },
  { "sku": "000104", "nome": "Broca Aço Rápido 6 mm", "quantidade": 0, "estoqueMinimoEfetivo": 10, "situacao": "ZERADO" },
  { "sku": "000105", "nome": "Broca Aço Rápido 8 mm", "quantidade": 1, "estoqueMinimoEfetivo": 10, "situacao": "BAIXO" },
  { "sku": "000202", "nome": "Porca Sextavada 1/4", "quantidade": 50, "estoqueMinimoEfetivo": 200, "situacao": "BAIXO" },
  { "sku": "000101", "nome": "Broca Aço Rápido 3 mm", "quantidade": 5, "estoqueMinimoEfetivo": 10, "situacao": "BAIXO" },
  { "sku": "000201", "nome": "Parafuso Sextavado 1/4 x 2", "quantidade": 100, "estoqueMinimoEfetivo": 200, "situacao": "BAIXO" },
  { "sku": "000402", "nome": "Nível de Alumínio 60 cm", "quantidade": 2, "estoqueMinimoEfetivo": 3, "situacao": "BAIXO" } ]
```

Cada item é o `Produto` completo de A.4 mais `situacao`; aqui só alguns campos. A Broca 4 mm vem antes da 6 mm e a Broca 3 mm antes do Parafuso (empates desfeitos pelo nome).

**3. Dashboard (R5).**

```json
{ "totalProdutosAtivos": 9, "produtosBaixoEstoque": 5, "produtosZerados": 2, "produtosNegativos": 1,
  "movimentacoesHoje": 0, "entradasSaidas7Dias": [], "maisMovimentados": [] }
```

`movimentacoesHoje` e as listas dependem do histórico do banco no momento.

**4. Configurações (R6).** Com o seed, os 9 ativos têm mínimo próprio:

```json
{ "estoqueMinimoGlobal": 5, "exibirFotos": true, "produtosComMinimoProprio": 9 }
```

**5. Testes.** Com uma lista de produtos simulada:

| Caso | Confira |
|---|---|
| Quantidade -1, 0, 3 (mínimo 3) e 4 (mínimo 3) | `NEGATIVO`, `ZERADO`, `BAIXO` e `OK` |
| Duas zeradas | Ordem pelo nome |
| Baixos com proporções diferentes | Menor proporção primeiro |
| Resumo | Totais 9/5/2/1 sem somar classes |

**6. Conferência.**

```json
cd backend/backend/blox
mvnw.cmd verify
```

Avise João, ClauDiana, Tiago e Mauro que `GET /analise-estoque` e `GET /dashboard/resumo` estão prontos para o I2.

**Se travar:** se zerados ou negativos somem, o percurso usou só o filtro padrão (positivos). Volte ao R3 do B4.

## Alternativa simples

Uma função de classificação compartilhada basta. Não crie motor de regras nem uma função genérica de "situação" que misture ativo/inativo com situação de estoque.
