# Portal Blox — Technical Repository

API REST de **controle de estoque e produtos** do projeto Portal Blox. Na V1 o Portal é uma
interface do **Bling**: produto, categoria, fornecedor e saldo vivem na API do Bling; o MySQL
guarda usuários, perfis de acesso, configurações, movimentações, avisos de falta e auditoria.

O repositório contém o **front-end React**, o **backend Spring Boot**, o **banco MySQL** e um
**mock local da API do Bling**, cada um em sua imagem Docker e todos orquestrados por um único
Docker Compose na raiz. Qualquer máquina com Docker sobe o ambiente completo sem instalar Node,
Java, Maven ou MySQL localmente.

---

## Stack

| Camada | Tecnologia | Versão |
|---|---|---|
| Linguagem | Java (LTS) | 21 |
| Framework | Spring Boot (`webmvc`, `data-jpa`, `validation`) | 4.1.1 |
| Documentação da API | SpringDoc OpenAPI (Swagger UI) | 3.1.0 |
| Banco de dados | MySQL (LTS) | 8.4 |
| Build | Maven (wrapper incluído) | 3.9 |
| Cobertura | JaCoCo (relatório + gate de 50% de linhas no `verify`) | 0.8.13 |
| Mock do Bling | Node.js + Express | Node 20+ |
| Container build | `maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre` | multi-stage |
| Orquestração | Docker Compose | v2 |

---

## Arquitetura

O compose sobe **quatro containers** na rede privada `blox-net`, com dois volumes nomeados:
`db-data` (MySQL) e `bling-data` (estado do mock do Bling).

```
                        Docker Compose (raiz do repositório)
┌────────────────────────────────────────────────────────────────────────────┐
│                                                                            │
│  ┌────────────────────┐   /api/   ┌────────────────────────────┐           │
│  │ frontend           │ ────────► │ backend                    │           │
│  │ nginx + React      │           │ Spring Boot 4 (JRE 21)     │           │
│  │ host :8081 → :80   │           │ host :8080 → :8080         │           │
│  └────────────────────┘           └───────┬────────────┬───────┘           │
│                                           │            │                   │
│                              jdbc:mysql://db      http://bling-mock:3002   │
│                                           │            │                   │
│                     ┌─────────────────────▼──┐   ┌─────▼────────────────┐  │
│                     │ db                     │   │ bling-mock           │  │
│                     │ MySQL 8.4 (:3306)      │   │ Express (:3002)      │  │
│                     └───────────┬────────────┘   └──────────┬───────────┘  │
│                                 │                           │              │
│                          volume db-data              volume bling-data     │
│                          (init 1ª subida)            (db.json)             │
└────────────────────────────────────────────────────────────────────────────┘
```

Pontos-chave da orquestração:

- **Inicialização automática**: na primeira subida (volume novo), o container do banco executa
  `database/script-banco-v6.sql` (schema `controle_estoque`, 7 tabelas) e, em seguida,
  `database/zz-seed-demo.sql` (dados de demonstração). Em volumes já inicializados os scripts
  **não** re-executam.
- **Ordem de subida garantida**: o `db` e o `bling-mock` têm `healthcheck`; o `backend` usa
  `depends_on: condition: service_healthy` nos dois e só inicia depois que ambos respondem.
- **Conexão por variáveis de ambiente**: o backend resolve o banco pelo hostname `db` e o mock
  pelo hostname `bling-mock`. O `application.properties` guarda defaults locais para rodar fora
  do Docker.
- **Mock persistente**: o mock cria `db.json` a partir de `mock-bling-api/db.seed.json` e o guarda
  no volume `bling-data`. `docker compose down -v` apaga banco e mock juntos.
- **Front-end no mesmo stack**: o `frontend` é compilado pelo Vite e servido por nginx na porta
  `8081` do host; o nginx encaminha `/api/` para `http://backend:8080` pela rede do compose, o que
  dispensa CORS.
- **Sem conflito com MySQL local**: a porta 3306 do container **não** é publicada no host. A porta
  3002 do mock é publicada apenas para depuração (curl/Postman/Swagger).
- **Hibernate com `ddl-auto=validate`**: o schema é gerenciado **somente** pelo script v6.

### Separação de camadas

