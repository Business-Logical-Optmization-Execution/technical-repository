# F6 — Cadastrar produto

**Cards:** #86, #88 · **Responsável:** Tiago  
**Contrato:** [F6, A.1 e A.4](../../PLANO-V1-BLING.md#exercício-f6--cadastrar-produto)  
**Figma:** não há frame; siga o layout do TL12 (Editar produto, `3:41581`) e os textos do brief  
**Entrega para:** Lesly (B5 recebe o mesmo POST no Spring), ClauDiana (F10 mostra `PRODUTO_CRIADO`) e Alexandre (UAT de SKU repetido e cadastro parcial)

Um formulário novo, só para Administrador, montado com peças que já existem (`CampoTexto`, `CampoAreaTexto`, `Botao`, `Faixa`) e no padrão de hook de ação das outras features.

## Posso começar quando

A fatia de escrita de produto do PR 2 de [F0](../Joao/F0-dados-api-mock.md) entregar `POST /produtos` e `criarProduto`. O formulário pode ser montado antes.

## Posso concluir quando

Rota `/produtos/novo` só para Admin, aba no Início, validação no front, 409 no campo Código, sucesso no Detalhe novo, 201 com aviso e `INCERTO` tratados sem novo cadastro e `e2e/cadastro.spec.js` passando.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Tiago/F6-cadastrar-produto.md. Vou fazer o exercício F6."* |
| Enunciado guiado | *"Enunciado do exercício F6."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do F6."* |
| Dica | *"Dica para tratar o 201 com aviso no passo 5 do F6, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do F6. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F6."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Criar | `src/features/cadastrar-produto/index.js`, `ui/FormCadastroProduto.jsx` (+ `.module.css`), `model/useCadastrarProduto.js` |
| Criar | `src/pages/cadastrar-produto/index.js` e `ui/CadastrarProdutoPage.jsx` |
| Modificar | `src/app/router/router.jsx` (rota dentro de `ExigeAdmin`) e `src/shared/config/rotas.js` (`novoProduto: '/produtos/novo'`) |
| Modificar | `src/pages/inicio/ui/InicioPage.jsx` (aba "Cadastrar produto") |
| Criar | `e2e/cadastro.spec.js` |
| Usar sem mudar | `criarProduto` (F0); `CampoTexto`, `CampoAreaTexto`, `Botao`, `Faixa`, `useToast` de `src/shared/ui`; `obterErrosDeCampo` e `obterMensagemErro` de `src/shared/api` |

## Regras

**R1. Acesso.** Rota `/produtos/novo` dentro de `ExigeAdmin`; para o Operador, a aba "Cadastrar produto" não aparece.

**R2. Campos.** Código e Nome (obrigatórios), Preço, Descrição, Marca, Unidade (padrão "UN"), Localização, Estoque mínimo (vazio usa o padrão), URL da foto e Quantidade inicial (padrão 0). Todo campo com rótulo visível.

**R3. Validação no front.** Código e nome obrigatórios; quantidade e mínimo inteiros não negativos; preço não negativo. Sem requisição enquanto houver erro.

**R4. Respostas (A.1).**

| Resposta | O que a tela faz |
|---|---|
| 201 | Detalhe do produto novo com o toast "Produto cadastrado." |
| 201 com `aviso` (`PARCIAL`) | Detalhe do `id` devolvido, mostrando a `aviso.mensagem` no lugar de "Produto cadastrado."; não reenvia |
| Erro `NAO_APLICADO` (409, 400...) | `erros` nos campos (409 no Código); permite corrigir e enviar |
| 503 `INCERTO` ou POST sem resposta | Preserva os dados e orienta buscar o código (o `sku` volta na resposta) antes de cadastrar de novo |

## Passo a passo

**1. Rota e aba (R1).** Confira: como Ronaldo, a aba não aparece e a rota mostra "Acesso negado".

**2. Formulário (R2).** Monte com as peças de `shared/ui`, no layout do TL12.

**3. Validação (R3).**

```json
[ { "codigo": "", "nome": "Trena 3 m", "erro": "campo Código obrigatório", "requisicao": false },
  { "codigo": "000403", "nome": "Trena 3 m", "quantidadeInicial": -1, "erro": "campo Quantidade inicial", "requisicao": false } ]
```

**4. Envio e sucesso (R4).**

```json
{ "pedido": { "sku": "000403", "nome": "Trena 3 m", "unidade": "UN", "quantidadeInicial": 4 },
  "resposta": { "status": 201, "corpo": { "id": 6423817770, "sku": "000403", "nome": "Trena 3 m", "quantidade": 4 } },
  "tela": "Detalhe com 4 un. e o toast 'Produto cadastrado.'" }
```

O `id` é gerado pelo Bling; o valor acima é exemplo.

**5. Os outros resultados (R4).** O `PARCIAL` chega no `then` (201); o resto, no `catch`. Pense: onde o hook de ação precisa olhar o `aviso`, no sucesso ou no erro?

```json
[ { "status": 201, "corpo": { "id": 6423817770, "quantidade": 0, "aviso": { "resultado": "PARCIAL", "mensagem": "Produto cadastrado; saldo inicial não lançado." } }, "tela": "Detalhe com o aviso, sem segundo POST" },
  { "status": 409, "corpo": { "status": 409, "mensagem": "Já existe um produto com o código 000402.", "erros": [], "resultado": "NAO_APLICADO" }, "tela": "erro no campo Código" },
  { "status": 503, "corpo": { "status": 503, "mensagem": "O Bling não confirmou o cadastro.", "erros": [], "resultado": "INCERTO", "sku": "000403" }, "tela": "dados mantidos; buscar o código antes de tentar de novo" } ]
```

As mensagens de 503 são exemplos. Confira na aba Network: depois de um `PARCIAL`, nenhum segundo `POST /produtos`. Pense: por que reenviar um cadastro parcial daria 409, ou um produto duplicado se o código fosse trocado?

**6. Teste `e2e/cadastro.spec.js`.**

| Cenário | Confira |
|---|---|
| Márcia cadastra a Trena 3 m com 4 un. | Detalhe com "4 un." |
| Repetir o código | Erro no campo Código |
| Ronaldo abre o Início | A aba não aparece |
| `page.route` responde 201 com `aviso` | Detalhe com a mensagem do aviso, sem reenvio |

Use um código exclusivo por execução e **inative no fim** o produto criado: um produto ativo a mais muda os totais do #81 ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)). O cadastro parcial real é evidência da [UAT](../Alexandre/I4-uat.md), não deste teste.

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

Um hook de ação no padrão das outras features (`features/*/model/use*.js`) e estado local do formulário. Não instale biblioteca de formulário ou de validação.
