# F7 — Editar e inativar produto

**Cards:** #86, #88 · **Responsável:** ClauDiana  
**Contrato:** [F7, A.1 e A.4](../../PLANO-V1-BLING.md#exercício-f7--editar-e-inativar-produto)  
**Funções de API:** `editarProduto(id, campos)` e `inativarProduto(id)`, criadas em [F0](../Joao/F0-dados-api-mock.md)  
**Figma:** `3:41581` (edição) e `3:41274` (inativar)  
**Entrega para:** ClauDiana (F10 mostra as ações), Lesly (B5 recebe o mesmo PATCH no Spring) e Alexandre (UAT de foto e de inativo)

## Posso começar quando

O PR de demais rotas de F0 entregar `PATCH /produtos/{id}` e `POST /produtos/{id}/inativar`. Integre a edição no `CartaoProduto` só depois que a mudança de formato de [F2](F2-produto-bling.md) estiver na `development`.

## Posso concluir quando

O cartão alterna entre leitura e edição, envia só os campos alterados, a foto salva aparece depois de recarregar, a inativação preserva o histórico, os dois “Em breve” saíram e `e2e/edicao.spec.js` passa.

## Caminhos

- `features/editar-produto/` e `features/inativar-produto/` (hoje só com `index.js`)
- [`widgets/cartao-produto/ui/CartaoProduto.jsx`](../../../frontend/src/widgets/cartao-produto/ui/CartaoProduto.jsx)
- Peças já existentes em `shared/ui`: `CampoTexto`, `CampoAreaTexto`, `Botao`, `Modal`

## Faça e confira

1. **Faça:** “Editar” troca o cartão para edição com Nome, Código, Preço, Descrição, Marca, Localização, Estoque mínimo e URL da foto. A quantidade fica bloqueada com “Muda só por movimentação”. Retire o cadeado “Vem do Bling”.
   **Divergência com o brief:** o brief (TL12) ainda mostra Nome, ID e Valor base bloqueados com “Vem do Bling”. Siga o plano: agora o Portal edita o Bling, e esses campos são editáveis.
   **Confira:** “Cancelar” volta à leitura sem chamada à API.
2. **Faça:** “Salvar alterações” envia com `editarProduto` só os campos alterados. Estoque mínimo vazio vira `null` (volta ao global).
   **Confira na aba Network:** mudar só o mínimo do Nível de Alumínio envia `{ "estoqueMinimo": 1 }`.
   **Pense:** como comparar o formulário com o produto original para descobrir o que mudou?
3. **Faça:** no sucesso, mostre o toast “Alterações salvas.” e volte à leitura com o produto **devolvido pela API**, não com o que foi digitado.
   **Confira:** com mínimo 1, o selo “Baixo” some do Nível de Alumínio.
4. **Faça:** 409 vai para o campo Código; 422 (produto inativo) mostra a mensagem do back; 429/503 preservam o formulário (use `obterMensagemErro` e `obterErrosDeCampo`).
   **Confira:** um erro não apaga o que foi digitado.
5. **Faça:** “Inativar produto” abre o modal “Inativar <nome>?” / “O produto sai da busca. O histórico de movimentações é mantido.”, chama `inativarProduto` e leva ao Início com o toast “Produto inativado. O histórico foi mantido.”.
6. **Faça:** retire o “Em breve” dos dois botões; eles só aparecem para Admin.
   **Confira:** como Ronaldo, o Detalhe não mostra “Editar” nem “Inativar produto”.

## Aceites verificáveis

```text
Foto após recarga:
  editar URL da foto do Nível de Alumínio → salvar → F5 no navegador
  → a nova foto aparece (o dado veio de GET /produtos/{id}, não do estado da tela)

Histórico preservado (com um produto de teste ou em base descartável):
  registrar saída de 1 → inativar o produto
  → a busca não o encontra; o Histórico ainda mostra a frase com o nome dele
```

O contrato não tem reativação de produto. Inativar a Fita Métrica no mock compartilhado quebra F8 e F11 até alguém parar o mock, rodar `npm run mock:reset` e subir de novo.

Contra o mock, a foto prova a tela. Contra o Spring, ela também depende do ajuste de mídia de [B5](../Lesly/B5-produtos-escrita.md); registre em I2 qual alvo foi testado.

## Teste

`e2e/edicao.spec.js`:

- mudar o mínimo do Nível de Alumínio para 1 tira o selo “Baixo”; no fim do teste, volte o mínimo para 3;
- inativar **um produto criado no próprio teste** leva ao Início com o toast, e a busca não o encontra mais.

Não use a Fita Métrica: F8 depende dela, e um produto inativado não volta pela API. Siga a [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário). Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

Um estado `editando` na página e um objeto com os campos alterados resolvem. Não instale biblioteca de formulário.