- **Controller:** HTTP, validação de entrada, DTOs, mappers e delegação.
- **Service:** toda a regra de negócio e a orquestração entre repositories, services e o cliente
  do Bling. Trabalha com entidades e parâmetros simples, sem conhecer DTOs.
- **Repository:** apenas persistência, sem regra de negócio.
- **Bling:** único ponto que fala com a API externa (`BlingClient`), além do `DepositoService`.

### Estrutura do repositório

```
technical-repository/                  # raiz do repositório
├── docker-compose.yml                 # orquestração dos 4 serviços
├── .env.example                       # modelo de variáveis de ambiente (versionado)
├── .env                               # valores reais (git ignorado)
├── backend/
│   ├── README.md                      # este arquivo
│   ├── backend/blox/
│   │   ├── Dockerfile                 # multi-stage: Maven build → JRE runtime
│   │   ├── mvnw / mvnw.cmd            # Maven wrapper
│   │   ├── pom.xml                    # dependências, JaCoCo e gate de cobertura
│   │   └── src/main/java/com/portalblox/
│   │       ├── controller/            # endpoints REST
│   │       ├── controller/docs/       # interfaces OpenAPI/Swagger
│   │       ├── service/               # regras de negócio
│   │       ├── repository/            # Spring Data JPA
│   │       ├── entity/                # entidades JPA
│   │       ├── dto/ + mapper/         # contratos de entrada/saída
│   │       ├── bling/                 # cliente e modelos da API do Bling
│   │       └── exception/             # tratamento de erros
│   └── database/
│       ├── Dockerfile                 # mysql:8.4 + scripts de init (v6 + seed)
│       ├── script-banco-v6.sql        # schema + seeds mínimos (fonte canônica)
│       ├── zz-seed-demo.sql           # dados de demonstração para testar a API
│       ├── script-banco-v5.sql        # histórico da modelagem anterior
│       ├── script-banco-v4.sql        # histórico da modelagem anterior
│       ├── script-banco-v3.sql        # histórico da modelagem anterior
│       └── script-banco-v2.sql        # histórico da modelagem anterior
├── mock-bling-api/
│   ├── Dockerfile                     # Node + Express
│   ├── db.seed.json                   # catálogo inicial de produtos/depósitos
│   ├── src/                           # rotas e domínio do mock
│   └── README.md                      # manual do mock
└── frontend/
    ├── Dockerfile                     # multi-stage: Vite build → nginx
    ├── nginx.conf                     # serve o SPA e faz proxy de /api/ para o backend
    └── src/                           # aplicação React (FSD)
```

---

## Banco de dados

Schema `controle_estoque` com **7 tabelas**: `perfis_acesso`, `usuarios`, `configuracoes`,
`movimentacoes_estoque`, `avisos_falta`, `auditoria` e `campanhas`. O Hibernate roda com
`ddl-auto=validate` — o schema é gerenciado **somente** pelo `database/script-banco-v6.sql`, que é
a fonte canônica. Os scripts v2 a v5 permanecem no repositório apenas como histórico e não são
executados; o `database/Dockerfile` copia apenas o v6 e o `zz-seed-demo.sql`.

Na V1, **produto, categoria, fornecedor e saldo não ficam no MySQL**. Eles vivem no Bling e são
consultados pelo backend. As tabelas locais guardam somente o que é do Portal:

- `perfis_acesso` e `usuarios`: autenticação e autoria das ações. A senha é texto puro neste MVP e
  nunca aparece nas respostas.
- `configuracoes`: **linha única** (`id = 1`) com `estoque_minimo_global` e `exibir_fotos`.
- `movimentacoes_estoque`: ledger imutável. `produto_id` é o ID do produto no Bling (BIGINT, **sem
  chave estrangeira**); `produto_sku` e `produto_nome` são a cópia do momento da operação.
  `quantidade` é absoluta, `variacao` é assinada e `quantidade_antes`/`quantidade_depois` podem ser
  negativas (o saldo do Bling pode ficar negativo). `bling_lancamento_id` é o ID do lançamento no
  Bling, quando houver.
- `avisos_falta`: segue a mesma regra de cópia do produto. Cada produto tem no máximo **um aviso
  ABERTO**, garantido pela coluna gerada `produto_aberto_id` e por um índice único (o MySQL aceita
  vários `NULL`, então vários avisos RESOLVIDO convivem). A coluna gerada não é mapeada no JPA.
