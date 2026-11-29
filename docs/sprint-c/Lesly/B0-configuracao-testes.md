# B0 — Configuração e base dos testes 🧱

**Cards:** #92, #96, #88 · **Responsável:** Lesly  
**Contrato:** [B0 e Apêndice E](../../PLANO-V1-BLING.md#exercício-b0--configuração-)  
**Entrega para:** todos do backend e Mauro (I1)

A URL e o token do Bling passam a vir do ambiente, e o back ganha uma base de testes que roda de verdade e mede cobertura. Hoje o `mvnw verify` executa **zero testes**: o único arquivo de teste não tem nenhum método com `@Test`.

## Posso começar quando

Alexandre anunciar a [base comum](../Alexandre/00-base-comum.md). B0 não depende de B1 nem de B3.

## Posso concluir quando

A aplicação aceita a configuração padrão e a configuração por ambiente; o `backend` do compose espera o mock do Bling ficar saudável; `mvnw.cmd verify` executa pelo menos um teste e gera o relatório do JaCoCo. Zero testes executados é falha.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B0 é infraestrutura (🧱): pode pedir a implementação, mas leia o que foi feito.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Lesly/B0-configuracao-testes.md. Vou fazer o exercício B0."* |
| Enunciado guiado | *"Enunciado do exercício B0."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do B0."* |
| Dica | *"Dica para o passo 5 do B0, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do B0. O erro é este: (cole o erro inteiro)."* |
| Implementação | *"Pode implementar o exercício B0."* |
| Correção | *"Corrija o exercício B0."* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Modificar | `backend/backend/blox/src/main/resources/application.properties` |
| Modificar | `docker-compose.yml` (serviço `backend`) |
| Modificar | `.env.example` (raiz) |
| Modificar | `backend/backend/blox/pom.xml` (Surefire e JaCoCo) |
| Criar | `backend/backend/blox/src/test/java/com/portalblox/ConfiguracaoBlingTest.java` |
| Não mexer | `PortalBloxApplicationTests.java`: não o transforme em `@SpringBootTest`, que exigiria banco |

## Regras

**R1. Propriedades (E.2).** Valores padrão para rodar fora do Docker contra o mock local:

```json
bling.api.url=${BLING_API_URL:http://localhost:3002/Api/v3}
bling.api.token=${BLING_API_TOKEN:bling-test-token}
bling.api.connect-timeout=3s
bling.api.read-timeout=10s
```

**R2. Compose (E.1).** O `backend` recebe `BLING_API_URL` (padrão `http://bling-mock:3002/Api/v3`) e `BLING_API_TOKEN`, e depende do `bling-mock` com `condition: service_healthy`, além do `db`.

**R3. Segredo fora do Git.** Valores reais ficam no `.env`, que não é versionado. O `.env.example` traz só o exemplo e um comentário por variável (E.3).

**R4. Zero testes é falha.** O Surefire deve falhar quando nenhum teste for executado.

**R5. JaCoCo desde já, sem a regra de 50%.** Em B0 entram o agente (`prepare-agent`) e o relatório na fase `verify`. A regra `check` de 50% entra só em B10 (E.5).

**R6. Bibliotecas.** JUnit, Mockito, `spring-test` e JaCoCo são obrigatórios e não precisam de autorização. Os três primeiros já vêm pelos starters de teste do `pom.xml` (`spring-boot-starter-*-test`): não duplique.

## Passo a passo

**1. Propriedades (R1).** Acrescente as quatro linhas ao `application.properties`.

**2. Compose e exemplo (R2, R3).** Acrescente as variáveis ao `backend`, o `depends_on` do mock e as duas linhas comentadas ao `.env.example`.

```json
BLING_API_URL=http://bling-mock:3002/Api/v3
BLING_API_TOKEN=bling-test-token
```

**3. Surefire (R4).** Configure o plugin para falhar sem testes. Confira rodando antes de criar qualquer teste: o build deve **falhar**.

```json
cd backend/backend/blox
mvnw.cmd verify
```

**4. JaCoCo (R5).** Acrescente o plugin com `prepare-agent` e `report` (a versão e o formato estão em E.5, sem a execução `cobertura-minima`).

**5. Teste da configuração.** Em `ConfiguracaoBlingTest`, prove os valores, não só que algo sobe:
- sem variáveis, `bling.api.url` vale `http://localhost:3002/Api/v3`;
- com `BLING_API_URL` definida, vale o valor definido.

Dica: o `ApplicationContextRunner` do Spring Boot Test lê propriedades sem subir o banco.

**6. Conferência.**

```json
cd backend/backend/blox
mvnw.cmd verify
```

Confira: `Tests run` maior que zero, `BUILD SUCCESS` e a pasta `target/site/jacoco/` com o `index.html`. Depois, num projeto Compose próprio:

```json
docker compose -p blox-b0 up -d --build
docker compose -p blox-b0 ps
docker compose -p blox-b0 down -v
```

Confira: o `backend` só sobe depois que o `bling-mock` fica `healthy`.

**Se travar:**
- `No tests to run` mesmo com o teste criado: o método precisa de `@Test` do `org.junit.jupiter.api`.
- O teste tenta conectar no MySQL: você usou `@SpringBootTest`. Troque pela abordagem do passo 5.

## Alternativa simples

Propriedades tipadas e os plugins Maven já previstos. Não crie carregador de `.env` em Java.
