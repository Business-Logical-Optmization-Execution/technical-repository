# F0 / #88 — Playwright e teste de sessão

**Cards:** #86, #88 · **Responsável:** Mauro (parte de testes de F0) · **Parte de dados:** [João](../Joao/F0-dados-api-mock.md)  
**Contrato:** [F0, etapas 6 e 7](../../PLANO-V1-BLING.md#exercício-f0--mock-do-front-e-funções-de-api-) e [I2](../../PLANO-V1-BLING.md#exercício-i2--integração-por-rota-)  
**Entrega para:** todos os autores de F1–F12, que escrevem seus testes em `frontend/e2e/`

## Ferramenta obrigatória

O Playwright é ferramenta obrigatória do projeto ([seção 0.1 do plano](../../PLANO-V1-BLING.md#01-o-que-muda-em-relação-ao-plano-frontendmd)) e não precisa de autorização. Qualquer outra biblioteca de teste exige aprovação da pessoa responsável pela tarefa.

## Posso começar quando

Os cenários podem ser escritos já. A configuração entra na branch que parte da [base comum](../Alexandre/00-base-comum.md). O teste de sessão só fecha depois do interceptor `X-Usuario-Id` de João (PR 3 de F0).

## Posso concluir quando

`npm run e2e` roda a suíte contra o Vite + mock, `e2e/sessao.spec.js` passa, o perfil contra o mock nunca encaminha rotas ao Spring e os colegas conhecem a regra de isolamento abaixo.

## Faça e confira

1. **Faça:** instale `@playwright/test` como dependência de desenvolvimento e o navegador usado nos testes (`npx playwright install chromium`). Crie `playwright.config.js`: testes em `e2e/`, **um worker** (o mock guarda estado), URL base de `PW_BASE_URL` com padrão `http://localhost:5173`, e `webServer` que roda `npm run mock:reset` e `npm run dev:mock` quando `PW_BASE_URL` não estiver definida. Crie o script `npm run e2e`.
   **Confira:** `npm run e2e` sobe o mock e o Vite sozinho e encerra no fim.
2. **Faça:** garanta que o perfil contra o Vite **não** use o Spring, mesmo que o `.env.local` liste rotas em `ROTAS_NO_SPRING`. O [proxy](../../../frontend/vite.config.js) lê essa variável pelo `loadEnv`; uma variável definida no processo do `webServer`, ou um modo do Vite só para E2E, tem prioridade sobre o `.env.local`.
   **Confira:** com `ROTAS_NO_SPRING=produtos` no `.env.local` e o Spring **parado**, a suíte continua passando. Se falhar com erro de conexão, alguma rota foi ao Spring.
3. **Faça:** crie `e2e/apoio.js` com `entrar(page, email)`, que preenche o login e espera o Início.
   **Confira:** as senhas vêm do seed do mock e não são copiadas para a documentação.
4. **Faça:** escreva `e2e/sessao.spec.js`: Ronaldo entra e vê o Início; a requisição seguinte leva `X-Usuario-Id`; sair volta ao login.

```js
// Ideia de verificação do cabeçalho, não a solução completa:
const pedido = page.waitForRequest((req) => req.url().includes('/api/'))
// ...ação que dispara uma chamada depois do login...
expect((await pedido).headers()['x-usuario-id']).toBe('3')
```

## Estado isolado por cenário

Um worker evita disputa, mas não restaura o seed entre testes, e não há reset no meio da suíte: o mock do front carrega o `db.json` só quando sobe, e o mock do Bling só reseta parado. Contra o Spring (I2) vale o mesmo. O contrato também não tem reativação de produto nem de usuário. Regras para todos os autores:

1. **Nunca altere de forma irreversível uma entidade do seed.** Inative ou desative só o que o próprio teste criou.
2. **Restaure no fim do teste o que for reversível:** saldo com um ajuste ao valor original; mínimo com `PATCH` ao valor original.
3. **Inative no fim os produtos criados.** Inativos não entram na análise nem nos totais do Dashboard.
4. **Não dependa da ordem de execução.** Um teste que lê o seed (totais 9/5/2/1, ordem do Início) precisa passar mesmo que rode por último.
5. **`npm run mock:reset` só com o mock parado.** O `webServer` já roda o reset antes de subir; à mão, pare o mock, rode o reset e suba de novo.

| Exercício | Dado que muda | Como isolar |
|---|---|---|
| F5 | Saldo do Nível (entrada de 5) | Ajuste de volta para 2 no fim, ou produto criado no cenário |
| F6 | Produto novo (Trena) | Código exclusivo; inativar no fim |
| F7 | Mínimo do Nível; inativação | Mínimo de volta para 3; inativar um produto criado no teste |
| F10 | Usuário desativado | Desativar um usuário criado no teste |
| F11 | Produto inativo no histórico | Produto criado, movimentado e inativado no teste |
| F3 | Mais de 25 resultados | `page.route` na primeira página, ou produtos criados e inativados |
| #81 | Produto zerado sem data | Conferir os totais antes de criar; inativar no fim |

Oriente os autores a declarar no topo do arquivo de teste quais dados ele altera e como os restaura.

## Teste

O próprio `e2e/sessao.spec.js`. Registre no PR a saída real de `npm run e2e`; não registre “passou” sem a execução.

## Alternativa simples

`page.route` para os erros 429/503 e o `request` do próprio Playwright para preparar e limpar dados. Não adicione biblioteca de fixtures, de relatório ou de mock HTTP sem aprovação da pessoa responsável pela tarefa.