- `auditoria`: registra ações que não são movimentação de estoque (cadastro/edição/inativação de
  produto, alteração de usuário, configuração etc.).
- `campanhas`: tabela preservada da modelagem anterior.

Volumes antigos precisam de `docker compose down -v` para receber o schema v6.

### Dados de demonstração

`database/zz-seed-demo.sql` roda automaticamente logo após o schema e deixa a base pronta para
exercitar a API:

| Entidade | Conteúdo |
|---|---|
| Perfis | `Administrador` (1) e `Operador` (2) |
| Usuários | `marcia@ottimos.com` e `carlos@ottimos.com` (Administrador), `ronaldo@ottimos.com` e `valdir@ottimos.com` (Operador) — senha `123456` |
| Configuração | `estoque_minimo_global = 5` e `exibir_fotos = 1` |
| Movimentações | 1 entrada do Nível de Alumínio (2 unidades, Ronaldo, `NF 12345`, em `2026-10-28 09:12:00`) e mais 15 (ids 1001–1015) de 6 dias atrás até ontem, relativas à data em que o volume é criado, para o gráfico do Dashboard. Cada produto entra e sai na mesma quantidade, então os saldos não mudam |
| Avisos | 1 aviso ABERTO da Broca Aço Rápido 6 mm (Valdir, `2026-11-28 10:15:00`), igual ao mock do front |

Os produtos vêm do seed do mock (`mock-bling-api/db.seed.json`): **13 produtos**, sendo **9 ativos
visíveis**, 2 inativos e 2 excluídos. Todos os 9 ativos têm `estoque.minimo > 0`. Com esse seed, o
Dashboard fica em **9 produtos ativos, 5 baixos, 2 zerados e 1 negativo**, e
`produtosComMinimoProprio` fica em **9**.

O script é **idempotente**: reaplicá-lo não duplica registros. Como o entrypoint do MySQL só executa
scripts de init em volume vazio, use um dos comandos abaixo **na raiz do repositório** quando
precisar:

```bash
# reaplicar o seed em um banco já existente (não duplica nada)
docker compose exec -T db sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" controle_estoque' \
  < backend/database/zz-seed-demo.sql

# recriar banco e mock do zero (apaga os dois volumes)
docker compose down -v
docker compose up --build
```

> Dados apenas para desenvolvimento local. Para desativar o seed, remova a linha
> `COPY zz-seed-demo.sql` do `backend/database/Dockerfile`.

---

## API (resumo)

| Método | Rota | Descrição |
|---|---|---|
| POST | `/auth/login` | Autenticar usuário ativo por e-mail e senha (sem token) |
| GET | `/configuracoes` | Consultar mínimo global, exibição de fotos e contagem de mínimos próprios |
| PUT | `/configuracoes` | Alterar mínimo global e exibição de fotos |
| GET | `/avisos-falta` | Listar avisos de falta (`?status=ABERTO` ou `RESOLVIDO` opcional) |
| POST | `/avisos-falta` | Registrar aviso ou somar ao aviso aberto do produto |
| PATCH | `/avisos-falta/{id}/resolver` | Marcar aviso como resolvido |
| GET | `/movimentacoes` | Listar movimentações (`produtoId`, `usuarioId`, `tipo`, `de`, `ate`, `limite`) |
| GET | `/movimentacoes/produtos` | Listar produtos que já tiveram movimentação |
| POST | `/movimentacoes` | Registrar `ENTRADA`, `SAIDA` ou `AJUSTE` |
| GET | `/dashboard/resumo` | Consultar todos os indicadores do dashboard em uma chamada |
| GET | `/analise-estoque` | Listar produtos NEGATIVO, ZERADO e/ou BAIXO |
| GET | `/auditoria` | Consultar a trilha de auditoria (`usuarioId`, `acao`, `de`, `ate`, `limite`) |
| GET | `/perfis-acesso` | Listar perfis de acesso (`id` e `nome`) |
| GET | `/usuarios` | Listar usuários (`?incluirInativos=true` opcional) |
| GET | `/usuarios/{id}` | Buscar usuário por id |
| POST | `/usuarios` | Cadastrar usuário (nome, e-mail, senha, perfil) |
| PUT | `/usuarios/{id}` | Atualizar nome, e-mail e perfil — sem senha |
| PATCH | `/usuarios/{id}/senha` | Alterar ou redefinir a senha |
| DELETE | `/usuarios/{id}` | Inativar usuário (exclusão lógica) |
| GET | `/produtos` | Listar produtos do Bling (`termo`, `situacao`, `pagina`, `limite`) |
| GET | `/produtos/{id}` | Buscar produto por id no Bling |
| POST | `/produtos` | Cadastrar produto no Bling (exige `X-Usuario-Id`) |
| PATCH | `/produtos/{id}` | Editar dados do produto no Bling (exige `X-Usuario-Id`) |
| POST | `/produtos/{id}/inativar` | Inativar produto no Bling (exige `X-Usuario-Id`) |
| GET | `/bling/status` | Consultar conexão com o Bling e o depósito padrão |

