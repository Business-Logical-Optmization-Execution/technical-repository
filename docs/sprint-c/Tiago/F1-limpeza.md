# F1 — Limpeza do Bloco D e da origem

**Cards:** #86, #88 · **Responsável:** Tiago  
**Contrato:** [F1 e A.13](../../PLANO-V1-BLING.md#exercício-f1--limpeza-do-bloco-d-e-da-origem)  
**Entrega para:** todo o front (menos arquivos mortos em conflito) e João (F9 ocupa o lugar de Divergências no menu)

## Posso começar quando

Alexandre anunciar a [base comum](../Alexandre/00-base-comum.md): a branch parte desse hash. A remoção não depende do mock novo nem do Spring. Só o teste automatizado depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Posso concluir quando

As quatro páginas e as duas entidades saíram, o conceito de origem e estorno saiu das movimentações, `npm run lint` e `npm run build` passam e `e2e/menu.spec.js` passa.

## Caminhos

- Páginas: `pages/divergencias`, `pages/resolver-divergencia`, `pages/importar-produtos`, `pages/integracao-bling`
- Entidades: `entities/divergencia`, `entities/integracao`
- [`app/router/router.jsx`](../../../frontend/src/app/router/router.jsx), `shared/config/rotas.js`, [`widgets/cabecalho/config/itensMenu.js`](../../../frontend/src/widgets/cabecalho/config/itensMenu.js)
- `entities/movimentacao`: `ui/SeloOrigem.jsx`, `ROTULOS_ORIGEM` e `ESTORNO` em [`config/motivos.js`](../../../frontend/src/entities/movimentacao/config/motivos.js), o caso `ESTORNO` em `lib/frases.js`
- `widgets/ultimas-movimentacoes` (coluna “Origem”)

## Faça e confira

1. **Faça:** apague as quatro páginas e as duas entidades; tire as rotas, as constantes de rota e os itens de menu.
   **Confira:** `npm run build` passa. Um import esquecido aparece aqui como erro de módulo não encontrado.
2. **Faça:** tire a coluna “Origem” das últimas movimentações, o `SeloOrigem`, `ROTULOS_ORIGEM`, o rótulo `ESTORNO` e o caso de estorno nas frases; atualize o `index.js` da entidade.
   **Confira:** `npm run lint` não acusa variável ou import sem uso.
   **Pense:** por que apagar o export do `index.js` é tão importante quanto apagar o arquivo?
3. **Faça:** procure sobras pelo nome antes de abrir o PR.
   **Confira:** a busca por `divergencia`, `integracao`, `importar`, `SeloOrigem` e `ESTORNO` em `frontend/src` não encontra código vivo.
4. **Faça:** abra o menu como Márcia.
   **Confira:** sem Divergências, Integração e Importar; `/divergencias` mostra “Página não encontrada”.

## Validar antes do Playwright

Enquanto o Playwright de F0 não estiver configurado:

```text
npm run lint    → sem erro (os avisos já existentes ficam registrados no PR)
npm run build   → build concluído
Navegador       → menu limpo e "Página não encontrada" em /divergencias
```

Isso permite revisar e fazer merge da limpeza. O aceite de F1 só fecha com o teste automatizado; a conferência manual não substitui `e2e/menu.spec.js`.

## Teste

`e2e/menu.spec.js`: como Márcia, o menu não tem Divergências, Integração nem Importar; `/divergencias` mostra “Página não encontrada”.

## Alternativa simples

Apague; não comente o código nem deixe páginas escondidas por flag. O histórico do Git guarda a versão antiga.
