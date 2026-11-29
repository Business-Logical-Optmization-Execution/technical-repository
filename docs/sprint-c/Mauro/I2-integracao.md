# I2 / #90 — Integração por rota

**Cards:** #90, #88 · **Coordenação:** Mauro · **Testes e correções:** o autor de cada rota (B) e de cada tela (F)  
**Contrato:** [I2](../../PLANO-V1-BLING.md#exercício-i2--integração-por-rota-) · documentação do proxy: [João, #95](../Joao/95-proxy-ambientes.md)  
**Entrega para:** [I3](I3-slides.md), [UAT](../Alexandre/I4-uat.md) e [consolidação de #95](95-consolidacao.md)

## Posso começar quando

Cada linha começa quando o exercício do back correspondente estiver na `development`. A suíte completa contra o Docker depende de [I1](I1-stack.md).

## Posso concluir quando

Cada linha da tabela foi testada contra o Spring pelo autor, Mauro registrou o resultado, e a suíte Playwright inteira passou contra o stack de testes do Docker.

## Papéis

- **Autor da rota ou da tela:** aponta a rota, testa suas telas, corrige o que for seu e informa a Mauro com o resultado real.
- **Mauro:** mantém a tabela, cobra o teste da jornada e roda a suíte final. Não corrige código de colega.

## Tabela por rota

| Pronto | `ROTAS_NO_SPRING` | Telas | Autor que testa | Resultado |
|---|---|---|---|---|
| B4 e B5 | `produtos` | Busca, Detalhe, Cadastrar, Editar, Inativar | Lesly + João, ClauDiana, Tiago | — |
| B6 | `movimentacoes` | Entrada, Saída, Ajuste, Histórico | Alexandre + Tiago, João | — |
| B7 | `analise-estoque`, `dashboard`, `configuracoes` | Início, Análise, Dashboard, Configurações | Lesly + ClauDiana, João, Tiago | — |
| B8 | `avisos-falta` | Avisos de falta | Alexandre + Tiago | — |
| B9 | `auditoria` (`usuarios` já está no Spring desde o E.4: retestar) | Auditoria, Usuários | Alexandre + ClauDiana | — |
| B1 | `bling` | Só a conferência de I1 | Lesly | — |

Preencha “Resultado” só depois da execução.

## Endpoint isolado × jornada

**Endpoint isolado:** assim que uma rota fica pronta, teste-a sozinha. Basta acrescentá-la a `ROTAS_NO_SPRING`.

**Jornada “entrada de 5 → detalhe com 7”:** cruza duas rotas. Só vale quando **as duas** vão ao mesmo Spring, que fala com o mesmo mock do Bling.

```text
Errado:  ROTAS_NO_SPRING=movimentacoes
         POST /api/movimentacoes → Spring (Bling: 2 → 7)
         GET  /api/produtos/6423817762 → json-server (ainda 2 ou outro valor)  ✗ não prova nada

Certo:   ROTAS_NO_SPRING=produtos,movimentacoes
         POST → Spring; GET → Spring; Detalhe mostra 7 un.                      ✓
```

**Faça:** antes de aceitar a jornada, confirme que as duas chamadas foram ao Spring: rode só o Vite (`npm run dev`, sem o json-server), e uma chamada que ainda dependesse do mock falharia com erro de proxy. A aba Network não mostra o destino do proxy, e parar o json-server dentro do `npm run dev:mock` derruba o Vite junto (`concurrently -k`).

## Suíte Playwright contra o Spring

1. **Faça:** suba um projeto Compose **exclusivo para testes**, com volumes próprios, seguindo o cuidado de [I1](I1-stack.md): `docker compose -p blox-e2e up -d --build`.
   **Confira:** o projeto do dia a dia do grupo está parado, não removido.
2. **Faça:** em `frontend`, rode com `PW_BASE_URL=http://localhost:8081` e `npm run e2e`. No PowerShell: `$env:PW_BASE_URL='http://localhost:8081'; npm run e2e`.
3. **Faça:** cada teste segue a [regra de isolamento](F0-playwright.md#estado-isolado-por-cenário): cria seus dados mutáveis, restaura o que mudar e não altera de forma irreversível o seed. Um worker não restaura o seed: F5/F7 não podem mudar o saldo, o mínimo ou a situação usados por F8/F12.
4. **Faça:** ao terminar, `docker compose -p blox-e2e down -v`. **Nunca** zere o v5/v6 do grupo.
5. **Confira:** registre a saída real do comando. Se um teste falhar, abra o problema para o autor do exercício.

## Teste

A tabela preenchida e a saída da suíte contra o Docker. Teste manual de uma rota não substitui a suíte automatizada.

## Alternativa simples

Uma tabela no Markdown de #95 e os comandos acima. Não crie painel de acompanhamento.
