# #95 — Proxy, mock e Spring

**Card:** #95 · **Responsável:** João (esta parte)  
**Contrato:** [I2 e Apêndice E.4](../../PLANO-V1-BLING.md#exercício-i2--integração-por-rota-)  
**Entrega para:** [Mauro, que consolida o #95](../Mauro/95-consolidacao.md), e todo o grupo durante o I2

Documentação de como o front escolhe para onde vai cada chamada: mock do front, Spring local ou stack do Docker. O grupo consulta essa seção toda vez que uma rota passa para o Spring.

## Posso começar quando

Agora: o proxy já existe em [`frontend/vite.config.js`](../../../frontend/vite.config.js). A tabela por rota é preenchida conforme os exercícios B ficam prontos.

## Posso concluir quando

A seção explica os ambientes, como trocar o destino de uma rota, como confirmar o destino, e traz a tabela por rota com o estado real; Mauro a incorporou ao documento consolidado.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/vite.config.js e docs/sprint-c/Joao/95-proxy-ambientes.md. Vou documentar o proxy."* |
| Enunciado guiado | *"Enunciado da documentação de proxy e ambientes (#95)."* |
| Entender o proxy | *"Explique como o vite.config.js escolhe entre o mock e o Spring."* |
| Travei | *"Apontei produtos para o Spring e a tela não mudou. Fiz isto: (descreva). O que conferir?"* |
| Correção | *"Revise minha seção de proxy contra o guia #95."* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Modificar | `frontend/README.md` (seção "Apontar rotas para o Spring", que já existe) |
| Usar sem mudar | `frontend/vite.config.js` e `frontend/.env.local` (não versionado) |

## Regras

**R1. Ambientes.**

| Ambiente | Como sobe | Para onde vai `/api` |
|---|---|---|
| Front com mock | `npm run dev:mock` | Tudo para o json-server (`:3001`), exceto as rotas de `ROTAS_NO_SPRING` |
| Front com Spring local | `npm run dev:mock` + back na `:8080` + mock do Bling na `:3002` | Rotas de `ROTAS_NO_SPRING` para o Spring; o resto, para o json-server |
| Só o Vite | `npm run dev` + back na `:8080` | Só funcionam as rotas de `ROTAS_NO_SPRING`; serve para conferir o destino |
| Stack do Docker | Compose da raiz, front em `http://localhost:8081` | Tudo para o Spring, pelo nginx |

**R2. Como o proxy escolhe.** Cada nome em `ROTAS_NO_SPRING` vira o prefixo `/api/<rota>` apontado para `SPRING_API_URL`; o resto vai para `MOCK_API_URL`. O Vite lê o `.env.local` só ao iniciar: reinicie depois de editar.

**R3. Como confirmar o destino.** A aba Network mostra só `localhost:5173/api/...`. Rode só o Vite com o Spring no ar: o que ainda depende do mock falha com erro de proxy. Não pare o json-server dentro do `npm run dev:mock`, porque o `concurrently -k` derruba o Vite junto.

**R4. Jornada com duas rotas.** Só vale quando as duas vão para o mesmo destino. Entrada de 5 no Spring seguida de um Detalhe lido no mock não prova o saldo 7.

**R5. E2E contra o mock.** O perfil de Playwright contra o Vite força `ROTAS_NO_SPRING` vazio (configurado por [Mauro](../Mauro/F0-playwright.md)).

**R6. Tabela com estado real.** "Testada em" e "por quem" só depois de executar.

## Passo a passo

**1. Ambientes e regra do proxy (R1, R2).** Escreva a seção com a tabela de R1 e um exemplo de `.env.local`:

```json
MOCK_API_URL=http://localhost:3001
SPRING_API_URL=http://localhost:8080
ROTAS_NO_SPRING=auth,usuarios,perfis-acesso,produtos
```

Com esse arquivo, `GET /api/produtos?termo=nivel` vai para o Spring e `GET /api/movimentacoes` continua no mock.

**2. Conferir o destino (R3).**

```json
cd frontend
npm run dev
```

**3. Jornada e E2E (R4, R5).** Explique os dois pontos com o exemplo da entrada de 5 → detalhe com 7.

**4. Tabela por rota (R6).**

```json
[ { "pronto": "B4 e B5", "rotas": "produtos", "testadaEm": "", "porQuem": "" },
  { "pronto": "B6", "rotas": "movimentacoes", "testadaEm": "", "porQuem": "" },
  { "pronto": "B7", "rotas": "analise-estoque, dashboard, configuracoes", "testadaEm": "", "porQuem": "" },
  { "pronto": "B8", "rotas": "avisos-falta", "testadaEm": "", "porQuem": "" },
  { "pronto": "B9", "rotas": "auditoria (usuarios já está no Spring desde o E.4; retestar)", "testadaEm": "", "porQuem": "" },
  { "pronto": "B1", "rotas": "bling", "testadaEm": "", "porQuem": "" } ]
```

**5. Validação de cada rota nova.** Acrescente o nome, reinicie o Vite, confirme o destino (R3), abra as telas da linha e confira na aba Network que a resposta tem o formato do Apêndice A. Só então anote data e autor.

**6. Entregar a Mauro.** Mande o link da seção. Swagger e README do back são de [Lesly em B10](../Lesly/B10-cobertura-documentacao.md); fluxos por perfil, de [ClauDiana](../ClauDiana/95-fluxos-perfil.md).

## Alternativa simples

Uma seção em Markdown com a tabela e os comandos. Não crie script para alternar ambientes.
