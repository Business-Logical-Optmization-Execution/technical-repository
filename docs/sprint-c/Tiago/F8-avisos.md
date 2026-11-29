# F8 — Avisos de falta

**Cards:** #86, #88 · **Responsável:** Tiago  
**Contrato:** [F8 e A.7](../../PLANO-V1-BLING.md#exercício-f8--avisos-de-falta) · checklist do exercício 4.1 do [`PLANO-FRONTEND.md`](../../PLANO-FRONTEND.md), com o ID do produto do Bling  
**Figma:** `3:41399`  
**Recebe de:** João, as rotas do mock em [`server.cjs`](../../../frontend/mock/server.cjs) (PR de demais rotas de [F0](../Joao/F0-dados-api-mock.md))  
**Entrega para:** Alexandre (B8 responde as mesmas rotas no Spring), Mauro (I2 de `avisos-falta`) e UAT

## Divisão com João

| Quem | O quê |
|---|---|
| João | Rotas do servidor mock: listar com `status`, criar/somar e `PATCH /avisos-falta/{id}/resolver` |
| Tiago | As três funções da entidade e as telas que as usam |

## Posso começar quando

Alexandre anunciar a [base comum](../Alexandre/00-base-comum.md): a branch parte desse hash. As funções e as telas podem ser escritas contra as rotas de avisos que já existem no `server.cjs`; a validação final espera o merge do PR de demais rotas de F0, que coloca os avisos com IDs do Bling.

## Posso concluir quando

`listarAvisos`, `criarAviso` e `resolverAviso` existem na entidade e foram testadas contra as rotas de João; o modal, o widget do Início e o botão de resolver seguem o checklist; `e2e/avisos.spec.js` passa.

## Caminhos

- [`entities/aviso-falta/`](../../../frontend/src/entities/aviso-falta/index.js): hoje só tem o `index.js`; crie `api/avisoFaltaApi.js`
- `features/avisar-falta/` (`ui/ModalAvisarFalta.jsx`), `features/resolver-aviso/` (`ui/BotaoResolverAviso.jsx`), `widgets/avisos-falta/`
- Modelo de API: [`entities/produto/api/produtoApi.js`](../../../frontend/src/entities/produto/api/produtoApi.js)

## Faça e confira

1. **Faça:** crie as três funções no padrão de `produtoApi.js` e exporte-as no `index.js` da entidade.
   **Confira contra o mock de João:**

```text
Valdir logado (id 4):
  listarAvisos({ status: 'ABERTO' })                    → lista; cada aviso traz produto { id, sku, nome }
  criarAviso({ produtoId: 6423817761, usuarioId: 4 })   → 201, somado: false   (Fita Métrica)
Ronaldo logado (id 3):
  criarAviso({ produtoId: 6423817761, usuarioId: 3 })   → 200, somado: true, quantidadeAvisos: 2
Márcia logada:
  resolverAviso(idDoAviso)                              → status "RESOLVIDO"
Valdir logado:
  criarAviso({ produtoId: 6423817761, usuarioId: 4 })   → 201, novo aviso aberto
```

   O `usuarioId` do corpo é sempre o do usuário logado: o Spring responde 400 se ele divergir do `X-Usuario-Id` (A.2).

2. **Faça:** habilite “Avisar que está em falta” no Detalhe e monte o modal com produto (código – nome), “Observação (opcional)”, “Cancelar” e “Enviar aviso”.
3. **Faça:** toast “Aviso enviado ao responsável.” ou, com `somado: true`, “Já existe um aviso aberto para este produto. Seu aviso foi somado.”.
   **Pense:** quem decide qual toast mostrar: a tela ou o campo que a API devolve?
4. **Faça:** widget “Avisos de falta” no Início, abaixo do baixo estoque, com “+1 pessoa avisou” quando `quantidadeAvisos > 1` e link para o Detalhe.
5. **Faça:** só Admin vê “Marcar como resolvido”; ao resolver, a linha some e aparece “Aviso marcado como resolvido.”.
   **Confira:** o widget recarrega a lista depois do `PATCH`, sem recarregar a página.
6. **Faça:** vazio “Nenhum aviso de falta aberto.”; produto inativo responde 422 e a mensagem aparece no modal.

## Teste

`e2e/avisos.spec.js`: Valdir avisa falta da Fita Métrica; um segundo aviso mostra o toast de aviso somado; Márcia vê o aviso no Início, resolve, e a linha some. O teste depende da Fita Métrica e do Valdir ativos; pela [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário), nenhum outro teste os altera. A concorrência real (201 e 200 ao mesmo tempo) é testada no MySQL por [Alexandre em B8](../Alexandre/B8-avisos.md). Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

Três funções de uma linha com `http` e `useRequisicao` no widget. Não crie estado global para avisos.