Regras de contrato relevantes:

- **Formato de erro** — toda falha responde
  `{ "status", "mensagem", "erros": [{ "campo", "mensagem" }] }`. `status` repete o código HTTP;
  `erros` é vazio quando a falha não é de campo. Validação responde `400`, login inválido `401`,
  recurso inexistente `404`, conflito de unicidade `409`, regra de negócio `422`, cota do Bling
  `429`, falha de integração `502`, Bling indisponível `503` e falha inesperada `500` sem stack
  trace, SQL ou nome de tabela. Em rotas de escrita, erros também podem trazer `resultado`
  (`NAO_APLICADO` ou `INCERTO`) e o identificador conhecido (`produtoId` ou `sku`).
- **`POST /auth/login`** — recebe `email` e `senha`, exige usuário ativo e devolve `id`, `nome`,
  `email`, `perfilAcesso` e `ativo`, sem `senha`. Credencial inválida responde `401` com
  `Usuário ou senha incorretos.`. Não há JWT nesta fase (decisão de POC).
- **Integração com o Bling** — o backend usa `BLING_API_URL` e `BLING_API_TOKEN`. No Docker, o
  padrão é `http://bling-mock:3002/Api/v3` e `bling-test-token`. As rotas de produto, análise,
  dashboard, configuração e movimentação podem responder `429`, `502` ou `503` quando o Bling
  falha. O mock implementa Produtos, Depósitos e Estoques; o Bling real exigiria URL/token válidos
  e o fluxo OAuth2, que não faz parte desta entrega.
- **`GET /produtos`** — `situacao` aceita `ATIVOS` (padrão), `INATIVOS` ou `TODOS`; `pagina`
  começa em 1 e `limite` vai de 1 a 100 (padrão 25). A resposta usa `situacao`, `estoqueMinimo`,
  `estoqueMinimoEfetivo`, `quantidade` e `ativo`, sem categoria/fornecedor como entidades locais.
- **`POST /produtos`** — `sku` e `nome` são obrigatórios. `preco`, `descricao`, `marca`, `unidade`,
  `localizacao`, `estoqueMinimo`, `fotoUrl` e `quantidadeInicial` são opcionais. O produto é criado
  no Bling como produto simples ativo; quando `quantidadeInicial > 0`, o backend lança um balanço
  e registra `SALDO_INICIAL`. Exige `X-Usuario-Id`. Se o balanço falhar, responde `201` com
  `aviso` PARCIAL; se o cadastro ficar sem confirmação, responde `503` INCERTO com `sku`.
- **`PATCH /produtos/{id}`** — envia ao Bling somente os campos recebidos. `estoqueMinimo: null`
  volta ao mínimo global. Produto inativo responde `422`; SKU de outro produto responde `409`.
  Exige `X-Usuario-Id`.
- **`POST /produtos/{id}/inativar`** — altera a situação para `"I"` no Bling. Já inativo responde
  `422`. Responde `204`; se a inativação for confirmada mas a auditoria não puder ser gravada,
  responde `200` com `aviso` PARCIAL.
