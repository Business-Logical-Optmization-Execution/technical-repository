# F7 — Editar e inativar produto

**Cards:** #86, #88 · **Responsável:** ClauDiana  
**Contrato:** [F7, A.1 e A.4](../../PLANO-V1-BLING.md#exercício-f7--editar-e-inativar-produto)  
**Figma:** `3:41581` (edição) e `3:41274` (inativar)  
**Entrega para:** ClauDiana (F10 mostra as ações), Lesly (B5 recebe o mesmo PATCH no Spring) e Alexandre (UAT de foto e de inativo)

O mesmo cartão em dois modos, leitura e edição, controlado por um estado da página. "Inativar" tira o produto da busca, mas o histórico continua. Agora o Portal edita o Bling, então não há mais campos travados com "Vem do Bling".

## Posso começar quando

A fatia de escrita de produto do PR 2 de [F0](../Joao/F0-dados-api-mock.md) entregar `PATCH /produtos/{id}`, `POST /produtos/{id}/inativar`, `editarProduto` e `inativarProduto`. Integre no `CartaoProduto` só depois que [F2](F2-produto-bling.md) estiver na `development`.

## Posso concluir quando

O cartão alterna entre leitura e edição, envia só o que mudou, a foto salva aparece depois de recarregar, a inativação preserva o histórico, os dois "Em breve" saíram e `e2e/edicao.spec.js` passa.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/ClauDiana/F7-editar-inativar.md. Vou fazer o exercício F7."* |
| Enunciado guiado | *"Enunciado do exercício F7."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do F7."* |
| Dica | *"Dica para enviar só os campos alterados no passo 2 do F7, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do F7. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F7."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Criar | `src/features/editar-produto/ui/FormEdicaoProduto.jsx` (+ `.module.css`) e `model/useEditarProduto.js` |
| Modificar | `src/features/editar-produto/index.js` |
| Criar | `src/features/inativar-produto/ui/BotaoInativarProduto.jsx` e `model/useInativarProduto.js` |
| Modificar | `src/features/inativar-produto/index.js` |
| Modificar | `src/widgets/cartao-produto/ui/CartaoProduto.jsx` (modos e botões sem "Em breve") |
| Modificar | `src/pages/produto-detalhe/ui/ProdutoDetalhePage.jsx` (estado do modo) |
| Criar | `e2e/edicao.spec.js` |
| Usar sem mudar | `CampoTexto`, `CampoAreaTexto`, `Botao`, `Modal` e `useToast` de `src/shared/ui`; `obterMensagemErro` e `obterErrosDeCampo` de `src/shared/api` |

## Regras

**R1. Campos editáveis.** Nome, Código, Preço, Descrição, Marca, Localização, Estoque mínimo e URL da foto. A quantidade fica bloqueada com "Muda só por movimentação". O brief (TL12) ainda mostra Nome, ID e Valor base com "Vem do Bling"; siga o plano: agora são editáveis.

**R2. Só o que mudou.** `editarProduto(id, campos)` recebe só os campos alterados. Estoque mínimo vazio vira `null` (volta ao global).

**R3. Resposta manda.** Depois de salvar, o cartão volta à leitura com o produto **devolvido pela API**, e aparece o toast "Alterações salvas.".

**R4. Erros.** 409 vai para o campo Código; 422 (produto inativo) mostra a mensagem do back; 429 e 503 preservam o formulário.

**R5. Inativar.** Modal "Inativar <nome>?" / "O produto sai da busca. O histórico de movimentações é mantido."; depois, Início com o toast "Produto inativado. O histórico foi mantido.".

**R6. Só Admin.** Operador não vê "Editar" nem "Inativar produto" (o cartão já esconde pelo `ehAdmin`).

## Passo a passo

**1. Modo edição (R1, R6).** Confira: "Cancelar" volta à leitura sem chamar a API.

**2. Enviar só o que mudou (R2).** Pense: como comparar o formulário com o produto original para descobrir o que mudou?

```json
{ "acao": "mudar só o estoque mínimo do Nível para 1", "networkRequest": { "metodo": "PATCH", "url": "/api/produtos/6423817762", "corpo": { "estoqueMinimo": 1 } } }
```

**3. Voltar à leitura com a resposta (R3).** Confira: com mínimo 1, o selo "Baixo" some do Nível (2 un. > 1).

**4. Erros (R4).**

```json
[ { "resposta": { "status": 409, "mensagem": "Já existe um produto com o código 000402.", "erros": [] }, "tela": "erro no campo Código, dados mantidos" },
  { "resposta": { "status": 503, "mensagem": "Não foi possível falar com o Bling. Tente de novo.", "erros": [] }, "tela": "mensagem e formulário preenchido" } ]
```

**5. Inativar (R5).**

```json
{ "acao": "Inativar produto → confirmar", "networkRequest": "POST /api/produtos/<id>/inativar", "resposta": { "status": 204 },
  "tela": "Início com o toast 'Produto inativado. O histórico foi mantido.'" }
```

**6. Foto depois de recarregar.** Edite a URL da foto, salve e recarregue a página (F5): a foto nova aparece, porque veio de `GET /produtos/{id}`. Contra o Spring, isso também depende do ajuste de mídia de [B5](../Lesly/B5-produtos-escrita.md).

**7. Teste `e2e/edicao.spec.js`.**

| Cenário | Confira |
|---|---|
| Mínimo do Nível para 1 | Selo "Baixo" some; no fim, volte o mínimo para 3 |
| Inativar um produto **criado no teste** | Início com o toast; a busca não o encontra |

Não inative a Fita Métrica: F8 depende dela e não há reativação ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)).

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

Um estado `editando` na página e um objeto com os campos alterados. Não instale biblioteca de formulário.
