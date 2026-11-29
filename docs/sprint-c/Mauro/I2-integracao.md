# I2 / #90 — Integração por rota

**Cards:** #90, #88 · **Coordenação:** Mauro · **Testes e correções:** o autor de cada rota (B) e de cada tela (F)  
**Contrato:** [I2](../../PLANO-V1-BLING.md#exercício-i2--integração-por-rota-) · documentação do proxy: [João, #95](../Joao/95-proxy-ambientes.md)  
**Entrega para:** [I3](I3-slides.md), [UAT](../Alexandre/I4-uat.md) e [consolidação do #95](95-consolidacao.md)

Conforme cada exercício do back fica pronto, a rota correspondente passa do mock para o Spring e as telas são testadas de novo. No fim, a suíte Playwright inteira roda contra o stack do Docker.

## Posso começar quando

Cada linha começa quando o exercício do back correspondente estiver na `development`. A suíte completa depende de [I1](I1-stack.md).

## Posso concluir quando

Cada linha da tabela foi testada contra o Spring pelo autor, Mauro registrou o resultado e a suíte Playwright inteira passou contra o stack de testes do Docker.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Mauro/I2-integracao.md. Vou coordenar o I2."* |
| Enunciado guiado | *"Enunciado do exercício I2."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do I2."* |
| Travei | *"A suíte falhou contra o Spring neste teste: (cole a saída). De qual exercício é?"* |
| Correção | *"Revise minha tabela do I2 contra o guia."* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Modificar | `frontend/.env.local` (não versionado), linha `ROTAS_NO_SPRING` |
| Modificar | Tabela de rotas na seção de proxy do `frontend/README.md` (feita por João) |
| Usar sem mudar | `docker-compose.yml`, `frontend/playwright.config.js` |

## Regras

**R1. Papéis.** O autor aponta a rota, testa suas telas, corrige o que é seu e informa o resultado real. Mauro mantém a tabela, cobra a jornada e roda a suíte final; não corrige código de colega.

**R2. Tabela por rota.**

| Pronto | `ROTAS_NO_SPRING` | Telas | Quem testa |
|---|---|---|---|
| B4 e B5 | `produtos` | Busca, Detalhe, Cadastrar, Editar, Inativar | Lesly + João, ClauDiana, Tiago |
| B6 | `movimentacoes` | Entrada, Saída, Ajuste, Histórico | Alexandre + Tiago, João |
| B7 | `analise-estoque`, `dashboard`, `configuracoes` | Início, Análise, Dashboard, Configurações | Lesly + ClauDiana, João, Tiago |
| B8 | `avisos-falta` | Avisos de falta | Alexandre + Tiago |
| B9 | `auditoria` (`usuarios` já está no Spring desde o E.4: retestar) | Auditoria, Usuários | Alexandre + ClauDiana |
| B1 | `bling` | Só a conferência de I1 | Lesly |

**R3. Endpoint isolado × jornada.** Uma rota sozinha pode ser testada assim que fica pronta. Uma jornada que passa por duas rotas só vale com **as duas** no Spring.

**R4. Confirmar o destino.** A aba Network não mostra o destino do proxy. Rode só o Vite (`npm run dev`, sem o json-server): uma chamada que ainda dependesse do mock falha com erro de proxy. Parar o json-server dentro do `npm run dev:mock` derruba o Vite junto (`concurrently -k`).

**R5. Suíte contra o Docker.** Projeto Compose exclusivo para testes, volumes próprios, [regra de isolamento](F0-playwright.md#estado-isolado-por-cenário). Nunca zere o banco do grupo.

## Endpoint isolado × jornada

```json
{ "errado": { "ROTAS_NO_SPRING": "movimentacoes",
              "passos": ["POST /api/movimentacoes → Spring (Bling: 2 → 7)", "GET /api/produtos/6423817762 → json-server (outro valor)"],
              "conclusao": "não prova nada" },
  "certo": { "ROTAS_NO_SPRING": "produtos,movimentacoes",
             "passos": ["POST → Spring", "GET → Spring"], "conclusao": "Detalhe mostra 7 un." } }
```

## Passo a passo

**1. A cada exercício B pronto (R1, R2).** O autor acrescenta a rota e reinicia o Vite:

```json
ROTAS_NO_SPRING=auth,usuarios,perfis-acesso,produtos
```

**2. Confirmar o destino (R4).**

```json
cd frontend
npm run dev
```

**3. Testar as telas e registrar.** O autor testa as telas da linha e manda o resultado. Mauro preenche a tabela só com o que foi executado:

```json
{ "rota": "produtos", "testadaEm": "<data real>", "porQuem": "<autor>", "resultado": "<o que aconteceu>" }
```

**4. Suíte contra o Docker (R5).**

```json
docker compose -p portal-blox stop
docker compose -p blox-e2e up -d --build
cd frontend
$env:PW_BASE_URL='http://localhost:8081'; npm run e2e
```

No Git Bash, a última linha é `PW_BASE_URL=http://localhost:8081 npm run e2e`. Depois de B3, troque `portal-blox` pelo projeto v6 do grupo.

**5. Limpar.**

```json
docker compose -p blox-e2e down -v
```

**6. Falhas.** Para cada teste que falhar, abra o problema para o autor do exercício, com a saída real.

## Alternativa simples

Uma tabela na seção de proxy e os comandos acima. Não crie painel de acompanhamento.