- **`POST /movimentacoes`** — aceita `ENTRADA` (soma), `SAIDA` (subtrai) e `AJUSTE` (substitui).
  `ENTRADA`/`SAIDA` exigem quantidade maior que zero; `AJUSTE` aceita zero ou mais e exige
  `observacao` com pelo menos 10 caracteres. `SAIDA` exige `motivo`; `motivo: OUTRO` exige
  `observacao` em qualquer tipo. `observacao` tem no máximo 255 caracteres e `documento` no
  máximo 120. O lançamento é feito no depósito padrão do Bling antes da gravação do histórico.
  Saída acima do saldo responde `422` com a mensagem contextual. `X-Usuario-Id` é opcional, mas,
  se informado, precisa ser igual a `usuarioId`.
- **`GET /movimentacoes`** — ordena da mais recente para a mais antiga e aceita `produtoId`,
  `usuarioId`, `tipo`, `de`, `ate` (datas inclusivas em `AAAA-MM-DD`) e `limite`. Parâmetros
  inválidos respondem `400` com `erros[].campo`.
- **`GET /movimentacoes/produtos`** — devolve os produtos que já tiveram movimentação, em ordem de
  nome, para alimentar o filtro da tela de histórico.
- **`GET /configuracoes`** — devolve `estoqueMinimoGlobal`, `exibirFotos` e
  `produtosComMinimoProprio`; sem linha persistida usa `5` e `true`. A contagem percorre o catálogo
  ativo do Bling e conta os produtos com mínimo próprio maior que zero.
- **`PUT /configuracoes`** — exige `estoqueMinimoGlobal` (inteiro maior ou igual a zero) e
  `exibirFotos`, cria a linha única quando não existe e responde no formato do `GET`. Exige
  `X-Usuario-Id`; o autor fica na auditoria.
- **`POST /avisos-falta`** — o produto é conferido no Bling (`404` se não existe, `422` se
  inativo) e o código e o nome são copiados para o aviso. Cada produto tem no máximo um aviso
  aberto. Sem aviso aberto, cria e responde `201`; com aviso aberto, incrementa `quantidadeAvisos`
  e responde `200`, mantendo o autor, a observação e a data do primeiro aviso. `somado` vem em
  todas as respostas de aviso. `X-Usuario-Id` é opcional, mas, se informado, precisa ser igual a
  `usuarioId`.
- **`GET /avisos-falta`** — ordena do mais recente para o mais antigo. `status` aceita `ABERTO` ou
  `RESOLVIDO`, em maiúsculas; outro valor responde `400`.
- **`GET /analise-estoque`** — considera só produtos ativos e classifica cada um em `NEGATIVO`
  (quantidade < 0), `ZERADO` (quantidade = 0) ou `BAIXO` (0 < quantidade <= mínimo efetivo). O
  filtro `situacao` aceita lista separada por vírgula com esses três valores; sem filtro, devolve
  todos.
- **`GET /dashboard/resumo`** — devolve `totalProdutosAtivos`, `produtosBaixoEstoque`
  (`0 < quantidade <= estoqueMinimoEfetivo`), `produtosZerados`, `produtosNegativos`,
  `movimentacoesHoje`, `entradasSaidas7Dias` (sempre 7 itens, do mais antigo até hoje, com
  `saidas` positivo) e `maisMovimentados` (até 5 produtos, somando o valor absoluto das variações
  de todo o histórico).
- **`GET /auditoria`** — filtra por `usuarioId`, `acao`, `de`, `ate` e `limite`; sem limite, devolve
  no máximo 25 entradas, da mais recente para a mais antiga.
- **`GET /bling/status`** — consulta o Bling a cada chamada e devolve `conectado` e
  `depositoPadrao` (`id` e `descricao`). Sem depósito padrão configurado, responde `502`.
- **Usuário** — `POST` exige `senha`; `PUT` não a exige nem a altera. A senha é gravada em texto
  puro neste MVP e nunca aparece nas respostas. `DELETE` do último administrador ativo responde
  `422`. Limite conhecido: o `PUT` ainda permite trocar o perfil desse administrador, porque o
  contrato só protege a inativação.
- **`PATCH /usuarios/{id}/senha`** — `novaSenha` tem de 8 a 150 caracteres. Com `senhaAtual`
  preenchida, confere antes de trocar; com `senhaAtual` ausente ou nula, redefine sem conferência.
  Usuário inativo responde `422`. **Risco de POC:** a API não tem token, então qualquer pessoa com
  acesso à rede pode redefinir a senha de qualquer usuário. A correção depende de JWT.
