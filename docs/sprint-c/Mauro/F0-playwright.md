# F0 / #88 — Playwright e teste de sessão 🧱

**Cards:** #86, #88 · **Responsável:** Mauro (parte de testes de F0) · **Parte de dados:** [João](../Joao/F0-dados-api-mock.md)  
**Contrato:** [F0, etapas 6 e 7](../../PLANO-V1-BLING.md#exercício-f0--mock-do-front-e-funções-de-api-) e [I2](../../PLANO-V1-BLING.md#exercício-i2--integração-por-rota-)  
**Entrega para:** todos os autores de F1–F12, que escrevem seus testes em `frontend/e2e/`

Mauro prepara a ferramenta de testes de ponta a ponta do front e a regra que impede um teste de estragar os dados de outro. O Playwright é obrigatório no projeto e não precisa de autorização.

## Posso começar quando

Os cenários podem ser escritos já. A configuração entra na branch que parte da [base comum](../Alexandre/00-base-comum.md). O teste de sessão só fecha depois do interceptor `X-Usuario-Id` de João (PR 3 de F0).

## Posso concluir quando

`npm run e2e` roda a suíte contra o Vite + mock, `e2e/sessao.spec.js` passa, o perfil contra o mock nunca encaminha rotas ao Spring e os colegas conhecem a regra de isolamento abaixo.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. A configuração do Playwright é infraestrutura (🧱): pode pedir a implementação, mas leia o que foi feito.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/Mauro/F0-playwright.md. Vou configurar o Playwright."* |
| Enunciado guiado | *"Enunciado da parte de Playwright do F0."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do F0-playwright."* |
| Dica | *"Dica para forçar ROTAS_NO_SPRING vazio no passo 2, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do F0-playwright. O erro é este: (cole o erro inteiro)."* |
| Implementação | *"Pode implementar a configuração do Playwright do F0."* |
| Correção | *"Corrija a parte de Playwright do F0."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Modificar | `package.json` (`@playwright/test` em devDependencies e o script `e2e`) |
| Criar | `playwright.config.js` |
| Criar | `e2e/apoio.js` (`entrar(page, email)`) |
| Criar | `e2e/sessao.spec.js` |
| Usar sem mudar | `vite.config.js` (proxy) e os scripts `mock:reset` e `dev:mock` |

## Regras

**R1. Configuração (F0, etapa 6).** Testes em `e2e/`; **um worker** (o mock guarda estado); URL base de `PW_BASE_URL` com padrão `http://localhost:5173`; `webServer` que roda `npm run mock:reset` e `npm run dev:mock` quando `PW_BASE_URL` não estiver definida.

**R2. Contra o mock, nunca o Spring.** O perfil contra o Vite força `ROTAS_NO_SPRING` vazio, mesmo que o `.env.local` liste rotas. O proxy lê essa variável pelo `loadEnv`; uma variável definida no processo do `webServer`, ou um modo do Vite só para E2E, tem prioridade sobre o `.env.local`.

**R3. Senhas fora da documentação.** O `apoio.js` usa as senhas do seed do mock; elas não vão para os guias.

**R4. Regra de isolamento (para todos os autores).** Não há reset no meio da suíte (o mock do front carrega o `db.json` ao subir; o mock do Bling só reseta parado) e não há reativação de produto nem de usuário.

1. **Nunca altere de forma irreversível uma entidade do seed.** Inative ou desative só o que o próprio teste criou.
2. **Restaure no fim do teste o que for reversível:** saldo com um ajuste ao valor original; mínimo com `PATCH` ao valor original.
3. **Inative no fim os produtos criados.** Inativos não entram na análise nem nos totais do Dashboard.
4. **Não dependa da ordem de execução.** Um teste que lê o seed (totais 9/5/2/1, ordem do Início) precisa passar mesmo que rode por último.
5. **`npm run mock:reset` só com o mock parado.** O `webServer` já roda o reset antes de subir.

**R5. Resultado real.** A saída de `npm run e2e` vai no PR; nunca registre "passou" sem executar.

## Estado isolado por cenário

| Exercício | Dado que muda | Como isolar |
|---|---|---|
| F5 | Saldo do Nível (entrada de 5) | Ajuste de volta para 2 no fim, ou produto criado no cenário |
| F6 | Produto novo (Trena) | Código exclusivo; inativar no fim |
| F7 | Mínimo do Nível; inativação | Mínimo de volta para 3; inativar um produto criado no teste |
| F10 | Usuário desativado | Desativar um usuário criado no teste |
| F11 | Produto inativo no histórico | Produto criado, movimentado e inativado no teste |
| F3 | Mais de 25 resultados | `page.route` na primeira página, ou produtos criados e inativados |
| #81 | Produto zerado sem data | Conferir os totais antes de criar; inativar no fim |

Cada autor declara no topo do arquivo de teste quais dados ele altera e como os restaura.

## Passo a passo

**1. Instalar e configurar (R1).**

```json
cd frontend
npm install -D @playwright/test
npx playwright install chromium
```

Crie `playwright.config.js` e o script `"e2e": "playwright test"`. Confira: `npm run e2e` sobe o mock e o Vite sozinho e encerra no fim.

**2. Isolar do Spring (R2).** Confira com o Spring **parado** e este `.env.local`:

```json
ROTAS_NO_SPRING=produtos
```

A suíte continua passando. Se falhar com erro de conexão, alguma rota foi ao Spring.

**3. `e2e/apoio.js` (R3).** `entrar(page, email)` preenche o login e espera o Início.

**4. `e2e/sessao.spec.js`.** Ronaldo entra e vê o Início; a requisição seguinte leva `X-Usuario-Id`; sair volta ao login. Ideia de verificação do cabeçalho (F0 é 🧱):

```json
const pedido = page.waitForRequest((req) => req.url().includes('/api/'))
// ...ação que dispara uma chamada depois do login...
expect((await pedido).headers()['x-usuario-id']).toBe('3')
```

**5. Divulgar a regra (R4).** Mande aos autores o link da seção "Estado isolado por cenário".

**6. Conferência (R5).**

```json
npm run e2e
```

## Alternativa simples

`page.route` para os erros 429/503 e o `request` do próprio Playwright para preparar e limpar dados. Não adicione biblioteca de fixtures, de relatório ou de mock HTTP sem aprovação da pessoa responsável pela tarefa.
