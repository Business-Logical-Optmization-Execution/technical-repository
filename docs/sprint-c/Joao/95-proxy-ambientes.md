# #95 — Proxy, mock e Spring

**Card:** #95 · **Responsável:** João (esta parte)  
**Contrato:** [I2 e Apêndice E.4](../../PLANO-V1-BLING.md#exercício-i2--integração-por-rota-)  
**Entrega para:** [Mauro, que consolida #95](../Mauro/95-consolidacao.md), e todo o grupo durante I2

## Posso começar quando

Agora: o proxy já existe em [`frontend/vite.config.js`](../../../frontend/vite.config.js). A tabela por rota é atualizada conforme os exercícios B ficam prontos.

## Posso concluir quando

A documentação explica os três ambientes, como trocar uma rota de destino, como confirmar o destino de uma requisição e a tabela de rotas com o estado real, e Mauro a incorporou ao documento consolidado.

## O que documentar

1. **Três ambientes**

| Ambiente | Como sobe | Para onde vai `/api` |
|---|---|---|
| Front com mock | `npm run dev:mock` em `frontend` | Tudo para o json-server (`:3001`), exceto as rotas de `ROTAS_NO_SPRING` |
| Front com Spring local | `npm run dev:mock` + back na `:8080` + mock do Bling na `:3002` | As rotas de `ROTAS_NO_SPRING` vão ao Spring; o resto, ao json-server |
| Só o Vite | `npm run dev` + back na `:8080` | Só funcionam as rotas de `ROTAS_NO_SPRING`; as demais falham com erro de proxy. Serve para conferir o destino |
| Stack do Docker | Compose da raiz, front em `http://localhost:8081` | Tudo vai ao Spring pelo nginx; o Spring fala com o mock do Bling |

2. **Como o proxy escolhe o destino.** Cada nome em `ROTAS_NO_SPRING` vira um prefixo `/api/<rota>` apontado para `SPRING_API_URL`; o `/api` genérico vai para `MOCK_API_URL`. A ordem importa: os prefixos do Spring são registrados antes.

```bash
# frontend/.env.local (não versionado)
MOCK_API_URL=http://localhost:3001
SPRING_API_URL=http://localhost:8080
ROTAS_NO_SPRING=auth,usuarios,perfis-acesso,produtos
```

Esperado: `GET /api/produtos?termo=nivel` vai ao Spring; `GET /api/movimentacoes` continua no mock.

3. **Como confirmar o destino.** Reinicie o Vite após editar `.env.local`. A aba Network mostra só `localhost:5173/api/...`, não o destino do proxy. Para conferir, rode só o Vite (`npm run dev`) com o Spring no ar: o que ainda depende do mock falha com erro de proxy. Não adianta parar o json-server dentro do `npm run dev:mock`, porque o `concurrently -k` derruba o Vite junto. Também vale olhar o log do Spring ou do `server.cjs`.
4. **Jornada que cruza rotas.** Escrever em uma rota e ler em outra só é válido quando as duas vão ao mesmo destino. Uma entrada de 5 no Spring seguida de um Detalhe lido no mock não prova o saldo de 7: `movimentacoes` e `produtos` precisam estar ambos em `ROTAS_NO_SPRING`. Detalhes em [I2](../Mauro/I2-integracao.md).
5. **E2E contra o mock.** O perfil de Playwright contra o Vite força `ROTAS_NO_SPRING` vazio, mesmo que o `.env.local` aponte rotas para o Spring. Isso é configurado por [Mauro](../Mauro/F0-playwright.md); a documentação só explica o motivo.
6. **Tabela por rota.** Copie a tabela de I2 e acrescente as colunas “testada contra o Spring em” e “por quem”. Preencha só o que foi executado.

| Exercício pronto | Acrescentar | Testada contra o Spring em | Por quem |
|---|---|---|---|
| B4 e B5 | `produtos` | — | — |
| B6 | `movimentacoes` | — | — |
| B7 | `analise-estoque`, `dashboard`, `configuracoes` | — | — |
| B8 | `avisos-falta` | — | — |
| B9 | `auditoria` (`usuarios` já está no Spring desde o E.4; retestar Usuários) | — | — |
| B1 | `bling` | — | — |

## Passo de validação após apontar uma rota

Para cada rota nova: acrescente o nome, reinicie o Vite, confirme o destino como no item 3, abra as telas da linha da tabela e confira na aba Network que a resposta tem o formato do Apêndice A. Anote data e autor somente depois de executar.

## Fora desta parte

Swagger e README do back são produzidos por [Lesly em B10](../Lesly/B10-cobertura-documentacao.md) e só referenciados aqui. Fluxos por perfil ficam com [ClauDiana](../ClauDiana/95-fluxos-perfil.md).

## Alternativa simples

Uma seção em Markdown com a tabela e os comandos é suficiente. Não crie script para alternar ambientes.
