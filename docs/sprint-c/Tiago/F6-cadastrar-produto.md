# F6 — Cadastrar produto

**Cards:** #86, #88 · **Responsável:** Tiago  
**Contrato:** [F6, A.1 e A.4](../../PLANO-V1-BLING.md#exercício-f6--cadastrar-produto)  
**Função de API:** `criarProduto(dados)`, criada em [F0](../Joao/F0-dados-api-mock.md)  
**Figma:** sem frame; seguir o layout do TL12 (Editar produto, `3:41581`) e os textos do brief  
**Entrega para:** Lesly (B5 recebe o mesmo POST no Spring), ClauDiana (F10 mostra `PRODUTO_CRIADO`) e Alexandre (UAT de SKU repetido e cadastro parcial)

## Posso começar quando

O PR de demais rotas de F0 entregar `POST /produtos`. O formulário pode ser montado antes, com as peças de `shared/ui`.

## Posso concluir quando

Rota `/produtos/novo` só para Admin, aba no Início, validação no front, 409 no campo Código, sucesso no Detalhe novo, `PARCIAL` e `INCERTO` tratados sem novo cadastro e `e2e/cadastro.spec.js` passando.

## Caminhos

- `features/cadastrar-produto/` (novo) e `pages/cadastrar-produto/` (nova)
- [`pages/inicio/ui/InicioPage.jsx`](../../../frontend/src/pages/inicio/ui/InicioPage.jsx) e `shared/config/rotas.js`
- Peças: `CampoTexto`, `CampoAreaTexto`, `Botao`, `Faixa`; erros com `obterErrosDeCampo` e `obterMensagemErro`

## Faça e confira

1. **Faça:** crie a rota `/produtos/novo` dentro de `ExigeAdmin` e ligue a aba “Cadastrar produto” do Início.
   **Confira:** como Ronaldo, a aba não aparece e a rota mostra “Acesso negado”.
2. **Faça:** monte o formulário: Código e Nome (obrigatórios), Preço, Descrição, Marca, Unidade (padrão “UN”), Localização, Estoque mínimo (vazio usa o padrão), URL da foto e Quantidade inicial (padrão 0). Cada campo com rótulo visível.
3. **Faça:** valide no front: código e nome obrigatórios; quantidade e mínimo inteiros não negativos; preço não negativo.
   **Confira:** a validação não faz requisição.
4. **Faça:** envie com `criarProduto`; sucesso leva ao Detalhe do produto novo com o toast “Produto cadastrado.”.
   **Confira:** Trena 3 m, código `000403`, quantidade 4 → Detalhe com “4 un.”.
5. **Faça:** 409 vai para o campo Código pelo `obterErrosDeCampo` ou pela mensagem do back.
   **Confira:** repetir `000402` mostra no campo “Já existe um produto com o código 000402.”.
6. **Faça:** trate os resultados de A.1 sem repetir o cadastro:

| Resposta | O que a tela faz |
|---|---|
| **201** com `aviso` (`resultado: "PARCIAL"`) | O produto existe: vai ao Detalhe do `id` devolvido e mostra a `aviso.mensagem` (“Produto cadastrado; saldo inicial não lançado.” ou “não confirmado.”) no lugar de “Produto cadastrado.”. Não reenvia |
| Erro com `resultado: "NAO_APLICADO"` | Nada foi criado: mostra os `erros` nos campos (409 no Código) e permite corrigir e enviar |
| Erro 503 com `resultado: "INCERTO"` ou POST sem resposta | Preserva os dados e orienta buscar o código (o `sku` volta na resposta) antes de cadastrar de novo |

   **Confira:** depois de um `PARCIAL`, nenhum segundo `POST /produtos` aparece na aba Network.
   **Pense:** por que reenviar um cadastro parcial produziria um 409, ou um produto duplicado se o código fosse trocado?

   Formato decidido em 28/11 ([A.1](../../PLANO-V1-BLING.md#a1-formato-de-erro); resumo nas [decisões de contrato](../README.md#decisões-de-contrato)): o `PARCIAL` chega no `then` (201), e o resto no `catch`.
   **Pense:** onde o seu hook de ação precisa olhar o `aviso`, no sucesso ou no erro?

## SKU repetido em qualquer saldo

No mock, `000103` (Broca 5 mm, −1) e `000104` (Broca 6 mm, 0) também precisam devolver 409. A tela não muda; o caso confirma que o mock e depois o [B5](../Lesly/B5-produtos-escrita.md) procuram o código em todos os saldos.

## Teste

`e2e/cadastro.spec.js`: Márcia cadastra a Trena 3 m e chega ao Detalhe com “4 un.”; repetir o código mostra o erro no campo Código; para o Ronaldo, a aba não aparece; com `page.route` respondendo 201 com `aviso` `PARCIAL` ao POST, a tela vai ao Detalhe com a mensagem do aviso e não reenvia. O cadastro real parcial é evidência da [UAT](../Alexandre/I4-uat.md), não deste teste.

Use um código exclusivo por execução e **inative no fim** o produto criado: um produto ativo a mais muda os totais do #81 ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)). Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

Um hook de ação no padrão das outras features (`features/*/model/use*.js`) e estado local do formulário. Não instale biblioteca de formulário ou validação.
