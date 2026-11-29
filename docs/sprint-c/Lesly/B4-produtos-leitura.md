# B4 — Produtos: leitura

**Cards:** #96, #92, #88 · **Responsável:** Lesly  
**Contrato:** [B4, A.4 e Apêndice B](../../PLANO-V1-BLING.md#exercício-b4--produtos-leitura)  
**Entrega para:** B5, B7, B8, F2/F3 e #81

O Portal não tem mais tabela de produtos. Para responder `GET /produtos` e `GET /produtos/{id}`, o back monta o `Produto` de A.4 com três fontes: o **detalhe do produto no Bling**, o **saldo físico no depósito padrão** e o **mínimo global** das Configurações. O formato que o front recebe não muda.

## Posso começar quando

B1 (leituras de produto e de saldo no `BlingClient`), B2 (`depositoPadrao()`) e B3 (banco v6) estiverem na `development`. Antes de B3, já dá para fazer os passos 1 a 3, que não usam o banco.

## Posso concluir quando

Os dois GETs seguem as regras abaixo, os testes do passo 9 passam e `mvnw.cmd verify` termina com sucesso.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O B4 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Lesly/B4-produtos-leitura.md. Vou fazer o exercício B4."* |
| Enunciado guiado | *"Enunciado do exercício B4."* |
| Enunciado de um passo | *"Enunciado guiado do passo 6 do B4."* |
| Dica | *"Dica para o passo 4 do B4, sem mostrar a resposta."* |
| Travei | *"Travei no passo 5 do B4. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B4."* |

## Arquivos

Base: `backend/backend/blox/src/`.

| Ação | Arquivo |
|---|---|
| Modificar | `main/java/com/portalblox/dto/ProdutoResponseDto.java` |
| Modificar | `main/java/com/portalblox/mapper/ProdutoMapper.java` |
| Modificar | `main/java/com/portalblox/service/ProdutoService.java` (só leitura) |
| Modificar | `main/java/com/portalblox/controller/ProdutoController.java` (só os dois GETs) |
| Modificar | `main/java/com/portalblox/controller/docs/ProdutoApi.java` (só as assinaturas dos GETs) |
| Criar | `test/java/com/portalblox/mapper/ProdutoMapperTest.java` |
| Criar | `test/java/com/portalblox/service/ProdutoServiceTest.java` |
| Usar sem mudar | `bling/BlingClient.java` (B1), `bling/DepositoService.java` (B2), `service/ConfiguracaoService.java` (`obterEstoqueMinimoGlobal()`), `exception/ProdutoNaoEncontradoException.java` |
| Não mexer | POST, PATCH e inativar (são do B5) |

Os métodos do `BlingClient` aparecem aqui como `listarProdutos`, `buscarProduto` e `buscarSaldos`; use os nomes que você criou em B1.

## Regras

**R1. Montagem do `Produto`**

| Campo do Portal | Vem do Bling | Regra |
|---|---|---|
| `id` | `id` | `Long` (não cabe em `Integer`) |
| `sku` | `codigo` | Texto; nunca converter para número |
| `nome`, `preco`, `marca`, `unidade` | mesmo nome | — |
| `descricao` | `descricaoCurta` | — |
| `fotoUrl` | `imagemURL` | Vazio ou ausente vira `null` |
| `localizacao` | `estoque.localizacao` | Vazio ou ausente vira `null` |
| `estoqueMinimo` | `estoque.minimo` | 0 ou ausente vira `null` |
| `estoqueMinimoEfetivo` | — | `estoqueMinimo`, ou o mínimo global quando ele for `null` |
| `quantidade` | rota de saldos | Regra R2 |
| `ativo` | `situacao` | `true` só quando for `"A"` |

**R2. Quantidade é o saldo físico do depósito padrão.**
- Consulte os saldos do depósito padrão com `filtroSaldoEstoque=1` (positivos) e `filtroSaldoEstoque=2` (negativos), em lotes de até 100 IDs.
- Ausente nas duas consultas **bem-sucedidas** = 0. Falha do Bling **nunca** vira 0: o erro sobe para o handler de B1.
- Nunca use `estoque.saldoVirtualTotal` da listagem ou do detalhe: ele soma todos os depósitos.

**R3. Catálogo.** `situacao` vira `criterio`: `ATIVOS` (padrão) → 2, `INATIVOS` → 3, `TODOS` → 1. Para cada `filtroSaldoEstoque` 0, 1 e 2, peça páginas de 100 com `tipo=PS` até vir uma página menor. Junte sem repetir ID.

**R4. Busca.** A listagem não traz localização: carregue o detalhe de cada produto. Normalize o termo e os campos (sem acento, minúsculas). Um produto entra se **cada palavra** do termo aparecer no nome, no SKU ou na localização. Sem termo, todos entram.

**R5. Ordem e página.** Valide `pagina` ≥ 1 (padrão 1), `limite` de 1 a 100 (padrão 25) e `situacao`; fora disso, 400 no formato de A.1. Ordene pelo nome normalizado e, em empate, pelo ID. Recorte a página e **só então** busque os saldos, apenas dos IDs da página.

**R6. Detalhe.** `GET /produtos/{id}` devolve também produto inativo. 404 do Bling vira `ProdutoNaoEncontradoException`; os outros erros seguem para o handler.

## Passo a passo

**0. Preparar.** Atualize a branch a partir da `development` e veja como B3 deixou os arquivos de produto. Suba o mock e olhe o que o Bling devolve (no PowerShell, use `curl.exe`):

```json
cd mock-bling-api
npm start
curl.exe -H "Authorization: Bearer bling-test-token" http://localhost:3002/Api/v3/produtos/6423817762
curl.exe -H "Authorization: Bearer bling-test-token" "http://localhost:3002/Api/v3/estoques/saldos/1?idsProdutos[]=6423817762&filtroSaldoEstoque=1"
```

Confira (campos resumidos):

```json
{ "detalhe": { "data": { "id": 6423817762, "nome": "Nível de Alumínio 60 cm", "codigo": "000402", "preco": 49.9, "situacao": "A",
    "descricaoCurta": "Nível com três bolhas", "unidade": "UN", "estoque": { "minimo": 3, "localizacao": "D2", "saldoVirtualTotal": 2 } } },
  "saldos": { "data": [ { "produto": { "id": 6423817762, "codigo": "000402" }, "saldoFisicoTotal": 2, "saldoVirtualTotal": 2 } ] } }
```

**1. DTO (R1).** Deixe `ProdutoResponseDto` com os campos de A.4 e `id` `Long`; saem `peso`, `tamanho`, `categoria`, `fornecedor` e `localizacoes`. O projeto para de compilar até o passo 5: use os erros do compilador como lista de tarefas.

```json
{ "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm", "preco": 49.9, "descricao": "Nível com três bolhas",
  "marca": "Ferragens Óttimos", "unidade": "UN", "fotoUrl": null, "localizacao": "D2",
  "estoqueMinimo": 3, "estoqueMinimoEfetivo": 3, "quantidade": 2, "ativo": true }
```

**2. Mapper (R1).** No `ProdutoMapper`, um método recebe o detalhe do Bling, o saldo e o mínimo global e devolve o DTO. Compare `situacao` com `equals`; proteja-se de `estoque` nulo.

```json
[ { "entrada": { "estoque": { "minimo": 3, "localizacao": "D2" }, "situacao": "A", "saldo": 2, "minimoGlobal": 5 },
    "saida": { "estoqueMinimo": 3, "estoqueMinimoEfetivo": 3, "localizacao": "D2", "quantidade": 2, "ativo": true } },
  { "entrada": { "estoque": { "minimo": 0, "localizacao": "" }, "imagemURL": "", "situacao": "I", "saldo": 0, "minimoGlobal": 5 },
    "saida": { "estoqueMinimo": null, "estoqueMinimoEfetivo": 5, "localizacao": null, "fotoUrl": null, "quantidade": 0, "ativo": false } } ]
```

**3. Teste do mapper.** Em `ProdutoMapperTest`, com JUnit puro, um teste por linha de R1. Inclua o SKU `000402` saindo com os zeros.

**4. Saldo do depósito padrão (R2).** No `ProdutoService`, um método recebe uma lista de IDs e devolve a quantidade de cada um.

```json
{ "filtroSaldoEstoque=1": [ { "id": 6423817762, "saldoFisicoTotal": 2 } ],
  "filtroSaldoEstoque=2": [ { "id": 6423817753, "saldoFisicoTotal": -1 } ],
  "resultado": { "6423817762": 2, "6423817753": -1, "6423817752": 0 } }
```

A Broca 4 mm (`6423817752`) fica com 0: tem 3 unidades só no depósito 2. Se a Broca 5 mm vier com 0, faltou o filtro 2; se a Broca 4 mm vier com 3, você usou `saldoVirtualTotal`.

**5. `GET /produtos/{id}` (R6).** Service `buscarPorId(Long id)`: detalhe + saldo + mínimo global + mapper. No controller, `id` passa a `Long`; mude a mesma assinatura em `ProdutoApi`, ou aparece o erro *"method does not override or implement a method from a supertype"*.

```json
[ { "requisicao": "GET /produtos/6423817762", "status": 200, "corpo": { "sku": "000402", "quantidade": 2, "ativo": true } },
  { "requisicao": "GET /produtos/6423817757", "status": 200, "corpo": { "sku": "000203", "nome": "Arruela Lisa 1/4", "quantidade": 20, "ativo": false } },
  { "requisicao": "GET /produtos/1", "status": 404, "corpo": { "status": 404, "mensagem": "Produto não encontrado.", "erros": [] } } ]
```

**6. Catálogo (R3).** Crie o método que traz todos os produtos de uma situação. Guarde-os num mapa pelo ID (um `LinkedHashMap` mantém a ordem). Pare a paginação quando a página voltar menor que o limite.

```json
{ "chamadas": [ "GET /produtos?criterio=2&tipo=PS&filtroSaldoEstoque=0&pagina=1&limite=100",
                "GET /produtos?criterio=2&tipo=PS&filtroSaldoEstoque=1&pagina=1&limite=100",
                "GET /produtos?criterio=2&tipo=PS&filtroSaldoEstoque=2&pagina=1&limite=100" ],
  "produtosDistintos": { "ATIVOS": 9, "INATIVOS": 2, "TODOS": 11 } }
```

Se faltarem as Brocas 4, 5 e 6 mm, você consultou só os positivos (o padrão do Bling).

**7. Busca (R4).** Para tirar acentos sem biblioteca, pesquise `java.text.Normalizer` com a forma `NFD` e remova as marcas (`\p{M}`). Normalize o termo também.

```json
[ { "termo": "nível", "encontra": ["Nível de Alumínio 60 cm"] },
  { "termo": "nivel", "encontra": ["Nível de Alumínio 60 cm"] },
  { "termo": "000402", "encontra": ["Nível de Alumínio 60 cm"] },
  { "termo": "D2", "encontra": ["Nível de Alumínio 60 cm"] },
  { "termo": "broca 5", "encontra": ["Broca Aço Rápido 5 mm", "Broca Aço Rápido 8 mm"] } ]
```

A Broca 8 mm entra em `broca 5` porque o SKU dela é `000105` e a localização é `A5`.

**8. Ordem e página (R5).** Valide, ordene, recorte e só depois busque os saldos da página.

```json
[ { "requisicao": "GET /produtos?termo=broca&limite=2&pagina=1", "nomes": ["Broca Aço Rápido 3 mm", "Broca Aço Rápido 4 mm"], "quantidades": [5, 0] },
  { "requisicao": "GET /produtos?termo=broca&limite=2&pagina=3", "nomes": ["Broca Aço Rápido 8 mm"], "quantidades": [1] },
  { "requisicao": "GET /produtos?limite=101", "status": 400,
    "corpo": { "status": 400, "mensagem": "Confira os campos destacados.", "erros": [ { "campo": "limite", "mensagem": "Informe um número de 1 a 100." } ] } } ]
```

A mensagem do campo `limite` é um exemplo. Se a página 2 repetir itens da 1, você recortou antes de ordenar.

**9. Testes do service.** Em `ProdutoServiceTest`, simule com Mockito o `BlingClient`, o `DepositoService` e o `ConfiguracaoService`.

| Caso | Simule | Confira |
|---|---|---|
| Detalhe do Nível | Mínimo 3; saldo 2 no filtro 1 | DTO do passo 1 |
| Mínimo global | `minimo` 0; global 5 | `estoqueMinimo` `null`, efetivo 5 |
| Saldo ausente | As duas consultas vazias | `quantidade` 0 |
| Saldo negativo | Só o filtro 2 com -1 | `quantidade` -1 |
| Falha no saldo | A consulta lança a exceção de B1 | A exceção sobe; não vira 0 |
| Inexistente | Bling responde 404 | `ProdutoNaoEncontradoException` |
| Busca por SKU | Catálogo com o Nível; termo `000402` | Só o Nível |
| Mais de 100 itens | Filtro 1: 100 itens na página 1 e 1 na página 2 | 101 produtos, sem repetidos |

`UnnecessaryStubbingException` significa que um `when(...)` não foi usado pelo teste: apague-o.

**10. Conferência final.**

```json
cd backend/backend/blox
mvnw.cmd verify
```

Confira testes executados maior que zero e `BUILD SUCCESS`. Com o back e o mock no ar:

```json
[ { "requisicao": "GET /produtos?termo=nível", "espera": { "sku": "000402", "quantidade": 2, "localizacao": "D2", "estoqueMinimoEfetivo": 3 } },
  { "requisicao": "GET /produtos/1", "espera": { "status": 404 } },
  { "requisicao": "GET /produtos/6423817762 com o mock parado", "espera": { "status": 503, "mensagem": "Não foi possível falar com o Bling. Tente de novo." } } ]
```

Abra o PR com a saída real do `mvnw.cmd verify` e avise ClauDiana e João (F2/F3) e Mauro (I2 de `produtos`).

## Alternativa simples

Conversões explícitas no `ProdutoMapper` e laços claros bastam; não use framework de mapeamento. Para biblioteca nova, siga a [regra de dependências](../README.md#regra-comum-de-cada-guia).
