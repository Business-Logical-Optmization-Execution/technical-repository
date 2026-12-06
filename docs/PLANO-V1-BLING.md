# Portal Óttimos V1 — Plano de implementação como interface do Bling

Atualizado em 28/11/2026. As decisões que este plano executa estão em [`DECISOES-PORTAL-BLING.md`](DECISOES-PORTAL-BLING.md).

O Portal deixa de ter estoque próprio. A V1 usa o `mock-bling-api` e os recortes versionados de Produtos, Depósitos e Estoques. OAuth2, controle de cota e homologação na conta real ficam para depois.

## Sumário

- [0. Como usar este plano](#0-como-usar-este-plano)
- [1. Visão geral](#1-visão-geral)
- [2. Trilhas e dependências](#2-trilhas-e-dependências)
- [3. Trilha M — Mock do Bling](#3-trilha-m--mock-do-bling)
- [4. Trilha B — Backend](#4-trilha-b--backend)
- [5. Trilha F — Frontend](#5-trilha-f--frontend)
- [6. Trilha I — Integração](#6-trilha-i--integração)
- [7. Qualidade nas trilhas](#7-qualidade-nas-trilhas)
- [Apêndice A — Contrato da API do Portal V1](#apêndice-a--contrato-da-api-do-portal-v1)
- [Apêndice B — O que o back chama no Bling](#apêndice-b--o-que-o-back-chama-no-bling)
- [Apêndice C — Especificação das rotas novas do mock](#apêndice-c--especificação-das-rotas-novas-do-mock)
- [Apêndice D — Banco v6](#apêndice-d--banco-v6)
- [Apêndice E — Configuração](#apêndice-e--configuração)

---

## 0. Como usar este plano

### 0.1 O que muda em relação ao `PLANO-FRONTEND.md`

- **Este plano substitui os capítulos 8 a 11 do `PLANO-FRONTEND.md`** para a V1. Os capítulos 1 a 7 continuam valendo como referência do que já foi construído.
- **As regras da seção 0.3 do `PLANO-FRONTEND.md` continuam valendo**, com três exceções:
  1. **O trabalho agora é paralelo:** cada exercício declara do que depende e pode ser pego por qualquer pessoa assim que as dependências estiverem prontas.
  2. **A regra 8 está suspensa para os exercícios que a citam:** F0 altera o mock do front, a trilha B altera o backend e a trilha M altera o mock do Bling.
  3. **Playwright, JUnit, Mockito e JaCoCo estão liberados e são obrigatórios** (regra 6): não precisam de autorização. Qualquer outra biblioteca exige aprovação da pessoa responsável pela tarefa.
- **Cada exercício traz Conceito, Onde, Depende de, Etapas e Validação.** Ao pedir um enunciado, o agente transforma as etapas em passos guiados, como na seção 0.5 do `PLANO-FRONTEND.md`.
- **Código e teste andam juntos.** Cada exercício termina com a etapa 🧪, que escreve o teste do que acabou de ser feito. Um exercício só está pronto quando o teste dele passa.

### 0.2 Entrega

A entrega é em **8/12/2026**. Não há fase de testes separada: os testes são escritos dentro de cada exercício (seção 7).

| Entregável | Onde nasce |
| --- | --- |
| Site em React e API finalizados; UI, UX e acessibilidade | Trilhas M, B, F e I |
| Testes unitários (JUnit e Mockito) e cobertura de 50% (JaCoCo) | Etapa 🧪 de cada exercício B; configuração em B0 |
| Testes E2E (Playwright) | Etapa 🧪 de cada exercício F; configuração em F0; execução contra o Spring em I2 |
| Planilha de testes (UAT) | Exercício I4 |

### 0.3 Como pedir ao agente

| O quê | Como pedir |
| --- | --- |
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e frontend/CLAUDE.md. Vou fazer o exercício F3."* |
| Enunciado guiado | *"Enunciado do exercício B4."* |
| Dica | *"Dica para a etapa 2 do F7, sem mostrar a resposta."* |
| Correção | *"Corrija o exercício M2."* |
| Implementação | *"Pode implementar o exercício F0."* (os exercícios marcados como infraestrutura podem ser pedidos direto) |

### 0.4 Legenda

| Marca | Significado |
| --- | --- |
| **Depende de** | Exercícios que precisam estar prontos antes |
| **Validação** | Teste objetivo que fecha o exercício |
| 🧱 | Infraestrutura: pode ser pedida ao agente sem perda de aprendizado |
| 🧪 | Etapa de teste do exercício |
| ✅ | Concluído |
| ⭐ | Opcional |
| 🔌 | Momento de apontar uma rota do front para o Spring |

---

## 1. Visão geral

### 1.1 Arquitetura da V1

```mermaid
flowchart LR
    U[Navegador] -->|/api/...| N[nginx ou Vite]
    N -->|rotas da V1| S[Spring Boot]
    N -.->|desenvolvimento| FM[Mock do front<br/>json-server :3001]
    S --> DB[(MySQL<br/>usuários, histórico,<br/>auditoria, avisos)]
    S -->|Bearer + /Api/v3| BM[Mock do Bling<br/>Express :3002]
    S -.->|após homologação e OAuth2| BR[api.bling.com.br/Api/v3]
```

- **Front → back:** o front continua chamando só `/api/...`. Nada no front sabe que o Bling existe.
- **Back → Bling:** o back é o único que fala com o Bling, por um cliente único (exercício B1).
- **Back → MySQL:** o banco guarda só o que o Bling não tem (Apêndice D).

### 1.2 Decisões que afetam o código

| Tema | Decisão |
| --- | --- |
| Fonte do produto e do saldo | Bling. O back não guarda produtos. |
| Depósito | O padrão da conta (`padrao: true` em `GET /depositos`). |
| Saldo | Físico, do depósito padrão (`saldoFisicoTotal`). |
| Localização | Uma só, em texto (`estoque.localizacao`). |
| Mínimo | `estoque.minimo` do Bling; se for 0 ou ausente, vale o mínimo global das Configurações. |
| Motivos de saída | `AVARIA` e `OUTRO`. |
| Falha de escrita | Recusa confirmada, sucesso parcial e resultado incerto têm mensagens e ações distintas (A.1 e A.4). |
| Autor das ações | Cabeçalho `X-Usuario-Id`, enviado pelo front em toda requisição depois do login. |

### 1.3 O que já está pronto e não muda

Login, Meu perfil, Usuários, Configurações (tela), o layout, os componentes de `shared/ui`, os formulários de entrada, saída e ajuste e o fluxo de confirmação. A maior parte do trabalho do front é trocar a origem dos dados e acrescentar telas.

---

## 2. Trilhas e dependências

### 2.1 Mapa de dependências

```mermaid
flowchart LR
    subgraph M[Trilha M · mock do Bling]
        M0[M0 Contrato das tags] --> M1[M1 Depósitos]
        M1 --> M2[M2 Saldos]
        M1 --> M3[M3 Lançamentos]
        M4[M4 Docker]
        M5[M5 ⭐ Fornecedor no seed]
    end
    subgraph B[Trilha B · backend]
        B0[B0 Configuração]
        B1[B1 Cliente do Bling] --> B2[B2 Depósito padrão]
        B3[B3 Banco v6 e limpeza]
        B2 --> B4[B4 Produtos: leitura]
        B3 --> B4
        B4 --> B5[B5 Produtos: escrita]
        B2 --> B6[B6 Movimentações]
        B3 --> B6
        B4 --> B7[B7 Análise e Dashboard]
        B4 --> B8[B8 Avisos de falta]
        B3 --> B9[B9 Auditoria]
        B10[B10 Swagger e README]
    end
    subgraph F[Trilha F · frontend]
        F0[F0 Mock do front e API] --> F2[F2 Produto do Bling]
        F0 --> F3[F3 Busca]
        F0 --> F5[F5 Saída e erros]
        F0 --> F6[F6 Cadastrar produto]
        F0 --> F7[F7 Editar e inativar]
        F0 --> F8[F8 Avisos de falta]
        F0 --> F10[F10 Auditoria]
        F0 --> F11[F11 Histórico]
        F2 --> F4[F4 Início]
        F2 --> F9[F9 Análise de estoque]
        F2 --> F12[F12 Dashboard]
        F1[F1 Limpeza do Bloco D]
    end
    M1 --> B2
    M2 --> B4
    M3 --> B6
    M4 --> I1[I1 Stack no Docker]
    B0 --> I1
    B2 --> I1
    B6 --> B5
    B9 --> B5
    F0 --> F1
    I1 --> I2[I2 Integração por rota]
    I2 --> I3[I3 Roteiro da demonstração]
    I2 --> I4[I4 Planilha de UAT]
```

### 2.2 O que pode começar hoje

A trilha M está concluída (seção 3), e o Apêndice A fecha o contrato. Tudo o que depende só do mock pode começar:

| Pode começar já | Por quê |
| --- | --- |
| B0, B1, B3 | B1 e B2 já têm as rotas de depósitos e produtos no mock. B3 só mexe no banco e nas entidades. |
| F0, limpeza de F1 | F1 pode remover as páginas em paralelo; seu aceite usa a infraestrutura de F0. |
| Preparação de I1 | Os quatro serviços já sobem; o aceite de status depende de B0, B1 e B2. |

### 2.3 Sugestão de distribuição para cinco pessoas

| Pessoa | Primeiro | Depois |
| --- | --- | --- |
| 1 · Back, integração com o Bling | B0 🧱, B1, B2 | B4, B5, B7 |
| 2 · Back, domínio | B3 | B6, B8, B9 |
| 3 · Front, dados | F0 🧱, F1 | F2, F3, F4, F9, F12 |
| 4 · Front, telas | F5 (após F0) | F6, F7, F8, F10, F11 |
| 5 · Qualidade e integração | Revisão dos PRs, apoio aos 🧪 do back | I1, I2, I4, B10, cobertura até 50% |

Com quatro pessoas, a pessoa 5 sai e as revisões e a trilha I são divididas entre todos. Os exercícios podem trocar de dono sem prejuízo, porque cada um declara as suas dependências. A distribuição usada na Sprint C, para as seis pessoas do grupo, está em [`docs/sprint-c/`](sprint-c/README.md).

### 2.4 Cronograma até 8/12

| Dia | Back | Front | Qualidade e integração |
| --- | --- | --- | --- |
| Seg 30/11 | B0, B1, B3 | F0, F1, F2 | Revisão dos PRs do dia |
| Ter 1/12 | B2 → B4 · B6 | F3, F5, F4 | Apoio aos 🧪 de B1 e B3 |
| Qua 2/12 | B9 · B8 | F6, F7, F8 | I1 (stack no Docker) |
| Qui 3/12 | B5 · B7 | F9, F10, F11, F12 | I2 nas rotas prontas |
| **Sex 4/12** | **Congelamento de funcionalidades:** só integração, correção e teste | | |
| Seg 7/12 | Cobertura até 50%, B10 | Ajustes de UI e acessibilidade | I2 completo, Playwright contra o Spring, I3, I4 |
| **Ter 8/12** | **Entrega** | | |

O fim de semana de 5 e 6/12 é a reserva. Se B3 ou B4 atrasarem, retirar primeiro a reposição agrupada por fornecedor. Auditoria não é corte de prazo.

### 2.5 Cortes combinados

| Item | Situação |
| --- | --- |
| M0 e M5 | Feitos junto com a trilha M (o contrato reforça a fidelidade ao Bling). |
| B10 | Só a seção do README e o Swagger das rotas novas. |
| Reposição por fornecedor no Dashboard (⭐ de B7 e F12) | Opcional; só se sobrar tempo. |
| Auditoria (B9 e F10) | Obrigatória: gravação, consulta e tela. |

### 2.6 Regras de convivência

- **Uma branch por exercício** (`feat/f3-busca`, `feat/b6-movimentacoes`), com PR para a `development`.
- **Base comum:** antes de abrir os exercícios, conferir se `development` contém o mock de Produtos (PR #31), a ampliação de Depósitos/Estoques e Docker (`913e8d9`) e este plano. O PR #30 sozinho não contém esses recursos.
- **O contrato é o Apêndice A.** Qualquer mudança nele é combinada com quem faz o lado oposto e registrada no apêndice no mesmo PR.
- **Arquivos compartilhados:** F0 cria as funções de API do front (exceto `listarAvisos`, `criarAviso` e `resolverAviso`, criadas em F8), e B3 cria todas as entidades do back. Assim os outros exercícios não disputam esses arquivos.

---

## 3. Trilha M — Mock do Bling

> **Referência da trilha:** implementar os campos, envelopes, status, parâmetros e tipos dos recortes do [OpenAPI v3](https://developer.bling.com.br/build/assets/openapi-Dfpp2fup.json). O README distingue comportamentos verificados e hipóteses locais. Aprovação nas suítes do mock não substitui homologação real.

### ✅ Situação: concluída em 28/11/2026

A trilha foi implementada pelo agente. Os exercícios abaixo ficam como registro do que foi feito e de como conferir.

| Entregue | Onde | Conferência |
| --- | --- | --- |
| As 4 operações de Depósitos e as 4 de Estoques, além das 9 de Produtos que já existiam | `mock-bling-api/src/domain/{depositos,estoques}`, `src/routes/` | `npm test` em `mock-bling-api`: 67 testes passando (49 antigos e 18 novos) |
| Recorte oficial das tags Depósitos e Estoques e suíte de aceitação que valida cada resposta contra os schemas | `tests/contract/bling-estoques/` | `npm test` e `node scripts/verify-slice.mjs` na pasta: 3 testes e recorte verificado |
| Seed com 2 depósitos (o `1` é o padrão), coleção de lançamentos e fornecedor em 11 produtos | `mock-bling-api/db.seed.json` | Testes de seed e `test/fornecedor.test.mjs` |
| Serviço `bling-mock` no compose, com volume próprio e healthcheck | `mock-bling-api/Dockerfile`, `docker-compose.yml` | Stack v5 validado em projeto isolado: quatro serviços, front HTTP 200, login via nginx/Spring/MySQL, `/health` ok e saldo 2 no mock. `/api/bling/status` ainda dá 404, como esperado antes de B1. |
| Documentação | `mock-bling-api/README.md`, `docs/mock-bling-api.md`, `tests/contract/bling-estoques/README.md` | — |

Comportamentos que o back precisa conhecer:

- **`filtroSaldoEstoque` tem padrão `1` (só saldo positivo)** na listagem de produtos e nas rotas de saldo, como declara a especificação, e não existe um valor que traga todos. O Apêndice B diz como o back lida com isso.
- **`PUT /depositos/{id}` responde `{ id, alertas }` sem o envelope `data`**, porque é o que a especificação declara.
- **Saída que deixa o saldo negativo é aceita;** quem recusa saída maior que o saldo é o nosso back (B6).
- **Hipóteses locais** (comportamentos que a especificação não define) estão na seção "Limitações e pendências" do README do mock.

Também foram ajustados: o tipo do erro interno do mock (`SERVER_ERROR`, que é o do enum oficial) e um `.gitattributes` em `tests/contract/`, que mantém os recortes em LF. Sem ele, o `core.autocrlf` do Windows muda o hash, e o `verify-slice` do recorte de Produtos já estava falhando por isso.

### Exercício M0 — Contrato das tags Depósitos e Estoques ✅

**Conceito:** um teste de contrato compara o mock com a fonte oficial, para o mock não se afastar do Bling com o tempo.
**Onde:** `tests/contract/bling-estoques/` (pacote próprio, sem dependências, ao lado de `bling-produtos`)
**Depende de:** nada

**Etapas**
1. Extraia da especificação oficial as oito operações das tags `Depósitos` e `Estoques`, com os componentes transitivos e a procedência em `openapi/source.json`.
2. Escreva o `verify-slice.mjs`, que confere o hash, as oito operações e as referências.
3. Escreva a suíte de aceitação: sobe o mock, chama cada operação nos caminhos de sucesso e de erro e valida o status e o corpo contra o schema do recorte, recusando campos não declarados.

**Validação:** `node scripts/verify-slice.mjs` verifica o recorte, e `npm test` passa com o mock completo.

### Exercício M1 — Depósitos ✅

**Conceito:** o saldo do Bling é por depósito, e o Portal movimenta sempre o depósito padrão.
**Onde:** `mock-bling-api/db.seed.json`, `src/domain/depositos/`, `src/routes/depositos.mjs`, `src/app.mjs`, `test/`
**Depende de:** nada

**Etapas**
1. Acrescente ao seed a coleção `depositos` com os dois depósitos que os saldos já usam: `1` "Depósito Geral" (`padrao: true`) e `2` "Depósito Loja 2" (`padrao: false`), ambos com `situacao: 1` e `desconsiderarSaldo: false`.
2. Implemente `GET /Api/v3/depositos`, com `pagina`, `limite`, `descricao` e `situacao`, no envelope `{ "data": [...] }` (Apêndice C.1).
3. Implemente `GET /Api/v3/depositos/{idDeposito}`, com 404 `RESOURCE_NOT_FOUND` para id inexistente.
4. Aplique a autenticação e a simulação de cota que as rotas de produtos já usam.
5. Escreva os testes de leitura e paginação.

**Validação:** `curl -H "Authorization: Bearer bling-test-token" http://127.0.0.1:3002/Api/v3/depositos` devolve os dois depósitos, e a suíte de M0 para Depósitos passa.

### Exercício M2 — Saldos ✅

**Conceito:** o saldo vem de uma rota própria, que exige a lista de produtos.
**Onde:** `src/domain/estoques/`, `src/routes/estoques.mjs`, `test/`
**Depende de:** M1

**Etapas**
1. Implemente `GET /Api/v3/estoques/saldos/{idDeposito}` com `idsProdutos[]` obrigatório, `codigos[]` e `filtroSaldoEstoque` opcionais (Apêndice C.2).
2. Implemente `GET /Api/v3/estoques/saldos` (todos os depósitos), que acrescenta a lista `depositos` por produto.
3. Como o mock não simula reservas, `saldoVirtualTotal` é igual a `saldoFisicoTotal`. Não inclua `saldoMultiempresa`, porque a conta simulada não tem o módulo multiempresa.
4. Responda 400 sem `idsProdutos[]` e 404 para depósito inexistente.
5. Escreva os testes, incluindo saldo negativo (Broca 5 mm) e o filtro de saldo.

**Validação:** `GET /estoques/saldos/1?idsProdutos[]=6423817762` devolve `saldoFisicoTotal: 2` para o Nível de Alumínio, e a suíte de M0 para Estoques passa nas rotas de leitura.

### Exercício M3 — Lançamentos de estoque ✅

**Conceito:** entrada, saída e balanço são o mesmo recurso, `POST /estoques`, com operações diferentes.
**Onde:** `src/domain/estoques/`, `src/routes/estoques.mjs`, `test/`
**Depende de:** M1

**Etapas**
1. Implemente `POST /Api/v3/estoques` com a validação do Apêndice C.3: obrigatórios `produto.id`, `deposito.id`, `operacao` e `quantidade`.
2. Aplique a operação ao saldo do produto no depósito: `E` soma, `S` subtrai (pode ficar negativo) e `B` define o valor.
3. Grave o lançamento na coleção `estoques` (id, produto, depósito, operação, quantidade, preço, custo, observações e data) e responda 201 `{ "data": { "id": ... } }`.
4. Produto ou depósito inexistente responde 400 `VALIDATION_ERROR` com `fields`, porque a especificação declara só 201 e 400 para esta rota.
5. Escreva os testes das três operações e dos erros. Confira que a falha por cota não grava nada.

**Validação:** um `POST` com `operacao: "E"` e `quantidade: 5` no Nível de Alumínio muda o saldo de 2 para 7, e o `GET` de M2 confirma.

### Exercício M4 — Mock no Docker 🧱 ✅

**Conceito:** o mock vira mais um serviço do compose, alcançado pelo back na rede interna.
**Onde:** `mock-bling-api/Dockerfile`, `mock-bling-api/.dockerignore`, `docker-compose.yml`, `.env.example`, `mock-bling-api/README.md`
**Depende de:** nada

**Etapas**
1. Crie o `Dockerfile` (Node 20+, `npm ci --omit=dev`, `npm start`) e o `.dockerignore` (sem `node_modules` e sem `db.json`).
2. Acrescente o serviço `bling-mock` ao compose da raiz, como no Apêndice E.1: `BLING_MOCK_HOST=0.0.0.0`, a base em um volume e a porta 3002 publicada para depuração.
3. Documente no README do mock como zerar a base no Docker (`docker compose down -v` zera banco e mock juntos).

**Validação:** `docker compose up --build bling-mock` sobe o mock, e `curl http://localhost:3002/health` responde.

### Exercício M5 — Fornecedor no seed ⭐ ✅

**Conceito:** o detalhe do produto no Bling traz o fornecedor; com ele, o Dashboard volta a agrupar a reposição por fornecedor.
**Onde:** `mock-bling-api/db.seed.json`, testes de seed
**Depende de:** nada

**Etapas**
1. Preencha o campo `fornecedor` de alguns produtos do seed, no formato do schema de detalhe da especificação (`fornecedor.id`, `fornecedor.contato`, `fornecedor.codigo`).
2. Atualize os testes de seed.

**Validação:** `GET /produtos/6423817751` traz o fornecedor no detalhe.

---

## 4. Trilha B — Backend

> O back deixa de ter regra de saldo própria: ele lê o saldo no Bling, aplica as nossas regras de tela (saída maior que o saldo, motivo obrigatório) e grava o histórico só depois que o Bling confirma.

### Exercício B0 — Configuração 🧱

**Conceito:** URL e token do mock vêm do ambiente; o autenticador do Bling real será outro.
**Onde:** `application.properties`, `docker-compose.yml` (serviço `backend`), `.env.example`
**Depende de:** nada (o compose depende de M4 para subir junto)

**Etapas**
1. Acrescente `bling.api.url`, `bling.api.token` e os tempos limite ao `application.properties`, como no Apêndice E.2.
2. Acrescente `BLING_API_URL` e `BLING_API_TOKEN` ao serviço `backend` do compose e ao `.env.example`, e faça o `backend` depender do `bling-mock` (Apêndice E.1).
3. 🧪 Use o JUnit Jupiter gerenciado pelo Spring Boot (6.0.3 no BOM 4.1.1), Mockito e `spring-test`. Teste a configuração padrão e por ambiente e faça o Surefire falhar com zero testes. Gere o relatório JaCoCo desde B0; a regra obrigatória de 50% entra em B10 (E.5). O Dockerfile atual roda `package`; execute `verify` para medir e verificar cobertura.

**Validação:** a aplicação sobe com e sem as variáveis definidas; `./mvnw verify` roda os testes e gera o relatório do JaCoCo.

### Exercício B1 — Cliente do Bling

**Conceito:** um único ponto conhece o Bling. Ele monta as requisições, envia o token e traduz os erros do Bling para o nosso formato.
**Onde:** pacote novo `com.portalblox.bling` (`BlingProperties`, `BlingClient`, records de entrada e saída, `BlingException`), `exception/GlobalExceptionHandler`, `controller/BlingController`
**Depende de:** nada (usa as rotas de produtos que o mock já tem)

**Etapas**
1. Crie `BlingProperties` com `@ConfigurationProperties("bling.api")` e um `RestClient` com a URL base, o cabeçalho `Authorization: Bearer <token>` e os tempos limite. O `RestClient` já vem no Spring; não precisa de dependência nova.
2. Crie os records que espelham o Bling (`BlingProduto`, `BlingSaldo`, `BlingDeposito`, `BlingLancamento`) e os métodos do Apêndice B: listar, buscar, criar e alterar produto, alterar situação, listar depósitos, buscar saldos e lançar estoque.
3. Crie `BlingException` e o tratamento no `GlobalExceptionHandler`, com a tradução do Apêndice A.1. Os `fields[].element` do Bling viram `erros[].campo`.
4. Crie `GET /bling/status` (Apêndice A.12), que chama `GET /depositos` e responde se a conexão funciona.
5. 🧪 Teste o `BlingClient` com `MockRestServiceServer` (do `spring-test`, ligado ao `RestClient.Builder`): o token vai no cabeçalho, o envelope `data` é lido, e 400 com `fields`, 401, 404, 429 e falha de conexão viram a `BlingException` certa. Teste a tradução no `GlobalExceptionHandler` com `@WebMvcTest`.

**Validação:** os testes passam; com o mock no ar, `GET /bling/status` responde `conectado: true`; com o token errado, 502; com o mock parado, 503; com `BLING_MOCK_QUOTA=second`, 429 desde a primeira chamada autorizada. O mock injeta a falha, não conta chamadas.

### Exercício B2 — Depósito padrão

**Conceito:** o depósito padrão é descoberto no Bling e guardado em memória, porque raramente muda.
**Onde:** `com.portalblox.bling.DepositoService`, `BlingController`
**Depende de:** B1, M1

**Etapas**
1. Crie `DepositoService.depositoPadrao()`, que chama `GET /depositos?situacao=1`, escolhe o que tem `padrao: true` e guarda o resultado.
2. Sem depósito padrão, lance o erro 502 "Nenhum depósito padrão configurado no Bling.".
3. Em `GET /bling/status`, consulte o Bling a cada chamada e atualize o depósito em cache. Teste parar o mock depois de preencher o cache: o status deve responder 503.
4. 🧪 Com Mockito no lugar do `BlingClient`: escolhe o depósito com `padrao: true`, chama o Bling uma vez só nas chamadas seguintes e lança o erro quando não há padrão.

**Validação:** os testes passam; `GET /bling/status` mostra `depositoPadrao: { "id": 1, "descricao": "Depósito Geral" }`.

### Exercício B3 — Banco v6 e limpeza

**Conceito:** o esquema muda junto com as entidades, porque o Hibernate só valida (`ddl-auto=validate`).
**Onde:** `backend/database/Dockerfile` (copiar v6 em vez de v5), `script-banco-v6.sql`, `zz-seed-demo.sql`, entidades, repositórios, queries JPQL, filtros, controllers, DTOs e mappers que referenciam produto.
**Depende de:** nada. **Faça cedo:** B4 a B9 dependem dele.

**Etapas**
1. Escreva `script-banco-v6.sql` como no Apêndice D: sem `produtos`, `produto_localizacoes`, `categorias` e `fornecedores`; com `movimentacoes_estoque` e `avisos_falta` guardando o id do Bling e a cópia do código e do nome; com a tabela `auditoria`.
2. Atualize o seed: usuários, perfis e configurações como hoje; movimentações e um aviso de demonstração usando ids de produtos do mock.
3. Ajuste as entidades `MovimentacaoEstoque` e `AvisoFalta`, os enums (`MotivoMovimentacao` com `AVARIA` e `OUTRO`; `TipoMovimentacao` sem `ESTORNO`) e crie `Auditoria` com o repositório.
4. Remova `Produto`, `ProdutoLocalizacao`, `Categoria`, `Fornecedor`, `OrigemMovimentacao`, os repositórios, os controllers, os services, os DTOs, os mappers e as exceções que só existiam por eles, incluindo toda a parte de fornecedores.
5. Onde um service ainda precisar de produto (movimentações, dashboard, avisos), deixe o método respondendo 501 com um comentário apontando o exercício que o refaz.
6. 🧪 Testes unitários dos mappers de movimentação e de aviso (a cópia do código e do nome vai para o DTO) e dos enums novos. Apague os testes que dependiam das classes removidas.

**Validação:** em projeto Compose de demonstração com volumes novos, o Hibernate valida o v6 e Márcia entra. Aceitar `produto_id=6423817753` (`BIGINT` no banco, `Long` inclusive nos filtros e resumos Java) e saldos históricos negativos. Em B6, ajustar a Broca 5 mm de −1 para 0 e consultar esse registro pelo ID grande. Não migrar nem apagar o volume v5 do grupo. Depois do merge, o back v6 não sobe contra o volume v5: o grupo passa a usar no dia a dia um projeto Compose v6 próprio.

### Exercício B4 — Produtos: leitura

**Conceito:** o nosso `Produto` é montado com três fontes: o detalhe do Bling, o saldo do depósito padrão e o mínimo global.
**Onde:** `controller/ProdutoController`, `service/ProdutoService`, `mapper/ProdutoMapper`, `dto/ProdutoResponseDto`
**Depende de:** B2, B3, M2

**Etapas**
1. Reescreva `GET /produtos/{id}`: busca o detalhe no Bling, o saldo físico no depósito padrão e monta o `Produto` com o mapeamento do Apêndice A.4.
2. Percorra todas as páginas de cada filtro de saldo e deduplique por ID. Carregue os detalhes necessários à busca por localização; aplique a busca do Apêndice A.4 e ordene antes de recortar a página do Portal. Busque os saldos da página.
3. Teste a busca por nome sem acento, SKU com zeros iniciais e localização; com mais de 100 itens de um mesmo filtro, confira páginas consecutivas sem omissões nem duplicatas.
4. Calcule `estoqueMinimoEfetivo` com o mínimo do Bling ou, se for 0 ou ausente, com o mínimo global.
5. 🧪 Com Mockito: valide o mapeamento de A.4, mínimo global quando o do Bling é 0, busca por SKU, saldo 0 quando ausente nas duas consultas bem-sucedidas, negativo no filtro 2 e 404 para produto inexistente. Uma consulta de saldo que falhou não equivale a saldo zero.

**Validação:** os testes passam; `GET /produtos?termo=nível` devolve o Nível de Alumínio com `quantidade: 2`, `localizacao: "D2"` e `estoqueMinimoEfetivo: 3`; `GET /produtos?termo=000402` devolve o mesmo produto; um id inexistente responde 404.

### Exercício B5 — Produtos: escrita

**Conceito:** cadastrar com saldo inicial são duas chamadas ao Bling, e a segunda vira a primeira linha do histórico.
**Onde:** `ProdutoController`, `ProdutoService`, DTOs de criação e edição
**Depende de:** B4, B6 e B9. Para a foto, B5 inclui ajustar no mock a leitura da imagem principal após gravar mídia e cobrir o fluxo no contrato de Produtos.

**Etapas**
1. `POST /produtos`: recuse código repetido (409) consultando `codigos[]`, crie no Bling com `tipo: "P"`, `formato: "S"` e `situacao: "A"` e, se `quantidadeInicial > 0`, lance um balanço (`B`) no depósito padrão e registre `SALDO_INICIAL`.
2. `PATCH /produtos/{id}`: envie ao Bling só os campos recebidos, recuse produto inativo (422) e código de outro produto (409).
3. `POST /produtos/{id}/inativar`: `PATCH /produtos/{id}/situacoes` com `situacao: "I"`; produto já inativo responde 422.
4. Registre a auditoria das três ações, inclusive a criação confirmada se o balanço posterior falhar. Para POST/PATCH bem-sucedido, use o ID retornado para reler detalhe e saldo e montar o `Produto`. Teste criar e editar foto, recarregar o detalhe e encontrar a nova URL. Teste 409 no cadastro e na edição com os SKUs `000103` e `000104`.
5. 🧪 Com Mockito: código repetido responde 409 sem criar no Bling; saldo inicial chama o lançamento `B` e registra `SALDO_INICIAL`; quantidade inicial 0 não lança; a edição envia só os campos recebidos; inativar um inativo responde 422.

**Validação:** os testes passam; cadastrar "Trena 3 m", código `000403`, com quantidade inicial 4, faz o produto aparecer na busca com 4 unidades e no histórico como saldo inicial; editar o mínimo para 6 aparece na auditoria como "Estoque mínimo: padrão → 6"; inativar o tira da busca.

### Exercício B6 — Movimentações

**Conceito:** o back confere a regra, lança no Bling e só grava o histórico com a confirmação.
**Onde:** `MovimentacaoController`, `MovimentacaoService`, `MovimentacaoMapper`, DTOs
**Depende de:** B2, B3, M3

**Etapas**
1. Reescreva `POST /movimentacoes` na ordem do Apêndice A.6: valida os campos, confere produto e usuário ativos, lê o saldo físico, recusa saída maior que o saldo (422), lança no Bling e grava a movimentação com o saldo antes e depois e o id do lançamento.
2. Monte o texto de `observacoes` enviado ao Bling: `Portal Óttimos · <nome do usuário> · <tipo ou motivo> · <observação> · <documento>`, sem as partes vazias, cortado em 255 caracteres.
3. Ajuste `GET /movimentacoes` para devolver o produto a partir da cópia gravada (id, código e nome).
4. Crie `GET /movimentacoes/produtos`, com os produtos que já tiveram movimentação, para o filtro do Histórico.
5. 🧪 Com Mockito: saída maior que o saldo responde 422 e `verify(blingClient, never())` no lançamento; entrada, saída e ajuste calculam o saldo antes e depois; o texto de `observacoes` sai sem partes vazias e com no máximo 255 caracteres; falha no Bling não grava a movimentação.

O GET e o POST não formam uma transação no Bling. Serializar operações concorrentes do próprio Portal para o mesmo produto e depósito durante leitura, validação, lançamento e registro. Testar duas saídas disputando a última unidade na instância da POC. Isso não bloqueia vendas externas; `quantidadeAntes` é o saldo observado e `quantidadeDepois` é o saldo calculado, não uma leitura certificada após o POST.

**Validação:** entrada de 5 no Nível de Alumínio: 201, saldo observado 2, saldo calculado 7 e saldo 7 no mock. Saída de 100: 422 após ler o saldo, sem `POST /estoques`. Testar também timeout após envio e falha de persistência após confirmação: não repetir o lançamento.

### Exercício B7 — Análise de estoque e Dashboard

**Conceito:** a análise percorre o catálogo ativo do Bling e aponta o que tem número inválido ou de atenção.
**Onde:** `controller/AnaliseEstoqueController`, `service/AnaliseEstoqueService`, `DashboardService`, `ConfiguracaoService`
**Depende de:** B4

**Etapas**
1. Crie `GET /analise-estoque`: percorre `GET /produtos?criterio=2&tipo=PS` página a página com `filtroSaldoEstoque` 0, 1 e 2, busca detalhes e saldos e classifica cada produto em `NEGATIVO`, `ZERADO`, `BAIXO` ou `OK` (Apêndice A.5).
2. Reescreva os números do catálogo em `GET /dashboard/resumo` (ativos, baixo estoque, zerados e negativos) com a mesma classificação. Os números de movimentação continuam vindo do nosso banco.
3. Calcule `produtosComMinimoProprio` em `GET /configuracoes` com o mesmo percurso.
4. ⭐ Acrescente `fornecedor: { id, nome }` ou `null` aos itens da análise a partir de `fornecedor.contato`. O `fornecedor.id` do Bling identifica o vínculo e não serve para agrupar produtos.
5. 🧪 Com uma lista de produtos simulada: a classificação nos quatro casos (incluindo quantidade igual ao mínimo, que é `BAIXO`), a ordem do Apêndice A.5 e os totais do Dashboard.

**Validação:** os testes passam; com o seed do mock, a análise lista a Broca 5 mm como negativa, as Brocas 4 mm e 6 mm como zeradas (a de 4 mm tem saldo só no depósito 2) e as Brocas 3 mm e 8 mm, o Parafuso, a Porca e o Nível de Alumínio como baixo estoque; o Dashboard mostra 9 ativos, 5 em baixo estoque, 2 zerados e 1 negativo.

### Exercício B8 — Avisos de falta

**Conceito:** o aviso continua nosso, mas o produto é validado no Bling e copiado no momento do aviso.
**Onde:** `AvisoFaltaController`, `AvisoFaltaService`, `AvisoFaltaMapper`
**Depende de:** B3, B4

**Etapas**
1. No `POST /avisos-falta`, busque o produto no Bling (404 se não existir, 422 se inativo) e grave o código e o nome junto com o aviso.
2. No v6, garantir no banco no máximo um aviso ABERTO por produto, permitindo vários RESOLVIDOS (por exemplo, índice único sobre o ID condicional, nulo nos resolvidos). Incrementar atomicamente e tratar inserções concorrentes sem perder o segundo aviso. Testar no MySQL dois envios simultâneos: 201 e 200, um aberto com contador 2; após resolver, um novo aviso pode abrir.
3. 🧪 Com Mockito: produto inexistente responde 404, inativo responde 422, o segundo aviso aberto soma, e o código e o nome são gravados.

**Validação:** os testes passam; dois avisos seguidos para a Fita Métrica respondem 201 e 200 (`somado: true`); um aviso para a Arruela Lisa (inativa) responde 422.

### Exercício B9 — Auditoria

**Conceito:** auditoria é o registro das ações que não são movimento de estoque, com quem fez e o que mudou.
**Onde:** `service/AuditoriaService`, `controller/AuditoriaController`, `UsuarioService`, `ConfiguracaoService`, leitura do cabeçalho `X-Usuario-Id`
**Depende de:** B3

**Etapas**
1. Crie `AuditoriaService.registrar(autorId, acao, alvo, detalhe)`.
2. Leia o autor pelo cabeçalho `X-Usuario-Id` nas rotas da tabela A.2. Sem o cabeçalho nessas rotas, responda 400 "Informe o usuário que fez a ação.".
3. Registre as ações de usuários (criar, editar, desativar, alterar senha) e de configuração. As de produto ficam com B5, que usa este service.
4. Crie `GET /auditoria` com os filtros do Apêndice A.11.
5. 🧪 Unitário do `AuditoriaService` e `@WebMvcTest` das rotas da tabela A.2: sem `X-Usuario-Id`, 400; com ele, a auditoria é registrada com o autor certo.

**Validação:** os testes passam; desativar o Valdir como Márcia aparece em `GET /auditoria` como "USUARIO_DESATIVADO", com a Márcia como autora.

### Exercício B10 — Swagger e README

**Onde:** `controller/docs/`, `backend/README.md`
**Depende de:** B4 a B9

**Etapas**
1. Atualize as interfaces de documentação com as rotas e os exemplos novos, usando os dados do seed do mock.
2. Remova do Swagger e do README as rotas que saíram (Apêndice A.13) e documente as variáveis do Bling.
3. 🧪 Rode `./mvnw verify` e cite no README a cobertura do relatório do JaCoCo. Abaixo de 50%, os testes que faltam vêm primeiro dos services com menos cobertura no relatório.

**Validação:** a cobertura está em 50% ou mais; o Swagger lista exatamente as rotas do Apêndice A, e cada "Try it out" funciona com o seed.

---

## 5. Trilha F — Frontend

> Os exercícios da trilha F rodam contra o mock do front (`npm run dev:mock`), atualizado em F0. Cada um pode ir para o Spring pela integração I2 assim que a rota existir no back.
>
> **Testes E2E na própria trilha:** cada exercício escreve o seu teste em `frontend/e2e/`, com Playwright, rodando contra o Vite e o mock do front, que tem dados previsíveis. Em I2, a mesma suíte roda contra o stack do Docker, trocando só a URL base. Estados de erro (429, 503) são simulados no próprio teste com `page.route`, sem depender do back.

### Exercício F0 — Mock do front e funções de API 🧱

**Conceito:** o mock do front imita o contrato V1 para as telas avançarem antes do back; as funções de API ficam prontas de uma vez, para os exercícios não disputarem arquivos.
**Onde:** `frontend/mock/db.seed.json`, `frontend/mock/server.cjs`, `entities/*/api`, `entities/*/index.js`, entidade nova `entities/auditoria`, `shared/api/http.js`, `entities/sessao/model/SessaoProvider.jsx`
**Depende de:** nada

**Etapas**
1. Refaça o seed do mock do front com os produtos não excluídos do seed do mock do Bling (os mesmos ids, códigos, saldos do depósito 1 e situações), já no formato `Produto` do Apêndice A.4, e com movimentações, avisos e auditoria de exemplo.
2. Reescreva as rotas do `server.cjs` para o Apêndice A: produtos (`termo`, `situacao`, `pagina`, `limite`), cadastro, edição, inativação, análise, movimentações com `/produtos`, auditoria e dashboard. Remova as rotas da prévia do Bling.
3. Acrescente a variável `MOCK_FALHA_BLING` (`429` ou `503`): com ela definida, toda rota que no back falaria com o Bling responde esse erro, para testar as mensagens.
4. Crie as funções de API: `criarProduto`, `editarProduto`, `inativarProduto` e `listarAnaliseEstoque` em `produto`; `listarProdutosMovimentados` em `movimentacao`; `listarAuditoria` na entidade nova `auditoria`. Ajuste `listarProdutos` para os novos filtros.
5. No `http.js`, crie `definirUsuarioAtual(id)` e um interceptor que envia `X-Usuario-Id` quando houver usuário. Chame `definirUsuarioAtual` no `SessaoProvider` ao entrar, ao restaurar a sessão e ao sair. *(O `shared` não pode importar a sessão, que fica em `entities`; por isso a sessão avisa o `shared`, e não o contrário.)*
6. 🧪 Instale o `@playwright/test` como dependência de desenvolvimento e crie `playwright.config.js`: testes em `e2e/`, um worker só (o mock guarda estado), URL base de `PW_BASE_URL` com padrão `http://localhost:5173`, e `webServer` que roda `npm run mock:reset` e `npm run dev:mock` quando `PW_BASE_URL` não estiver definida. Crie `e2e/apoio.js` com `entrar(page, email)` e o script `npm run e2e`.
7. 🧪 Escreva `e2e/sessao.spec.js`: Ronaldo entra e vê o Início; a requisição seguinte leva `X-Usuario-Id`; sair volta ao login.

**Validação:** `npm run e2e` passa; `npm run dev:mock` sobe sem erro; `GET /api/produtos?termo=broca` devolve as cinco brocas; na aba Network, as requisições depois do login levam o cabeçalho `X-Usuario-Id`.

### Exercício F1 — Limpeza do Bloco D e da origem

**Conceito:** remover código também é refatoração: menos telas mortas, menos itens no menu, menos manutenção.
**Onde:** `pages/divergencias`, `pages/resolver-divergencia`, `pages/importar-produtos`, `pages/integracao-bling`, `entities/divergencia`, `entities/integracao`, `app/router/router.jsx`, `shared/config/rotas.js`, `widgets/cabecalho/config/itensMenu.js`, `entities/movimentacao` (`SeloOrigem`, `ROTULOS_ORIGEM`, `ESTORNO`), `widgets/ultimas-movimentacoes`
**Depende de:** F0 para executar o Playwright; a remoção pode começar antes.

**Etapas**
1. Apague as quatro páginas e as duas entidades, e tire as rotas e os itens de menu.
2. Tire a coluna "Origem" das últimas movimentações, o `SeloOrigem` e os rótulos de origem e de estorno.
3. Rode `npm run lint` e `npm run build`.

🧪 **Playwright:** `e2e/menu.spec.js`: como Márcia, o menu não tem Divergências, Integração nem Importar; `/divergencias` mostra "Página não encontrada".

**Validação:** o menu do administrador não tem mais Divergências, Integração nem Importar; `/divergencias` mostra "Página não encontrada"; lint e build passam.

### Exercício F2 — Produto do Bling

**Conceito:** quando o dado muda de forma (lista virou texto, saldo pode ser negativo), o ajuste fica concentrado na entidade, e as telas que a usam nem percebem.
**Onde:** `entities/produto` (`lib`, `model/situacao.js`, `ui`), `widgets/cartao-produto`
**Depende de:** F0

**Etapas**
1. Troque `localizacoes` (lista) por `localizacao` (texto) em `formatarLocalizacoes` (renomeie para `formatarLocalizacao`) e em quem a usa.
2. Acrescente a situação `NEGATIVO` em `calcularSituacao` (quantidade abaixo de zero) e a ordem dela em `ordenarPorCriticidade`, antes de `ZERADO`.
3. Acrescente ao `SeloSituacao` o selo "Negativo" com a variante de erro, ícone e texto oculto "(estoque negativo)".
4. No `CartaoProduto`, mostre a localização única e "Padrão: N un." quando `estoqueMinimo` for `null`.

🧪 **Playwright:** `e2e/produto.spec.js`: o Detalhe da Broca 5 mm mostra "−1 un." e o selo "Negativo"; o do Nível de Alumínio mostra "D2" e o selo "Baixo".

**Validação:** a Broca 5 mm mostra "−1 un." com o selo "Negativo"; o Detalhe do Nível de Alumínio mostra "D2" e o selo "Baixo".

### Exercício F3 — Busca no back

**Conceito:** com um catálogo grande, filtrar no navegador deixa de servir; a busca passa a ser paginada no servidor.
**Onde:** `pages/busca`, `entities/produto` (remover `filtrarProdutos`)
**Depende de:** F0

**Etapas**
1. Troque a busca local por `listarProdutos({ termo, pagina: 1, limite: 25 })`, refazendo a chamada quando o termo da URL mudar.
2. "Carregar mais" pede a página seguinte e acrescenta os itens; o botão some quando a página vier com menos de 25.
3. Remova `filtrarProdutos` da entidade e do `index.js`.
4. Mantenha o mínimo de 2 letras, a mensagem de lista vazia e os estados de carregando e erro.

🧪 **Playwright:** `e2e/busca.spec.js`: "nível" e "000402" acham o Nível de Alumínio; "a" mostra o aviso de 2 letras; um termo sem resultado mostra a mensagem de lista vazia.

**Validação:** “nível”, “nivel”, “000402” e “D2” encontram o Nível de Alumínio. Com dados de teste de mais de 25 resultados, “Carregar mais” pede `pagina=2` e mantém os itens da primeira página.

### Exercício F4 — Início pela análise de estoque

**Onde:** `widgets/painel-baixo-estoque`
**Depende de:** F2

**Etapas**
1. Troque `listarProdutos` por `listarAnaliseEstoque()` e mostre os 6 primeiros, ordenados por criticidade.
2. Corrija a legenda para "Igual ou abaixo da qtd. mínima", que é a regra real.

🧪 **Playwright:** `e2e/inicio.spec.js`: os cards do Início aparecem na ordem Broca 5 mm, Broca 4 mm, Broca 6 mm, Broca 8 mm (as duas zeradas empatam e seguem o nome, como em A.5).

**Validação:** o Início mostra a Broca 5 mm (negativa) primeiro, depois as Brocas 4 mm e 6 mm (zeradas no depósito padrão) e, entre as de baixo estoque, a Broca 8 mm, que está mais longe do mínimo.

### Exercício F5 — Saída e erros do Bling

**Conceito:** quando a tela passa a depender de um terceiro, os erros dele precisam de mensagem própria e não podem apagar o que a pessoa digitou.
**Onde:** `entities/movimentacao` (`MOTIVOS_SAIDA`, frases), `features/registrar-movimentacao`
**Depende de:** F0

**Etapas**
1. Deixe só `AVARIA` ("Avaria") e `OUTRO` ("Outro") em `MOTIVOS_SAIDA`; "Outro" continua exigindo descrição.
2. No `ModalConfirmarMovimentacao`, troque a leitura direta de `erro.response.data` por `obterMensagemErro`.
3. Preserve os dados do modal. Ofereça “Tentar de novo” apenas se o back confirmar que não houve lançamento; se a escrita foi enviada e não houve confirmação, oriente conferir o saldo e não ofereça reenvio (A.1). Aplique também a falha de rede sem resposta ao POST.

🧪 **Playwright:** `e2e/movimentacoes.spec.js`: entrada de 5 no Nível de Alumínio mostra o toast com "7 un."; saída de 100 bloqueia o botão; o motivo só oferece Avaria e Outro; com `page.route` respondendo 503 no `POST /api/movimentacoes`, o modal mostra a mensagem do Bling e mantém os dados.

**Validação:** carregue o produto normalmente e injete a falha apenas no POST. Teste recusa antes do lançamento e resultado incerto separadamente. A falha global `MOCK_FALHA_BLING` serve para testar indisponibilidade desde a leitura, não para chegar ao modal.

### Exercício F6 — Cadastrar produto

**Conceito:** um formulário novo montado só com peças que já existem (`CampoTexto`, `CampoAreaTexto`, `Botao`, `Faixa`), seguindo o padrão de hook de ação das outras features.
**Onde:** `features/cadastrar-produto/` (novo), `pages/cadastrar-produto/` (nova, rota `/produtos/novo`, só Admin), `pages/inicio` (aba "Cadastrar produto"), `shared/config/rotas.js`
**Figma:** não há frame. Siga o layout do TL12 (Editar produto, `3:41581`) e os textos do brief.
**Depende de:** F0

**Etapas**
1. Crie a rota `/produtos/novo` dentro de `ExigeAdmin` e ligue a aba "Cadastrar produto" do Início a ela; para o operador, a aba não aparece.
2. Monte o formulário: Código (obrigatório), Nome (obrigatório), Preço, Descrição, Marca, Unidade (padrão "UN"), Localização, Estoque mínimo (vazio usa o padrão de Configurações), URL da foto e Quantidade inicial (padrão 0).
3. Valide no front: código e nome obrigatórios, números inteiros não negativos em quantidade e mínimo, preço não negativo.
4. Envie com `criarProduto`; erro 409 vai para o campo Código; sucesso leva ao Detalhe do produto novo com o toast "Produto cadastrado.". Se o 201 vier com `aviso` (`PARCIAL`), vá ao Detalhe do produto criado mostrando a mensagem do aviso no lugar de "Produto cadastrado.", sem reenviar o cadastro. Com `INCERTO` ou resposta perdida, preserve os dados e oriente a buscar o código antes de cadastrar de novo.

🧪 **Playwright:** `e2e/cadastro.spec.js`: Márcia cadastra a Trena 3 m e chega ao Detalhe com "4 un."; repetir o código mostra o erro no campo Código; para o Ronaldo, a aba "Cadastrar produto" não aparece.

**Validação:** como Márcia, cadastrar "Trena 3 m", código `000403`, com 4 unidades leva ao Detalhe com "4 un."; repetir o código mostra o erro no campo Código.

### Exercício F7 — Editar e inativar produto

**Conceito:** o mesmo card em dois modos, leitura e edição, controlado por um estado da página. Substitui o exercício 4.2 do `PLANO-FRONTEND.md`.
**Onde:** `features/editar-produto/`, `features/inativar-produto/`, `widgets/cartao-produto/`
**Figma:** `3:41581` (edição) e `3:41274` (inativar)
**Depende de:** F0

**Etapas**
1. "Editar" troca o card para edição com Nome, Código, Preço, Descrição, Marca, Localização, Estoque mínimo e URL da foto. A quantidade fica bloqueada, com "Muda só por movimentação". Não há mais o cadeado "Vem do Bling": o Portal agora edita o Bling.
2. "Salvar alterações" envia com `editarProduto` só os campos alterados; o toast é "Alterações salvas." e o card volta à leitura com os dados devolvidos.
3. "Inativar produto" abre o modal "Inativar <nome>?" / "O produto sai da busca. O histórico de movimentações é mantido.", chama `inativarProduto` e leva ao Início com o toast "Produto inativado. O histórico foi mantido.".
4. Tire o "Em breve" dos dois botões.

🧪 **Playwright:** `e2e/edicao.spec.js`: mudar o mínimo do Nível de Alumínio para 1 tira o selo "Baixo" (o teste volta o mínimo para 3 no fim); inativar um produto criado no próprio teste leva ao Início com o toast, e a busca não o encontra mais. Não há reativação: a Fita Métrica, usada por F8, não deve ser inativada no teste.

**Validação:** mudar o mínimo do Nível de Alumínio para 1 tira o selo "Baixo"; inativar um produto o tira da busca.

### Exercício F8 — Avisos de falta

**Conceito:** um widget que reage a uma ação de outra parte da tela.
**Onde e checklist:** os mesmos do exercício 4.1 do `PLANO-FRONTEND.md`. O contrato de avisos não mudou; só o id do produto passou a ser o do Bling.
**Depende de:** F0

🧪 **Playwright:** `e2e/avisos.spec.js`: Valdir avisa falta da Fita Métrica; um segundo aviso mostra o toast de aviso somado; Márcia vê o aviso no Início, resolve, e a linha some.

**Validação:** Valdir avisa falta da Fita Métrica; Márcia vê o aviso no Início e o resolve.

### Exercício F9 — Análise de estoque

**Conceito:** filtros na URL e uma tabela de diagnóstico, reaproveitando os padrões do Histórico.
**Onde:** `pages/analise-estoque/` (nova, rota `/analise`, só Admin), `widgets/cabecalho/config/itensMenu.js`, `shared/config/rotas.js`
**Figma:** use o layout do TL14 (`3:41693`), sem as colunas de Portal e Bling.
**Depende de:** F2

**Etapas**
1. Crie a rota e o item de menu "Análise de estoque" (selo ADMIN), no lugar de Divergências.
2. Texto da tela: "Produtos do Bling com número inválido ou abaixo do mínimo. Resolva do mais crítico para o menos crítico.".
3. Filtros como etiquetas, guardados na URL: "Todos", "Negativos", "Zerados" e "Baixo estoque".
4. Tabela: Produto (código – nome, link para o Detalhe) · Localização · Quantidade · Mínimo · Situação (selo).
5. Estados de carregando, erro com "Tentar de novo" e vazio ("Nenhum produto com número inválido agora.").

🧪 **Playwright:** `e2e/analise.spec.js`: o filtro "Negativos" mostra só a Broca 5 mm; recarregar a página mantém o filtro; o nome do produto leva ao Detalhe.

**Validação:** o filtro "Negativos" mostra só a Broca 5 mm, e a URL guarda o filtro depois do F5.

### Exercício F10 — Auditoria

**Conceito:** a mesma estrutura do Histórico (filtros na URL, lista em frases, carregar mais), aplicada a outro tipo de registro.
**Onde:** `entities/auditoria` (frases e rótulos), `pages/auditoria/` (nova, rota `/auditoria`, só Admin), menu
**Figma:** use o layout do TL11 (Histórico, `3:41512`).
**Depende de:** F0

**Etapas**
1. Crie a rota e o item de menu "Auditoria" (selo ADMIN).
2. Filtros na URL: Usuário, Ação e Período.
3. Cada linha em frase, por exemplo "Márcia editou Nível de Alumínio 60 cm: estoque mínimo 3 → 1", com a data relativa.
4. Carregar 25 por vez, com os estados de carregando, erro e vazio.

🧪 **Playwright:** `e2e/auditoria.spec.js`: depois de editar um produto e desativar um usuário criado no próprio teste, as duas frases aparecem no topo, e o filtro por ação deixa só uma.

**Validação:** depois de editar um produto e desativar um usuário, as duas ações aparecem no topo, e o filtro por ação mostra só uma delas.

### Exercício F11 — Histórico com produtos do histórico

**Onde:** `pages/historico` (`FiltrosHistorico`), `entities/movimentacao`
**Depende de:** F0

**Etapas**
1. O filtro de produto passa a usar `listarProdutosMovimentados()`, em vez do catálogo inteiro.
2. Confira que as frases usam o nome gravado no momento da operação, e que o link leva ao Detalhe mesmo de um produto inativo.

🧪 **Playwright:** `e2e/historico.spec.js`: o filtro de produto lista só produtos com movimentação; filtrar por um deles mostra só as frases dele.

**Validação:** o filtro de produto lista só os produtos que tiveram movimentação, e um produto inativado continua aparecendo nas frases antigas.

### Exercício F12 — Dashboard

**Onde:** `pages/dashboard` (`DashboardPage`, `lib/indicadoresEstoque.js`, `CardIndicador`)
**Depende de:** F2

**Etapas**
1. Use `listarAnaliseEstoque()` para identificar zerados e negativos. Para cada um mostre “Última movimentação registrada no Portal” com data ou “Sem data registrada”. Não calcule a duração do estoque zerado: vendas externas não estão no histórico.
2. A reposição vira uma lista única ordenada pelo que falta; ⭐ com o fornecedor vindo da análise (M5 e B7), volte a agrupar por fornecedor.
3. O card "Zerados" passa a mostrar também os negativos, por exemplo "2 zerados · 1 negativo".

🧪 **Playwright:** `e2e/dashboard.spec.js`: conferir os indicadores do seed e a Broca 5 mm entre os produtos sem saldo, com data local ou “Sem data registrada”.

**Validação:** os totais batem com a Análise de estoque, sem atribuir uma data de ruptura à Broca 5 mm.

---

## 6. Trilha I — Integração

### Exercício I1 — Stack completo no Docker

**Depende de:** B0, B1 e B2 (M4 já está pronto).
**Etapas**
1. Suba tudo pela raiz: banco, mock do Bling, back e front.
2. Confira `GET /api/bling/status` pelo front em `http://localhost:8081`.

**Validação:** em um projeto Compose de demonstração com volumes novos, os quatro serviços sobem, o login funciona em `localhost:8081` e `/api/bling/status` devolve o depósito padrão. Use o mesmo nome de projeto nos comandos de subida e limpeza; não remova volumes da instalação do grupo.

### Exercício I2 — Integração por rota 🔌

Conforme cada exercício do back fica pronto, a rota correspondente entra no `ROTAS_NO_SPRING` do `.env.local` e as telas são testadas contra o Spring. No Docker, todas já vão para o Spring.

| Quando ficar pronto | Acrescentar ao `ROTAS_NO_SPRING` | Telas a testar |
| --- | --- | --- |
| B4 e B5 | `produtos` | Busca, Detalhe, Cadastrar, Editar, Inativar |
| B6 | `movimentacoes` | Entrada, Saída, Ajuste, Histórico |
| B7 | `analise-estoque`, `dashboard`, `configuracoes` | Início, Análise, Dashboard, Configurações |
| B8 | `avisos-falta` | Avisos de falta |
| B9 | `auditoria` (`usuarios` já está no Spring desde o E.4; retestar) | Auditoria, Usuários |
| B1 | `bling` | Nenhuma tela; só a conferência de I1 |

🧪 **Playwright contra o Spring:** use um projeto Compose exclusivo para testes, com volumes próprios. Em `frontend`, defina `PW_BASE_URL=http://localhost:8081` e rode `npm run e2e`. Nos dois alvos, cada teste deve criar seus próprios produtos/usuários mutáveis ou partir de uma base descartável restaurada para o cenário. Um worker não restaura o seed: F5/F7 não podem mudar o saldo, o mínimo ou a situação usados por F8/F12. O perfil de E2E contra Vite deve forçar `ROTAS_NO_SPRING` vazio mesmo que `.env.local` aponte para o Spring.

**Validação:** cada linha testada contra o Spring, e a suíte Playwright inteira passa contra o stack do Docker.

### Exercício I3 — Roteiro da demonstração

**Depende de:** I2
**Etapas:** atualizar o roteiro de 5 minutos com os produtos do seed do mock:

1. Ronaldo (Operador) busca "nível" → Detalhe do Nível de Alumínio (2 un., selo Baixo) → Registrar entrada de 5 → toast "Quantidade agora: 7 un.".
2. Registrar saída de 100 → regra do saldo → Ajustar por contagem.
3. Márcia (Admin) → Análise de estoque → Broca 5 mm negativa → Detalhe → Ajustar por contagem para 0.
4. Cadastrar produto "Trena 3 m" → Editar o mínimo → Auditoria mostrando as duas ações.
5. Histórico com o que o Ronaldo fez → Dashboard.
6. Mostrar o Swagger, o mock do Bling e a árvore FSD no VS Code.

**Validação:** o roteiro roda inteiro em 5 minutos a partir de um projeto de demonstração com seed limpo.

### Exercício I4 — Planilha de UAT

**Depende de:** I2
**Etapas**
1. Monte a planilha com as colunas: cenário, perfil, passos, resultado esperado, resultado obtido, evidência (print) e situação.
2. Um cenário por passo do roteiro I3 e por regra de negócio do Apêndice A: saída maior que o saldo, motivo "Outro" sem descrição, ajuste sem justificativa, código repetido, produto inativo, último administrador, operador em tela de administrador, Bling fora do ar (mock parado) e cota excedida (`BLING_MOCK_QUOTA=second`).
3. Inclua busca sem acento e por localização, foto após releitura, dois avisos concorrentes e cadastro parcialmente confirmado. Para a cota, repasse `BLING_MOCK_QUOTA=second` ao serviço e recrie o mock do projeto de teste. Execute contra o stack de demonstração e preencha as evidências.

**Validação:** todos os cenários executados, com evidência e situação preenchidas.

---

## 7. Qualidade nas trilhas

Não há fase de testes separada. Cada exercício termina com o teste do que fez, e o mock do Bling, com uma base inicial conhecida, torna esses testes repetíveis.

**Ponto de partida verificado (28/11, `31484a3`):** os dois verificadores de recorte passaram. O front compilou com aviso de tamanho do bundle e o lint terminou com quatro avisos. O Maven compilou com Java 21, mas executou **zero testes**, sem relatório JaCoCo; ainda não havia suíte Playwright do Portal. O teste de subida do stack atual está registrado em M4 e não substitui I2.

| Camada | Ferramenta | Onde os testes nascem | Como rodar | Meta |
| --- | --- | --- | --- | --- |
| Mock e contratos | `node:test` | Trilha M e ajuste de mídia de B5 | `npm test` em `mock-bling-api`, `tests/contract/bling-produtos` e `tests/contract/bling-estoques`; `node scripts/verify-slice.mjs` nos dois contratos | Base verificada em 28/11: 67 + 15 + 3 testes passaram |
| Back | JUnit Jupiter, Mockito, `MockRestServiceServer`, `@WebMvcTest`; JaCoCo | Etapa 🧪 de B0 a B10 | `./mvnw verify` | Desde B0: testes executados e relatório; em B10: mínimo de 50% das linhas |
| Front | Playwright | Etapa 🧪 de F0 a F12, contra o mock do front | `npm run e2e` em `frontend` | Uma especificação por exercício, todas passando |
| Integração | Playwright | I2, contra o stack do Docker | `PW_BASE_URL=http://localhost:8081 npm run e2e` | A mesma suíte passando contra o Spring |
| Aceitação | Planilha de UAT | I4 | Execução manual com evidências | Todos os cenários executados |

**Definição de pronto de um exercício:** o código faz o que a Validação pede, a etapa 🧪 passa, `npm run lint` e `npm run build` (front) ou `./mvnw verify` (back) passam, e o PR foi revisado.

---

## Apêndice A — Contrato da API do Portal V1

Base: o front chama `/api/<rota>`, e o proxy remove o `/api`. Datas em ISO local sem fuso (`"2026-11-28T14:32:00"`). Dinheiro como número (`49.9`). Quantidades inteiras.

### A.1 Formato de erro

Os campos existentes continuam presentes; falhas de escrita podem trazer também o resultado descrito abaixo.

```json
{ "status": 400, "mensagem": "Confira os campos destacados.", "erros": [ { "campo": "quantidade", "mensagem": "Informe um número inteiro maior que zero." } ] }
```

| Status | Quando | Mensagem padrão |
| --- | --- | --- |
| 400 | Campo inválido (com `erros`), ou o Bling recusou um campo (`fields[].element` vira `campo`) | "Confira os campos destacados." |
| 401 | Login inválido | "Usuário ou senha incorretos." |
| 404 | Recurso inexistente, nosso ou no Bling | "Produto não encontrado." (ou o recurso da rota) |
| 409 | Duplicado (código de produto, e-mail) | "Já existe um produto com o código 000402." |
| 422 | Regra de negócio (saldo insuficiente, já inativo, último Admin) | A mensagem da regra |
| 429 | O Bling respondeu `TOO_MANY_REQUESTS` | "O Bling atingiu o limite de requisições. Tente de novo em alguns segundos." || 502 | O Bling recusou o token (401/403) ou respondeu erro inesperado | "A integração com o Bling não está configurada corretamente." |
| 503 | O Bling não respondeu (conexão recusada ou tempo esgotado) | "Não foi possível falar com o Bling. Tente de novo." |

Nas escritas, o status HTTP sozinho não informa se é seguro repetir. Por isso a resposta traz `resultado`, e a regra é: **se o que foi pedido foi feito e pode ser devolvido no formato do contrato, a resposta é 201 com `aviso`; se não foi feito ou não pode ser confirmado, a resposta é de erro** (decidido em 28/11/2026).

| Caso | Quando acontece | Resposta | Campos |
| --- | --- | --- | --- |
| `NAO_APLICADO` | Recusa antes de qualquer efeito: campo inválido, regra de negócio, recusa do Bling, cota, conexão recusada | Erro, com o status da tabela acima (400, 404, 409, 422, 429, 502 ou 503) | `erros` com os campos errados, quando houver, e `resultado` |
| `PARCIAL` | A operação principal foi confirmada no Bling, mas um passo seguinte falhou. Cadastro com `quantidadeInicial > 0`: produto criado, balanço recusado ou sem confirmação. Movimentação: lançamento confirmado, histórico do Portal não gravado | **201** com `aviso`: `Produto` montado pela releitura, ou `Movimentacao` com `id: null` | `aviso.resultado` e `aviso.mensagem`; o `id` do produto ou o `blingLancamentoId` vêm no próprio corpo |
| `INCERTO` | O pedido foi enviado e não houve confirmação (tempo esgotado depois do envio): não se sabe se o Bling aplicou | Erro 503 | `resultado` e os identificadores conhecidos: `produtoId` e `sku` (no cadastro) |

```json
{ "status": 422, "mensagem": "Não dá para tirar 100 un.: a quantidade atual é 2 un.", "erros": [], "resultado": "NAO_APLICADO" }
```

```json
{ "id": 6423817770, "sku": "000403", "nome": "Trena 3 m", "quantidade": 0, "ativo": true,
  "aviso": { "resultado": "PARCIAL", "mensagem": "Produto cadastrado; saldo inicial não lançado." } }
```

```json
{ "status": 503, "mensagem": "O Bling não confirmou o lançamento. Confira a quantidade antes de registrar de novo.",
  "erros": [], "resultado": "INCERTO", "produtoId": 6423817762 }
```

```json
{ "id": null, "tipo": "SAIDA", "quantidade": -1, "quantidadeAntes": 2, "quantidadeDepois": 1,
  "blingLancamentoId": 9011, "produto": { "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm" },
  "aviso": { "resultado": "PARCIAL", "mensagem": "Lançado no Bling, mas o histórico do Portal não foi gravado. Não registre de novo." } }
```

O `aviso` só aparece quando existe. O back não tenta gravar o histórico de novo sozinho; o lançamento fica sem linha no histórico do Portal. O front também trata a ausência de resposta depois de um POST como `INCERTO`. A mensagem genérica de 503 com “tente de novo” só vale para leituras e para `NAO_APLICADO`.

### A.2 Autor das ações

Depois do login, o front envia `X-Usuario-Id: <id do usuário logado>` em toda requisição. O back exige o cabeçalho nas rotas que geram auditoria:

| Rotas que exigem o cabeçalho |
| --- |
| `POST /produtos`, `PATCH /produtos/{id}`, `POST /produtos/{id}/inativar` |
| `POST /usuarios`, `PUT /usuarios/{id}`, `DELETE /usuarios/{id}`, `PATCH /usuarios/{id}/senha` |
| `PUT /configuracoes` |

Nessas rotas, o autor é conferido antes de escrever, sempre com `erros: []`:
- cabeçalho ausente ou que não seja inteiro positivo → 400 "Informe o usuário que fez a ação.";
- usuário inexistente → 400 "O usuário que fez a ação não existe.", e não 404, para não confundir com o recurso da rota;
- usuário inativo → 422 "O usuário que fez a ação está inativo.", como o autor inativo de uma movimentação.

Um corpo inválido é recusado antes, com os erros dos campos.

Na criação de movimentações e de avisos, `usuarioId` no corpo continua obrigatório; se o cabeçalho vier e divergir, responder 400 antes de escrever. Resolver aviso mantém o contrato atual e não registra o resolvedor.

### A.3 Autenticação

Sem mudança: `POST /auth/login` com `{ "email", "senha" }` responde 200 `Usuario` ou 401.

### A.4 Produtos

| Método e rota | Corpo ou parâmetros | Resposta |
| --- | --- | --- |
| `GET /produtos` | `termo` (opcional), `situacao` (`ATIVOS` padrão, `INATIVOS`, `TODOS`), `pagina` (padrão 1), `limite` (1 a 100, padrão 25) | 200 `Produto[]` da página · 400 |
| `GET /produtos/{id}` | — | 200 `Produto` (também inativo) · 404 |
| `POST /produtos` | `{ "sku", "nome" }` obrigatórios; opcionais `preco`, `descricao`, `marca`, `unidade` (padrão `"UN"`), `localizacao`, `estoqueMinimo`, `fotoUrl`, `quantidadeInicial` (padrão 0) | 201 `Produto` (com `aviso` quando o saldo inicial não foi lançado ou confirmado) · 400 · 409 · 429 · 502 · 503 |
| `PATCH /produtos/{id}` | Qualquer subconjunto de `sku`, `nome`, `preco`, `descricao`, `marca`, `unidade`, `localizacao`, `estoqueMinimo`, `fotoUrl`. `estoqueMinimo: null` volta ao mínimo global | 200 `Produto` · 400 · 404 · 409 · 422 (inativo) |
| `POST /produtos/{id}/inativar` | — | 204 · 404 · 422 (já inativo) |

```json
{ "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm",
  "preco": 49.9, "descricao": "Nível com três bolhas", "marca": "Ferragens Óttimos", "unidade": "UN",
  "fotoUrl": null, "localizacao": "D2",
  "estoqueMinimo": 3, "estoqueMinimoEfetivo": 3,
  "quantidade": 2, "ativo": true }
```

| Campo do `Produto` | Origem no Bling |
| --- | --- |
| `id` | `id` |
| `sku` | `codigo` |
| `nome`, `preco`, `marca`, `unidade` | campos de mesmo nome |
| `descricao` | `descricaoCurta` |
| `fotoUrl` | `imagemURL` (`null` se vazio) |
| `localizacao` | `estoque.localizacao` (`null` se vazio) |
| `estoqueMinimo` | `estoque.minimo`, ou `null` se for 0 ou ausente |
| `estoqueMinimoEfetivo` | `estoqueMinimo ?? configuracoes.estoqueMinimoGlobal` |
| `quantidade` | `saldoFisicoTotal` no depósito padrão (0 se ausente) |
| `ativo` | `situacao === "A"` |

- A busca mantém o brief: normalizar termo, nome, SKU e localização sem acentos nem distinção de caixa; cada palavra do termo deve ocorrer no conjunto desses campos. Preservar zeros iniciais do SKU. Ordenar por nome normalizado e ID antes de paginar. O Portal aplica a regra, sem delegá-la ao filtro `nome` do Bling.
- No cadastro com `quantidadeInicial > 0`, lançar balanço e registrar `SALDO_INICIAL` após confirmação. Se o balanço for recusado, responder 201 com o `Produto` e `aviso` “Produto cadastrado; saldo inicial não lançado.”; se a resposta do balanço se perder, 201 com `aviso` “Produto cadastrado; saldo inicial não confirmado.” (A.1). Em ambos, o front abre o detalhe com o aviso, sem repetir o cadastro. Tempo esgotado na própria criação é `INCERTO` (503 com o `sku`). Aplicar também os erros de integração de A.1 às rotas de produto.

### A.5 Análise de estoque

| Método e rota | Parâmetros | Resposta |
| --- | --- | --- |
| `GET /analise-estoque` | `situacao` (opcional, lista separada por vírgula: `NEGATIVO`, `ZERADO`, `BAIXO`; padrão os três) | 200 `ItemAnalise[]` |

`ItemAnalise` = `Produto` + `"situacao"`. Só produtos ativos. Regras: `NEGATIVO` se `quantidade < 0`; `ZERADO` se `quantidade == 0`; `BAIXO` se `0 < quantidade <= estoqueMinimoEfetivo`. Ordem: negativos, zerados e baixos, estes da menor para a maior proporção `quantidade / estoqueMinimoEfetivo`.

**Empate:** itens da mesma classe com a mesma posição (por exemplo, as Brocas 4 mm e 6 mm, ambas zeradas, ou a Broca 3 mm e o Parafuso, ambos a 0,5 do mínimo) são ordenados pelo nome normalizado e depois pelo ID, como na busca de A.4.

### A.6 Movimentações

| Método e rota | Corpo ou parâmetros | Resposta |
| --- | --- | --- |
| `GET /movimentacoes` | `produtoId`, `usuarioId`, `tipo`, `de`, `ate` (AAAA-MM-DD), `limite`, todos opcionais | 200 `Movimentacao[]`, mais recente primeiro · 400 |
| `GET /movimentacoes/produtos` | — | 200 `[ { "id", "sku", "nome" } ]`, por nome |
| `POST /movimentacoes` | abaixo | 201 `Movimentacao` (com `aviso` e `id: null` quando o histórico não foi gravado) · 400 · 404 · 422 · 429 · 502 · 503 |

```json
{ "produtoId": 6423817762, "usuarioId": 3, "tipo": "SAIDA", "quantidade": 1, "motivo": "AVARIA", "observacao": "Bolha trincada", "documento": null }
```

- `tipo`: `ENTRADA` · `SAIDA` · `AJUSTE`. `quantidade` é o quanto entra ou sai (> 0) ou, no ajuste, o saldo contado (>= 0).
- `motivo`: `AVARIA` · `OUTRO`, obrigatório na saída. `observacao` (até 255) é obrigatória com `OUTRO` e, no ajuste, tem pelo menos 10 caracteres. `documento` (até 120) é opcional.
- **Ordem no back:** valida os campos → confere usuário ativo → busca o produto no Bling (404, ou 422 se inativo) → lê o saldo físico → na saída, recusa quantidade maior que o saldo (422 "Não dá para tirar 100 un.: a quantidade atual é 2 un.") → lança no Bling (`E`, `S` ou `B`) → grava a movimentação.

```json
{ "id": 12, "tipo": "SAIDA", "quantidade": -1, "quantidadeAntes": 2, "quantidadeDepois": 1,
  "motivo": "AVARIA", "observacao": "Bolha trincada", "documento": null,
  "blingLancamentoId": 9011, "dataMov": "2026-11-28T15:52:32",
  "produto": { "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm" },
  "usuario": { "id": 3, "nome": "Ronaldo" } }
```

- `tipo` na resposta: `SALDO_INICIAL` · `ENTRADA` · `SAIDA` · `AJUSTE`. O campo `origem` sai.
- `produto` é a cópia gravada no momento da operação.

### A.7 Avisos de falta

Sem mudança de formato em relação ao contrato atual (`GET /avisos-falta?status=ABERTO`, `POST /avisos-falta`, `PATCH /avisos-falta/{id}/resolver`). O `produtoId` é o id do Bling; o back valida o produto no Bling (404, ou 422 se inativo) e grava o código e o nome.

### A.8 Configurações

Sem mudança de formato: `GET /configuracoes` responde `{ "estoqueMinimoGlobal", "exibirFotos", "produtosComMinimoProprio" }`, e `PUT /configuracoes` recebe `{ "estoqueMinimoGlobal", "exibirFotos" }`. `produtosComMinimoProprio` conta os produtos ativos do Bling com `estoque.minimo > 0`. O `PUT` exige `X-Usuario-Id`.

### A.9 Usuários e perfis

Sem mudança de formato. As escritas exigem `X-Usuario-Id` (A.2).

### A.10 Dashboard

`GET /dashboard/resumo` mantém o formato atual e ganha `produtosNegativos`:

```json
{ "totalProdutosAtivos": 9, "produtosBaixoEstoque": 5, "produtosZerados": 2, "produtosNegativos": 1, "movimentacoesHoje": 1,
  "entradasSaidas7Dias": [ { "data": "2026-11-28", "entradas": 5, "saidas": 0 } ],
  "maisMovimentados": [ { "produto": { "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm" }, "totalMovimentado": 5 } ] }
```

Os quatro primeiros números vêm do catálogo do Bling, com a classificação de A.5. Os demais vêm do nosso histórico, só com as operações feitas pelo Portal.

### A.11 Auditoria

| Método e rota | Parâmetros | Resposta |
| --- | --- | --- |
| `GET /auditoria` | `usuarioId`, `acao`, `de`, `ate` (AAAA-MM-DD, inclusivos), `limite` (1 a 100, padrão 25), todos opcionais | 200 `Auditoria[]`, mais recente primeiro · 400 com todos os filtros inválidos juntos |

```json
{ "id": 4, "acao": "PRODUTO_EDITADO", "dataHora": "2026-11-28T16:10:00",
  "usuario": { "id": 1, "nome": "Márcia" },
  "alvo": { "tipo": "PRODUTO", "id": 6423817762, "descricao": "000402 – Nível de Alumínio 60 cm" },
  "detalhe": "Estoque mínimo: 3 → 1" }
```

`acao`: `PRODUTO_CRIADO` · `PRODUTO_EDITADO` · `PRODUTO_INATIVADO` · `USUARIO_CRIADO` · `USUARIO_EDITADO` · `USUARIO_DESATIVADO` · `SENHA_ALTERADA` · `CONFIGURACAO_ALTERADA`. `alvo.tipo`: `PRODUTO` · `USUARIO` · `CONFIGURACAO`.

A auditoria é gravada na mesma transação da ação e só depois que ela deu certo. O `detalhe` lista os campos alterados no formato `"Campo: antes → depois"`, separados por `"; "`, e fica nulo quando nada mudou. A senha nunca aparece; a redefinição sem `senhaAtual` grava o detalhe "Senha redefinida sem a senha atual".

### A.12 Estado do Bling

| Método e rota | Resposta |
| --- | --- |
| `GET /bling/status` | 200 `{ "conectado": true, "depositoPadrao": { "id": 1, "descricao": "Depósito Geral" } }` · 429 · 502 · 503 |

### A.13 Rotas que saem

`GET`, `POST`, `PUT` e `DELETE /fornecedores`; `PUT /produtos/{id}`; `DELETE /produtos/{id}`; `PATCH /produtos/{id}/quantidade`; e, no mock do front, as rotas da prévia do Bling (`/divergencias`, `/integracao/*`, `/importacao/previa`).

---

## Apêndice B — O que o back chama no Bling

Todas as chamadas levam `Authorization: Bearer <BLING_API_TOKEN>` e usam a URL base `BLING_API_URL`.

> **Filtro de saldo:** na listagem de produtos e nas rotas de saldo, `filtroSaldoEstoque` tem padrão `1` (só saldo positivo), e os valores possíveis são só `0` (zerado), `1` (positivo) e `2` (negativo). O mock segue a especificação. Por isso:
> - **Listar produtos:** o back consulta com `0`, `1` e `2` e junta os resultados. Sem isso, produtos zerados e negativos somem da busca e da análise.
> - **Ler saldos:** o back consulta com `1` e com `2`; o produto que não vier em nenhuma das duas tem saldo 0.

| Rota do Portal | Chamadas ao Bling, em ordem |
| --- | --- |
| `GET /bling/status` | `GET /depositos?situacao=1` |
| `GET /produtos` | Percorrer `pagina=N&limite=100` até o fim de cada filtro `0/1/2`, com `tipo=PS` e `criterio` 2/3/1 para ativos/inativos/todos não excluídos. Deduplicar por ID, consultar detalhes para localização, filtrar e ordenar por A.4, paginar no Portal e obter saldos da página. |
| `GET /produtos/{id}` | `GET /produtos/{id}` → saldos de `{id}` |
| `POST /produtos` | Consultar SKU com `codigos[]=<sku>`, `criterio=1` e cada filtro de saldo `0/1/2` (409 se existir) → criar → se houver saldo inicial, lançar `B` → reler detalhe e saldo para responder. |
| `PATCH /produtos/{id}` | Ler detalhe → se mudou o SKU, mesma consulta da criação, ignorando o próprio ID → enviar só campos alterados → reler detalhe e saldo. Mínimo omitido preserva; `null` no Portal envia `estoque.minimo: 0`. |
| `POST /produtos/{id}/inativar` | `GET /produtos/{id}` → `PATCH /produtos/{id}/situacoes` com `{ "situacao": "I" }` |
| `POST /movimentacoes` | `GET /produtos/{id}` → saldos de `{id}` → `POST /estoques` |
| `GET /analise-estoque`, `GET /dashboard/resumo`, `GET /configuracoes` | `GET /produtos?criterio=2&tipo=PS&filtroSaldoEstoque=<0, 1 e 2>&pagina=N&limite=100` até acabar → `GET /produtos/{id}` de cada item → saldos em lotes de até 100 ids |
| `POST /avisos-falta` | `GET /produtos/{id}` |

"Saldos de X" = `GET /estoques/saldos/{deposito padrão}?idsProdutos[]=X&filtroSaldoEstoque=1` e o mesmo com `filtroSaldoEstoque=2`; o que não vier em nenhuma das duas tem saldo 0.

Corpo enviado ao Bling no cadastro:

```json
{ "nome": "Trena 3 m", "codigo": "000403", "tipo": "P", "formato": "S", "situacao": "A",
  "preco": 24.9, "unidade": "UN", "marca": "Ferragens Óttimos", "descricaoCurta": "Trena com trava",
  "estoque": { "minimo": 0, "localizacao": "D3" } }
```

Foto: `imagemURL` é de leitura. Ao receber `fotoUrl`, usar `midia.imagens.imagensURL` (itens `{ "link": "<URL>" }`) no corpo de mídia conforme o schema; sem alteração de foto, omitir mídia. O mock deve projetar a primeira imagem na releitura em vez de devolver o objeto de escrita intacto. Testar a URL em POST e PATCH pela API do Portal após nova consulta.

Corpo enviado ao Bling em uma movimentação:

```json
{ "produto": { "id": 6423817762 }, "deposito": { "id": 1 }, "operacao": "S", "quantidade": 1,
  "observacoes": "Portal Óttimos · Ronaldo · Avaria · Bolha trincada" }
```

> **Custo no Bling real:** a listagem do Bling não traz mínimo nem localização, então o back busca o detalhe de cada produto. Com o limite de 3 requisições por segundo, a análise de um catálogo grande fica lenta. É aceitável na V1, contra o mock; para o Bling real, as cópias do catálogo da seção "Depois da V1" resolvem.

---

## Apêndice C — Especificação das rotas novas do mock

✅ **Implementadas na trilha M.** O mock também tem `POST /depositos`, `PUT /depositos/{idDeposito}` e `PUT /estoques/{idEstoque}`, para cobrir as duas tags inteiras; o Portal não usa essas três na V1. Os detalhes e as hipóteses locais estão no [README do mock](../mock-bling-api/README.md).

Todas sob `/Api/v3`, com `Authorization: Bearer` e a simulação de cota que as rotas de produtos já usam. O envelope de erro é o do Bling: `{ "error": { "type", "message", "description", "fields"? } }`.

### C.1 Depósitos

| Rota | Parâmetros | Resposta |
| --- | --- | --- |
| `GET /depositos` | `pagina`, `limite` (padrão 100), `descricao`, `situacao` (`0` ou `1`, padrão `1`) | 200 `{ "data": [ Deposito ] }` |
| `GET /depositos/{idDeposito}` | — | 200 `{ "data": Deposito }` · 404 `RESOURCE_NOT_FOUND` |

```json
{ "id": 1, "descricao": "Depósito Geral", "situacao": 1, "padrao": true, "desconsiderarSaldo": false }
```

### C.2 Saldos

| Rota | Parâmetros | Resposta |
| --- | --- | --- |
| `GET /estoques/saldos/{idDeposito}` | `idsProdutos[]` (obrigatório), `codigos[]`, `filtroSaldoEstoque` (`0` zerado, `1` positivo e padrão, `2` negativo) | 200 `{ "data": [ { "produto": { "id", "codigo" }, "saldoFisicoTotal", "saldoVirtualTotal" } ] }` · 400 · 404 |
| `GET /estoques/saldos` | os mesmos | 200, com `"depositos": [ { "id", "saldoFisico", "saldoVirtual" } ]` em cada item · 400 |

```json
{ "data": [ { "produto": { "id": 6423817762, "codigo": "000402" }, "saldoFisicoTotal": 2, "saldoVirtualTotal": 2 } ] }
```

- Sem `idsProdutos[]`: 400 `VALIDATION_ERROR`, como a rota de produtos faz hoje para ids ausentes.
- Sem reservas no mock, o saldo virtual é igual ao físico. `saldoMultiempresa` não aparece, porque a conta simulada não tem o módulo multiempresa.

### C.3 Lançamentos

| Rota | Corpo | Resposta |
| --- | --- | --- |
| `POST /estoques` | `{ "produto": { "id" }, "deposito": { "id" }, "operacao", "quantidade" }` obrigatórios; `preco`, `custo`, `observacoes` opcionais | 201 `{ "data": { "id": 1 } }` · 400 |

- `operacao`: `E` soma, `S` subtrai (o saldo pode ficar negativo) e `B` define o saldo.
- `quantidade`: número maior que zero em `E` e `S`, maior ou igual a zero em `B`.
- Campo ausente: 400 `MISSING_REQUIRED_FIELD_ERROR` com `fields`. Valor inválido, produto inexistente ou depósito inexistente: 400 `VALIDATION_ERROR` com `fields`, porque a especificação só declara 201 e 400 para esta rota.
- O lançamento fica gravado na coleção `estoques`; a especificação não define rota de listagem, então o mock não expõe uma.

---

## Apêndice D — Banco v6

| Tabela | Colunas | Observação |
| --- | --- | --- |
| `perfis_acesso` | sem mudança | |
| `usuarios` | sem mudança | |
| `configuracoes` | sem mudança | linha única |
| `movimentacoes_estoque` | `id`, `produto_id` BIGINT, `produto_sku` VARCHAR(60), `produto_nome` VARCHAR(150), `usuario_id` (FK), `tipo` (`SALDO_INICIAL`, `ENTRADA`, `SAIDA`, `AJUSTE`), `quantidade`, `variacao`, `quantidade_antes`, `quantidade_depois`, `motivo` (`AVARIA`, `OUTRO`, nulo), `observacao` VARCHAR(255), `documento` VARCHAR(120), `bling_lancamento_id` BIGINT nulo, `criado_em` | `produto_id` é o id do Bling, sem chave estrangeira; sai a coluna `origem` |
| `avisos_falta` | as colunas atuais, com `produto_id` BIGINT sem chave estrangeira, mais `produto_sku` e `produto_nome` | |
| `auditoria` (nova) | `id`, `usuario_id` (FK), `acao`, `alvo_tipo`, `alvo_id` BIGINT nulo, `alvo_descricao` VARCHAR(160), `detalhe` VARCHAR(500), `criado_em` | valores de `acao` e `alvo_tipo` no Apêndice A.11 |
| `campanhas` | sem mudança | sem uso na V1 |
| Saem | `produtos`, `produto_localizacoes`, `categorias`, `fornecedores` | |

O seed de demonstração mantém os quatro usuários e as configurações e passa a referenciar IDs de produtos do seed do mock do Bling. Não transportar os `CHECK >= 0` do v5 em `quantidade_antes` e `quantidade_depois`. Em `avisos_falta`, a unicidade condicional de B8 deve existir já no DDL de B3. O v6 inicializa um volume novo; não há migração de dados v5 nesta entrega.

---

## Apêndice E — Configuração

### E.1 Compose (raiz do repositório)

O serviço `bling-mock` e o volume `bling-data` já estão no compose (M4). As mudanças no `backend` ficam com B0:

```yaml
  bling-mock:
    build: ./mock-bling-api
    image: blox-bling-mock
    environment:
      BLING_MOCK_HOST: 0.0.0.0
      BLING_MOCK_PORT: 3002
      BLING_MOCK_TOKEN: ${BLING_API_TOKEN:-bling-test-token}
      BLING_MOCK_QUOTA: ${BLING_MOCK_QUOTA:-off}
      BLING_MOCK_DB_PATH: /data/db.json
    volumes:
      - bling-data:/data
    ports:
      - "3002:3002"
    networks:
      - blox-net

  backend:
    # (o que já existe)
    environment:
      # (as variáveis do banco que já existem)
      BLING_API_URL: ${BLING_API_URL:-http://bling-mock:3002/Api/v3}
      BLING_API_TOKEN: ${BLING_API_TOKEN:-bling-test-token}
    depends_on:
      db:
        condition: service_healthy
      bling-mock:
        condition: service_healthy

volumes:
  db-data:
  bling-data:
```

### E.2 `application.properties`

```properties
bling.api.url=${BLING_API_URL:http://localhost:3002/Api/v3}
bling.api.token=${BLING_API_TOKEN:bling-test-token}
bling.api.connect-timeout=3s
bling.api.read-timeout=10s
```

### E.3 `.env.example` (raiz)

```bash
# URL base da API do Bling. Mock no Docker: http://bling-mock:3002/Api/v3. Bling real: https://api.bling.com.br/Api/v3
BLING_API_URL=http://bling-mock:3002/Api/v3
# Token do mock (BLING_MOCK_TOKEN). No Bling real, este valor dá lugar ao fluxo OAuth2.
BLING_API_TOKEN=bling-test-token
```

### E.4 Front em desenvolvimento (`frontend/.env.local`)

```bash
MOCK_API_URL=http://localhost:3001
SPRING_API_URL=http://localhost:8080
# Cresce conforme a tabela de I2
ROTAS_NO_SPRING=auth,usuarios,perfis-acesso
```

Para rodar o back fora do Docker contra o mock local: suba o mock com `npm start` em `mock-bling-api` e deixe `BLING_API_URL` no padrão.

### E.5 JaCoCo no `pom.xml` (B0)

Plugin dentro de `<build><plugins>`: adicionar agente e relatório em B0. O exemplo mostra o estado final em B10, quando entra a execução `cobertura-minima` no `verify`:

```xml
<plugin>
  <groupId>org.jacoco</groupId>
  <artifactId>jacoco-maven-plugin</artifactId>
  <version>0.8.13</version>
  <executions>
    <execution><goals><goal>prepare-agent</goal></goals></execution>
    <execution><id>relatorio</id><phase>verify</phase><goals><goal>report</goal></goals></execution>
    <execution>
      <id>cobertura-minima</id>
      <phase>verify</phase>
      <goals><goal>check</goal></goals>
      <configuration>
        <rules>
          <rule>
            <element>BUNDLE</element>
            <limits><limit><counter>LINE</counter><value>COVEREDRATIO</value><minimum>0.50</minimum></limit></limits>
          </rule>
        </rules>
      </configuration>
    </execution>
  </executions>
</plugin>
```

Confira a versão mais recente do plugin compatível com o Java 21 antes de fixar. Classes sem regra (a `PortalBloxApplication`, os DTOs e as interfaces de documentação em `controller/docs`) podem ficar de fora com `<excludes>`, para a meta medir o código com regra.

### E.6 Troca para o Bling real (depois da V1)

1. Implementar o fluxo OAuth2 (`/oauth/authorize` e `/oauth/token`) com renovação do token, no lugar do token fixo.
2. Trocar `BLING_API_URL` para `https://api.bling.com.br/Api/v3`.
3. Tirar o serviço `bling-mock` do compose de produção.
4. Antes de liberar escritas, homologar mídia, filtros, saldos, reservas, unidades fracionárias e limites na conta real. Medir o tempo da busca do brief (meta: até 1 s), especialmente o custo de obter localização por produto; o resultado contra o seed não comprova desempenho em produção.
