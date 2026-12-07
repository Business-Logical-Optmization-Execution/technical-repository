# Portal Óttimos — Front-end

React 19 + Vite, organizado em Feature-Sliced Design (FSD).
Plano completo do projeto: [`../docs/PLANO-FRONTEND.md`](../docs/PLANO-FRONTEND.md).

## Instalar

Pré-requisito: Node.js 22 LTS e npm 10+.

```bash
cd frontend
npm install
cp .env.example .env.local   # só na primeira vez; o .env.local não vai para o Git
```

## Rodar

```bash
npm run dev:mock
```

Sobe dois processos juntos:

| Processo | Endereço | O que é |
|---|---|---|
| `mock` | http://localhost:3001 | API falsa (json-server 0.17.4) que imita o backend Spring |
| `web` | http://localhost:5173 | O Portal (Vite) |

O front sempre chama `/api/...`. O Vite repassa para o mock ou para o Spring, conforme o `.env.local`.

Outros scripts:

| Comando | Para quê |
|---|---|
| `npm run dev` | Só o front (sem mock) |
| `npm run mock` | Só o mock |
| `npm run build` | Gera a versão de produção em `dist/` |
| `npm run lint` | Confere o código com o oxlint |
| `npm run preview` | Serve o `dist/` localmente |

## Resetar o mock

O mock grava as alterações em `mock/db.json` (cópia de trabalho, fora do Git). Para voltar aos dados originais de `mock/db.seed.json`:

```bash
npm run mock:reset
```

Rode com o mock parado, ou reinicie o `npm run dev:mock` depois.

## Apontar rotas para o Spring

O front sempre chama `/api/...`. Quem decide o destino de cada chamada é o proxy do Vite
(`vite.config.js`), lendo o `.env.local`. Assim cada rota passa do mock para o Spring quando o
exercício do back correspondente fica pronto.

### Ambientes

| Ambiente | Como sobe | Para onde vai `/api` |
|---|---|---|
| Front com mock | `npm run dev:mock` | Tudo para o json-server (`:3001`), exceto as rotas de `ROTAS_NO_SPRING` |
| Front com Spring local | `npm run dev:mock` + back na `:8080` + mock do Bling na `:3002` | Rotas de `ROTAS_NO_SPRING` para o Spring; o resto, para o json-server |
| Só o Vite | `npm run dev` + back na `:8080` | Só funcionam as rotas de `ROTAS_NO_SPRING`; serve para conferir o destino |
| Stack do Docker | Compose da raiz, front em http://localhost:8081 | Tudo para o Spring, pelo nginx (o `.env.local` não vale aqui) |

### Como o proxy escolhe

Cada nome em `ROTAS_NO_SPRING` (separados por vírgula, sem `/api`) vira o prefixo `/api/<rota>`
apontado para `SPRING_API_URL`. Todo o resto vai para `MOCK_API_URL`. Vazio = tudo no mock.

```bash
# .env.local (não versionado)
MOCK_API_URL=http://localhost:3001
SPRING_API_URL=http://localhost:8080
ROTAS_NO_SPRING=auth,usuarios,perfis-acesso,produtos
```

Com esse arquivo, `GET /api/produtos?termo=nivel` vai para o Spring e `GET /api/movimentacoes`
continua no mock.

O Vite lê o `.env.local` só ao iniciar: **reinicie** o `npm run dev:mock` depois de editar.

### Como confirmar o destino

A aba Network mostra sempre `localhost:5173/api/...`, sem dizer para onde o proxy mandou. Para
conferir, rode **só o Vite** com o Spring no ar:

```bash
npm run dev
```

O que ainda depende do mock falha com erro de proxy; o que já está no Spring responde. Não pare o
json-server dentro do `npm run dev:mock` para isso: o `concurrently -k` derruba o Vite junto.

### Jornada com duas rotas

Uma rota sozinha pode ser testada assim que fica pronta. Uma jornada que passa por duas rotas só
vale quando **as duas** vão para o mesmo destino:

