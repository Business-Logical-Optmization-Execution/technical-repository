# I1 / #90 — Stack completo no Docker

**Card:** #90 · **Coordenação:** Mauro (confirmado pelo grupo; o card não tem membro no export)  
**Contrato:** [I1 e Apêndice E.1](../../PLANO-V1-BLING.md#exercício-i1--stack-completo-no-docker)  
**Correções:** quem fez o serviço que falhar (B0, B1, B2 com Lesly; B3 com Alexandre)  
**Entrega para:** [I2](I2-integracao.md), [I3](I3-slides.md) e a [UAT](../Alexandre/I4-uat.md)

Os quatro serviços (banco, mock do Bling, back e front) sobem juntos pelo compose da raiz, num projeto de demonstração com volumes novos, e o front consegue falar com o Bling pelo back.

## Posso começar quando

A preparação começa agora: os quatro serviços já existem no [`docker-compose.yml`](../../../docker-compose.yml). O aceite depende de B0, B1 e B2, porque `/api/bling/status` precisa do back falando com o mock.

## Posso concluir quando

Num projeto Compose de demonstração com volumes novos, os quatro serviços sobem, o login funciona em `http://localhost:8081` e `/api/bling/status` devolve o depósito padrão.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Mauro/I1-stack.md. Vou subir o stack de demonstração."* |
| Enunciado guiado | *"Enunciado do exercício I1."* |
| Enunciado de um passo | *"Enunciado guiado do passo 4 do I1."* |
| Travei | *"Travei no passo 2 do I1. O log do serviço é este: (cole)."* |
| Entender um erro | *"O que este erro do docker compose quer dizer e de qual exercício é? (cole)"* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Usar sem mudar | `docker-compose.yml`, `.env.example` (copiar para `.env`) |
| Não mexer | Portas do compose (mudar é alteração de B0; combine com Lesly) |

## Regras

**R1. Projeto exclusivo.** Use um nome de projeto próprio, o **mesmo** na subida e na limpeza: `-p blox-demo`.

**R2. Volume do grupo intocado.** O compose usa `name: portal-blox`. Nunca rode `down -v` no projeto do grupo.

**R3. Portas fixas.** 8080 e 3002 são fixas: antes de subir a demonstração, pare o projeto que o grupo usa no dia a dia (`portal-blox` antes de B3; o projeto v6 depois).

**R4. Mauro coordena, não corrige.** Registre a falha com o comando e a saída e entregue ao autor do exercício.

**R5. Depois do merge de B3.** O back v6 valida o esquema (`ddl-auto=validate`) e não sobe contra o volume v5 de `portal-blox`. O grupo passa a usar um projeto v6 próprio no dia a dia (por exemplo, `blox-v6`), sem apagar o volume v5. Alexandre anuncia esse projeto no merge.

## Passo a passo

**1. Parar o projeto do grupo (R2, R3).**

```json
docker compose -p portal-blox stop
```

**2. Subir a demonstração (R1).** Na raiz, com `.env` criado a partir de `.env.example`:

```json
docker compose -p blox-demo up -d --build
docker compose -p blox-demo ps
```

Confira: `db`, `bling-mock`, `backend` e `frontend` em execução; `db` e `bling-mock` saudáveis.

**3. Login.** Abra `http://localhost:8081` e entre como Márcia. Confira: o Início aparece (o login passou pelo nginx até o Spring).

**4. Estado do Bling.**

```json
{ "requisicao": "GET http://localhost:8081/api/bling/status",
  "resposta": { "status": 200, "corpo": { "conectado": true, "depositoPadrao": { "id": 1, "descricao": "Depósito Geral" } } } }
```

**5. Se algo falhar (R4).**

```json
docker compose -p blox-demo logs backend
docker compose -p blox-demo logs bling-mock
```

**6. Limpar e voltar o projeto do grupo.**

```json
docker compose -p blox-demo down -v
docker compose -p portal-blox start
```

Depois de B3, troque `portal-blox` pelo projeto v6 do grupo (R5).

## Alternativa simples

Os comandos do Compose acima. Não crie script de orquestração.