- **Datas** — o backend em Docker usa `TZ=America/Sao_Paulo`, então `dataMov` e o "hoje" do
  dashboard seguem o horário local da loja. Fora do Docker, vale o fuso da máquina.
- Campos desconhecidos no JSON são ignorados pelo Jackson.

Documentação interativa completa em **`http://localhost:8080/swagger-ui.html`**.

---

## Rodar com Docker (banco + mock do Bling + backend + frontend)

### Pré-requisitos

- Docker Desktop (ou Docker Engine + Compose v2) com o daemon ligado.
- Portas **8080** (API/Swagger), **8081** (portal) e **3002** (mock, apenas depuração) livres no
  host — ou troque a do portal em `FRONTEND_PORT`.
- Não é preciso ter Node, Java, Maven ou MySQL instalados.

### Passo a passo

Na **raiz do repositório**:

```bash
# 1. Criar o arquivo de ambiente (nunca versionado)
cp .env.example .env

# 2. Subir banco + mock + backend + frontend (build das quatro imagens)
docker compose up --build

# 3. Smoke: portal na 8081, Swagger na 8080 e mock na 3002
curl http://localhost:8081
curl http://localhost:8080/swagger-ui.html
curl http://localhost:3002/health
```

O que acontece nessa subida:

1. Build das imagens `blox-db` (banco + script de init), `blox-bling-mock` (Node/Express),
   `blox-backend` (jar compilado em multi-stage) e `blox-frontend` (Vite build + nginx) — na
   primeira vez demora (downloads do Maven e do npm); depois usa cache.
2. O container `db` inicializa o volume com o schema v6 e o seed e passa no healthcheck.
3. O container `bling-mock` cria `db.json` a partir de `db.seed.json`, passa no healthcheck e fica
   disponível em `bling-mock:3002`.
4. O container `backend` só então inicia, conecta em `jdbc:mysql://db:3306/controle_estoque`,
   aponta para `http://bling-mock:3002/Api/v3` e publica a API na porta 8080.
5. O container `frontend` sobe em seguida e publica o portal na porta 8081; o nginx encaminha
   `/api/` para `backend:8080` pela rede do compose.

> O front-end também pode ser reconstruído sozinho: `docker compose up --build frontend`.

### Variáveis de ambiente (`.env`)

Na raiz, copie `.env.example` para `.env` e ajuste os valores:

| Variável | Modelo | Descrição |
|---|---|---|
| `DB_USERNAME` | `blox_user` | Usuário MySQL dedicado criado no container do banco |
| `DB_PASSWORD` | `blox_password` | Senha do usuário dedicado (usado pelo backend) |
| `DB_ROOT_PASSWORD` | `root_password` | Senha do root **interna ao container** (apenas init/healthcheck) |
| `DB_URL` | `jdbc:mysql://db:3306/controle_estoque` | URL JDBC usada pelo backend em Docker |
| `FRONTEND_PORT` | `8081` | Porta do host que publica o portal (opcional; default do compose é 8081) |
| `BLING_API_URL` | `http://bling-mock:3002/Api/v3` | URL base da API do Bling usada pelo backend |
| `BLING_API_TOKEN` | `bling-test-token` | Token enviado ao Bling; no mock, o mesmo valor aceito por ele |

> O compose usa `${VAR:?...}` nas credenciais: **sem o `.env` na raiz, a subida falha de
> propósito** pedindo para copiar o `.env.example` — nenhum segredo é versionado.

### Comandos úteis

Na **raiz do repositório**:

```bash
docker compose logs -f backend      # acompanhar logs do backend
docker compose logs -f bling-mock   # acompanhar logs do mock
docker compose logs -f frontend     # acompanhar logs do nginx
docker compose ps                   # status dos containers
docker compose down                 # parar (preserva db-data e bling-data)
docker compose down -v              # parar e APAGAR os dois volumes (reinicializa schema e mock)
docker compose up --build           # subir de novo (rebuild se mudou código/Dockerfile)
```

> `docker compose down -v` apaga **banco e mock juntos**. O schema/seed e o `db.json` do mock são
> recriados na próxima subida.

### Solução de problemas