| `ROTAS_NO_SPRING` | Passos | Conclusão |
|---|---|---|
| `movimentacoes` | Entrada de 5 no Nível vai ao Spring (Bling: 2 → 7); o Detalhe lê `produtos` no mock | Não prova nada: o Detalhe mostra o saldo do mock |
| `produtos,movimentacoes` | Entrada e Detalhe no Spring | O Detalhe mostra 7 un. |

### E2E contra o mock

`npm run e2e` sem `PW_BASE_URL` sobe mock e Vite com `ROTAS_NO_SPRING` vazio, mesmo que o
`.env.local` liste rotas (veja `playwright.config.js`). Para rodar a suíte contra o stack do
Docker, use `PW_BASE_URL=http://localhost:8081 npm run e2e` (no PowerShell:
`$env:PW_BASE_URL='http://localhost:8081'; npm run e2e`).

### Rotas por exercício do back

No stack do Docker todas as rotas vão para o Spring, então a suíte do I2 testa as linhas de uma vez. Os autores ainda podem retestar a sua linha pelo Vite.

"Testada em" e "Por quem" só são preenchidos depois de executar: acrescente a rota, reinicie o
Vite, confirme o destino, abra as telas da linha e confira na aba Network que a resposta tem o
formato do Apêndice A do plano.

| Pronto | Rotas | Telas | Testada em | Por quem |
|---|---|---|---|---|
| E.4 | `auth`, `usuarios`, `perfis-acesso` | Login, Usuários | 07/12/2026 | Mauro, suíte I2 no Docker: passou |
| B4 e B5 | `produtos` | Busca, Detalhe, Cadastrar, Editar, Inativar | 07/12/2026 | Mauro, suíte I2 no Docker: passou |
| B6 | `movimentacoes` | Entrada, Saída, Ajuste, Histórico | 07/12/2026 | Mauro, suíte I2 no Docker: passou |
| B7 | `analise-estoque`, `dashboard`, `configuracoes` | Início, Análise, Dashboard, Configurações | 07/12/2026 | Mauro, suíte I2 no Docker: passou |
| B8 | `avisos-falta` | Avisos de falta | 07/12/2026 | Mauro, suíte I2 no Docker: passou depois de alinhar o aviso do seed do banco ao do mock (1ª execução falhou: o banco tinha o aviso aberto da Fita Métrica, o mock o da Broca 6 mm) |
| B9 | `auditoria` (retestar `usuarios`) | Auditoria, Usuários | 07/12/2026 | Mauro, suíte I2 no Docker: passou |
| B1 | `bling` | Conferência do I1 (`/api/bling/status`) | 07/12/2026 | Mauro, I1 em `blox-demo`: 200 com o Depósito Geral |

## Rodar em container

O front-end também roda em container: o `Dockerfile` compila com Vite e serve o resultado com
nginx, que encaminha `/api/` para `backend:8080` pela rede do compose.

Na raiz do repositório:

```bash
cp .env.example .env          # só na primeira vez
docker compose up --build     # banco + backend + frontend
```

O portal fica em **http://localhost:8081** (ajuste `FRONTEND_PORT` no `.env` para trocar a porta).
Para reconstruir apenas o front-end: `docker compose up --build frontend`.

## Logins de teste (mock)

Senha `123456` para todos.

| E-mail | Perfil |
|---|---|
| marcia@ottimos.com | Administrador |
| carlos@ottimos.com | Administrador |
| ronaldo@ottimos.com | Operador |
| valdir@ottimos.com | Operador |

## Estrutura

```
src/
├── app/       # liga tudo: rotas, providers, estilos globais
├── pages/     # uma tela inteira (uma rota)
├── widgets/   # blocos grandes e autossuficientes de uma tela
├── features/  # uma ação do usuário (registrar entrada, avisar falta)
├── entities/  # os "substantivos" do negócio (produto, movimentação)
└── shared/    # peças sem regra de negócio (botão, axios, formatadores)
```

Regra de ouro: um arquivo só importa de camadas **abaixo** da sua, sempre pelo `index.js` do slice e com o alias `@/`.
