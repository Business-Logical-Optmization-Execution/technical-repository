# #95 — Fluxos por perfil

**Card:** #95 · **Responsável:** ClauDiana (esta parte)  
**Fontes:** [Apêndice A](../../PLANO-V1-BLING.md#apêndice-a--contrato-da-api-do-portal-v1), roteiro [I3](../Mauro/I3-slides.md) e as telas F2–F12  
**Entrega para:** [Mauro, que consolida o #95](../Mauro/95-consolidacao.md) e liga cada fluxo às evidências

Documento que descreve, passo a passo, o que cada perfil (Operador e Administrador) faz no Portal, a regra que pode impedir cada passo e onde ele termina. Serve para a banca e para quem for testar.

## Posso começar quando

Agora, a partir do contrato e das telas que já existem. Cada fluxo só ganha "verificado em" depois de executado.

## Posso concluir quando

Cada perfil tem seus fluxos descritos, com regra, mensagem e tela final; Mauro recebeu o documento; as linhas de evidência foram preenchidas por quem executou.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/ClauDiana/95-fluxos-perfil.md. Vou escrever os fluxos por perfil."* |
| Enunciado guiado | *"Enunciado da documentação de fluxos por perfil (#95)."* |
| Conferir permissões | *"Liste quais rotas de frontend/src/app/router/router.jsx estão dentro de ExigeAdmin."* |
| Travei | *"Não sei qual mensagem vai no fluxo X. Onde ela está no Apêndice A?"* |
| Correção | *"Revise meus fluxos por perfil contra o guia #95."* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Criar | `docs/FLUXOS-POR-PERFIL.md` |
| Usar sem mudar | `frontend/src/app/router/router.jsx` (permissões) e o Apêndice A do plano |

## Regras

**R1. Perfis do seed** (conferido em `router.jsx` em 28/11/2026; se o código mudar, ele vence):

| Perfil | Pessoas | Pode |
|---|---|---|
| Operador | Ronaldo, Valdir | Início, buscar, ver Detalhe, registrar entrada, saída e ajuste, avisar falta, Meu perfil |
| Administrador | Márcia, Carlos | Tudo do Operador, mais Histórico, Dashboard, Usuários e Configurações, e as telas novas: cadastrar, editar e inativar produto, Análise, Auditoria e resolver aviso |

**R2. Um fluxo por ação**, com passos, resultado esperado, regra que pode impedir, tela final e as colunas "verificado em" e "evidência".

**R3. Nenhuma regra nova.** Cada regra cita o status e a mensagem de A.1 ou A.6.

**R4. Evidência real.** "Verificado em" e "evidência" ficam vazios até alguém executar; a evidência aponta para a linha da [planilha de UAT](../Alexandre/I4-uat.md).

**R5. Fluxos mínimos.**
- Operador: buscar sem acento e por localização; entrada; saída com Avaria e com Outro; ajuste por contagem com justificativa; avisar falta.
- Administrador: Histórico do que o Operador fez; Análise → Detalhe → ajuste; cadastrar (incluindo o 201 com aviso, sem repetir o cadastro); editar e inativar; resolver aviso; Auditoria com filtro; Dashboard; Usuários (último Admin) e Configurações.
- Acesso: Operador numa rota de Administrador vê "Acesso negado".
- Erros do Bling: 429, 503 e resultado incerto, com a ação permitida de A.1, sem orientar reenvio de escrita que pode ter sido aplicada.

## Passo a passo

**1. Perfis (R1).** Confira a tabela contra o `router.jsx` atual.

**2. Fluxos (R2, R3, R5).** Escreva um por ação. Exemplo:

```json
{ "fluxo": "Operador — Registrar saída",
  "passos": ["Buscar 'nivel' → Detalhe do Nível de Alumínio (2 un.)", "Registrar saída → motivo Avaria → quantidade 1 → confirmar"],
  "esperado": "Toast com '1 un.'; o Detalhe mostra 1 un. (o Histórico é conferido por um Administrador)",
  "regraQuePodeImpedir": "Saída maior que o saldo: a tela bloqueia o botão; se o pedido chegar ao back, 422 'Não dá para tirar 100 un.: a quantidade atual é 2 un.'",
  "telaFinal": "Detalhe", "verificadoEm": "", "evidencia": "" }
```

**3. Evidências (R4).** Combine com Alexandre a linha da UAT de cada fluxo.

**4. Entregar a Mauro.** Mande o link do arquivo. Proxy e ambientes são de [João](../Joao/95-proxy-ambientes.md); Swagger e README do back, de [Lesly](../Lesly/B10-cobertura-documentacao.md).

## Alternativa simples

Um Markdown com uma seção por perfil. Não produza vídeo nem prints novos para esta parte; as evidências vêm da UAT.
