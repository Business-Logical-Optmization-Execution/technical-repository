# I1 / #90 — Stack completo no Docker

**Card:** #90 · **Coordenação:** Mauro (confirmado pelo grupo; o card não tem membro no export)  
**Contrato:** [I1 e Apêndice E.1](../../PLANO-V1-BLING.md#exercício-i1--stack-completo-no-docker)  
**Correções:** quem fez o serviço que falhar (B0, B1, B2 com Lesly; B3 com Alexandre)  
**Entrega para:** [I2](I2-integracao.md), [I3](I3-slides.md) e a [UAT](../Alexandre/I4-uat.md)

## Posso começar quando

A preparação começa agora: os quatro serviços já existem no [`docker-compose.yml`](../../../docker-compose.yml). O aceite depende de B0, B1 e B2, porque `/api/bling/status` precisa do back falando com o mock.

## Posso concluir quando

Em um projeto Compose de demonstração, com volumes novos, os quatro serviços sobem, o login funciona em `http://localhost:8081` e `/api/bling/status` devolve o depósito padrão.

## Preservar o volume do grupo

O compose usa `name: portal-blox`. O banco do grupo (`db-data`) e o mock do Bling (`bling-data`) desse projeto **não** podem ser apagados.

- Use um nome de projeto exclusivo, o **mesmo** na subida e na limpeza: `-p blox-demo`.
- As portas 8080 e 3002 são fixas no compose; antes de subir a demonstração, pare o projeto que o grupo usa no dia a dia (`docker compose -p portal-blox stop` antes de B3; o projeto v6 depois). **Não** use `down -v` no projeto do grupo.
- Mudar portas do compose é alteração de B0; combine com Lesly antes.

## Faça e confira

1. **Faça:** a partir da raiz, com `.env` criado de `.env.example`:

```bash
docker compose -p blox-demo up -d --build
docker compose -p blox-demo ps
```

   **Confira:** `db`, `bling-mock`, `backend` e `frontend` em execução; `db` e `bling-mock` saudáveis.
2. **Faça:** abra `http://localhost:8081` e entre como Márcia.
   **Confira:** o Início aparece; o login passou pelo nginx até o Spring.
3. **Faça:** pelo front, consulte o estado do Bling.

```text
GET http://localhost:8081/api/bling/status
Esperado: 200 { "conectado": true, "depositoPadrao": { "id": 1, "descricao": "Depósito Geral" } }
```

4. **Faça:** se algo falhar, identifique o serviço pelo log (`docker compose -p blox-demo logs backend`) e entregue ao autor do exercício com o comando e a saída.
   **Confira:** Mauro não corrige o código do colega; registra e acompanha.
5. **Faça:** ao terminar a demonstração:

```bash
docker compose -p blox-demo down -v     # apaga só os volumes de blox-demo
docker compose -p portal-blox start     # volta o projeto do grupo (depois de B3, o projeto v6)
```

## Depois do merge de B3

O back v6 valida o esquema (`ddl-auto=validate`) e não sobe contra o volume v5 do projeto `portal-blox`. A partir do merge, o grupo usa no dia a dia um projeto v6 próprio, por exemplo `docker compose -p blox-v6 up -d --build`, com volumes novos. O volume v5 fica guardado e não é apagado. Alexandre anuncia esse projeto no merge de B3.

## Teste

O aceite é a sequência acima executada e registrada com data e resultado real. A subida do stack em M4 não substitui I1.

## Alternativa simples

Comandos do Compose documentados. Não crie script de orquestração novo.
