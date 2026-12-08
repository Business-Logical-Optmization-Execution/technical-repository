# Portal Blox V1 — Documento de entrega

**Entrega:** 8/12/2026 · **Card:** #95 · **Consolidação:** Mauro

Este documento é a porta de entrada da entrega. Ele **liga** as partes da documentação, sem copiar o contrato: se o plano ou o Apêndice A mudarem, nada aqui precisa ser reescrito. Cada evidência traz o fluxo que a produziu, o ambiente, a data e quem executou. Linhas sem execução ficam vazias: resultado esperado não é resultado obtido.

## 1. Visão geral

O Portal passa a ser uma interface do Bling: catálogo e saldo vêm do Bling (depósito padrão), e o Portal guarda o histórico, os avisos de falta, a auditoria e os usuários.

| Parte | Onde | Dono |
|---|---|---|
| Mudanças desta entrega (#97) | [Índice da Sprint C, seção #97](sprint-c/README.md#97--mudanças-desta-entrega-portal-como-interface-do-bling) | Grupo |
| Plano e contrato da API (Apêndice A) | [PLANO-V1-BLING.md](PLANO-V1-BLING.md) | Grupo |
| Decisões | [DECISOES-PORTAL-BLING.md](DECISOES-PORTAL-BLING.md) | Grupo |
| GANTT (#79) | [GANTT-SPRINT-C.md](GANTT-SPRINT-C.md) | Tiago |

## 2. Como rodar

| Parte | Onde | Dono |
|---|---|---|
| Ambientes, proxy do Vite e rotas no Spring | [frontend/README.md, "Apontar rotas para o Spring"](../frontend/README.md#apontar-rotas-para-o-spring) | João |
| Stack completo no Docker (banco, mock do Bling, back e front) | [backend/README.md, "Rodar com Docker"](../backend/README.md#rodar-com-docker-banco--mock-do-bling--backend--frontend) | Lesly, Alexandre |
| Mock do Bling | [mock-bling-api/README.md](../mock-bling-api/README.md) e [docs/mock-bling-api.md](mock-bling-api.md) | Alexandre |

## 3. Fluxos por perfil

[FLUXOS-POR-PERFIL.md](FLUXOS-POR-PERFIL.md) (ClauDiana): 17 fluxos de Operador, Administrador, acesso e falhas do Bling, cada um com regra, mensagem e tela final.

## 4. API

Só referenciada, como combinado em B10 (Lesly):

- Resumo das rotas: [backend/README.md, "API (resumo)"](../backend/README.md#api-resumo)
- Swagger UI, com o back no ar: `http://localhost:8080/swagger-ui.html`

## 5. Testes

| Tipo | Como rodar | Onde está | Dono |
|---|---|---|---|
| Unitários e cobertura do back | `./mvnw verify` em `backend/backend/blox` | [backend/README.md, "Testes e cobertura"](../backend/README.md#testes-e-cobertura); relatório em `target/site/jacoco/index.html` | Lesly (B10) |
| E2E do front (Playwright) | `npm run e2e` em `frontend/` | `frontend/e2e/` | Mauro (F0) e o autor de cada tela |
| UAT | Planilha do grupo | v001 (05/12, Alexandre) e v002 (07/12, reexecução): `Teste UAT - Portal Ottimos - Sprint 3 - v002 (reexecucao 07-12).xlsx` com a pasta `UAT-evidencias-Sprint3-v002`; link no espaço do grupo: _a preencher_ | Alexandre (I4) |

## 6. Integração por rota (I2)

A tabela por rota, com "testada em" e "por quem", fica em [frontend/README.md, "Rotas por exercício do back"](../frontend/README.md#rotas-por-exercício-do-back). A suíte completa contra o Docker é a última linha da tabela de evidências abaixo.

## 7. Demonstração (I3)

Roteiro de 5 minutos em [sprint-c/Mauro/I3-slides.md](sprint-c/Mauro/I3-slides.md#roteiro-de-5-minutos). Slides V3: _link a preencher por Mauro_.

## Evidências

| Evidência | Fluxo que produziu | Ambiente | Data | Quem executou | Resultado |
|---|---|---|---|---|---|
| Cobertura de linhas do back | `mvnw verify` (B10) | local | 06/12/2026 | Lesly | 279 testes, 0 falhas; 82,8% das linhas ([fonte](../backend/README.md#testes-e-cobertura)) |
| Suíte Playwright contra o mock | `npm run e2e` | local (mock + Vite) | 07/12/2026 | Mauro | 57 de 57 testes passaram |
| Suíte Playwright contra o Docker | I2, `PW_BASE_URL=http://localhost:8081` | `blox-i2` (volumes novos) | 07/12/2026 | Mauro | 57 de 57 passaram. Na 1ª execução, 55 de 56: `avisos.spec.js` falhou porque os seeds do banco e do mock divergiam no aviso aberto; o seed do banco foi alinhado |
| `/api/bling/status` com depósito padrão | I1 passo 4 | `blox-demo` (volumes novos) | 07/12/2026 | Mauro | 200 `{"conectado":true,"depositoPadrao":{"id":1,"descricao":"Depósito Geral"}}`; login da Márcia pelo nginx em :8081 com 200 |
| Print da saída recusada | I3 passo 2 · UAT "Saída maior que o saldo" | `blox-demo` | | | |
| Ensaio cronometrado do roteiro | I3 passo 4 | `blox-demo` | | | |
| Cadastro parcialmente confirmado | I4 passo 4 · fluxo 9 · UAT CT6-Id6 | `blox-uat` (volumes novos) | 07/12/2026 | Mauro | 201 com aviso PARCIAL "Produto cadastrado; saldo inicial não lançado."; saldo 0; PRODUTO_CRIADO na auditoria; sem SALDO_INICIAL |
| UAT completa (v002) | I4, 40 cenários em 6 casos de teste | `blox-uat` (volumes novos) | 07/12/2026 | Mauro | 40 de 40 OK. CT3-Id7 (produto inativo) falhou na 1ª passada, foi corrigido e reexecutado do zero |

## Revisão por autor

| Parte | Autor | Revisou |
|---|---|---|
| Proxy e ambientes | João | |
| Fluxos por perfil | ClauDiana | |
| API e cobertura | Lesly | |
| UAT | Alexandre | |
| GANTT | Tiago | |