| Sintoma | Causa / solução |
|---|---|
| Falha `Defina DB_USERNAME no arquivo .env` | Falta o `.env` na raiz — rode `cp .env.example .env` |
| Init do banco falhou, volume meio-criado | Volume em estado inconsistente — `docker compose down -v` e suba de novo |
| `Port 8080 was already in use` | Outro processo na 8080 — libere a porta ou pare o outro backend |
| `Port 8081 was already in use` | Outro processo na 8081 — pare-o ou defina `FRONTEND_PORT` no `.env` |
| `Port 3002 was already in use` | Outro processo na 3002 — pare-o ou remova o mapeamento de porta do `bling-mock` |
| Quer acessar o MySQL de fora (DBeaver) | Descomente o bloco `ports` do serviço `db` no `docker-compose.yml` da raiz (ex.: `3307:3306`) |
| Mudou o script SQL e quer re-executar o init | `docker compose down -v` (o init só roda em volume novo) |
| Produto não aparece em `/produtos` | Confira se ele está ativo e não excluído no seed do mock |

---

## Rodar sem Docker (desenvolvimento local)

Requisitos: Java 21, Maven (ou use o wrapper), Node.js 20+ para o mock e um MySQL em
`localhost:3306` com o schema `controle_estoque` criado.

1. **Banco**: aplique o schema v6 e o seed no MySQL local:

   ```bash
   mysql -u root -p < backend/database/script-banco-v6.sql
   mysql -u root -p < backend/database/zz-seed-demo.sql
   ```

2. **Mock do Bling** (em outro terminal):

   ```bash
   cd mock-bling-api
   npm ci
   npm start
   ```

   O mock sobe em `http://127.0.0.1:3002/Api/v3` e aceita o token `bling-test-token`.

3. **Backend**:

   ```bash
   cd backend/backend/blox
   ./mvnw spring-boot:run
   ```

Sem nenhuma variável `DB_*` ou `BLING_*` definida, o backend usa os defaults do
`application.properties`: MySQL em `localhost:3306/controle_estoque` (usuário `root`, senha vazia)
e Bling em `http://localhost:3002/Api/v3` com `bling-test-token`.

Se o seu MySQL local usa outra senha/usuário, sobrescreva por variáveis de ambiente:

```bash
export DB_USERNAME=root
export DB_PASSWORD=sua_senha
./mvnw spring-boot:run
```

Também é possível sobrescrever o URL completo (`DB_URL`) e a URL/token do Bling
(`BLING_API_URL`, `BLING_API_TOKEN`).

> Se o script `mvnw` não estiver executável no seu clone, use `sh ./mvnw ...`.

---

## Testes e cobertura

O `verify` executa os testes, empacota a aplicação, gera o relatório do JaCoCo e valida o gate de
cobertura:

```bash
cd backend/backend/blox
./mvnw verify
```

O `pom.xml` configura o JaCoCo com:

- `prepare-agent` na fase de testes;
- relatório HTML/CSV/XML em `target/site/jacoco/`;
- execução `cobertura-minima` na fase `verify`, com regra `BUNDLE`, contador `LINE`,
  `COVEREDRATIO` mínimo de **0.50** e **sem exclusões** — services e mappers contam normalmente;
- o build falha se a cobertura de linhas cair abaixo de 50%.

Medição real do último `verify` neste repositório, em **06/12/2026**:

| Item | Resultado |
|---|---|
| Testes | **279** (0 falhas, 0 erros, 0 ignorados) |
| Cobertura de linhas | **82,8%** — 1.802 de 2.176 linhas no `target/site/jacoco/index.html` |
| Gate de 50% | **Aprovado** (`All coverage checks have been met.`) |
| Relatório | `target/site/jacoco/index.html` |

O CSV do JaCoCo apresenta 1.813 de 2.187 linhas (82,90%); há uma pequena diferença de 11 linhas
em relação ao HTML na versão usada do JaCoCo. O relatório HTML é a referência visual. Para o
número do gate, vale a regra `LINE`/`COVEREDRATIO` do bundle.

Para gerar apenas o JAR, sem o gate de cobertura:

```bash
./mvnw package             # gera target/blox-0.0.1-SNAPSHOT.jar
```

---

## Build do backend sem subir a API

```bash
cd backend/backend/blox
./mvnw package             # gera target/blox-0.0.1-SNAPSHOT.jar
```
