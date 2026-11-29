# #95 — Consolidação documental

**Card:** #95 · **Responsável:** Mauro (consolidação)  
**Recebe de:** [João — proxy e ambientes](../Joao/95-proxy-ambientes.md) · [ClauDiana — fluxos por perfil](../ClauDiana/95-fluxos-perfil.md) · [Lesly — Swagger e README do back (B10)](../Lesly/B10-cobertura-documentacao.md) · [Alexandre — UAT](../Alexandre/I4-uat.md)  
**Entrega para:** o grupo e a banca, em 8/12

Um documento de entrada que liga todas as partes da documentação e cada evidência ao fluxo que a produziu, sem copiar o contrato nem inventar resultado.

## Posso começar quando

Agora, montando a estrutura e os links. O conteúdo de cada parte chega dos colegas; as evidências chegam do I2, da UAT e do ensaio do I3.

## Posso concluir quando

O documento liga cada parte e cada evidência ao fluxo de origem, cada autor revisou a sua parte e todos os links abrem.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/sprint-c/Mauro/95-consolidacao.md. Vou montar o documento de entrega."* |
| Enunciado guiado | *"Enunciado da consolidação documental (#95)."* |
| Conferir links | *"Confira se todos os links do docs/ENTREGA-V1.md abrem."* |
| Correção | *"Revise o documento de entrega contra o guia #95."* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Criar | `docs/ENTREGA-V1.md` |
| Usar sem mudar | `frontend/README.md` (proxy, de João), `docs/FLUXOS-POR-PERFIL.md` (ClauDiana), `backend/README.md` e Swagger (Lesly), planilha de UAT (Alexandre) |

## Regras

**R1. Ligar, não copiar.** O documento aponta para cada parte por link. Se o Apêndice A mudar, nada aqui precisa ser reescrito.

**R2. Evidência com origem.** Cada evidência traz o fluxo que a produziu, o ambiente, a data e quem executou. Colunas vazias ficam vazias até a execução; "esperado" nunca vira "obtido".

**R3. Um dono por parte.** Cada parte tem um responsável e um arquivo de origem.

**R4. Swagger e README só referenciados.** Como combinado em B10.

## Passo a passo

**1. Estrutura (R1).**

```json
[ "1. Visão geral: Portal como interface do Bling (link para o #97 no índice da Sprint C)",
  "2. Como rodar: ambientes, proxy e Docker (frontend/README.md, de João)",
  "3. Fluxos por perfil (docs/FLUXOS-POR-PERFIL.md, de ClauDiana)",
  "4. API: Swagger e README do back (links de B10, de Lesly)",
  "5. Testes: unitários e cobertura, E2E, UAT (relatório JaCoCo, saída do Playwright, planilha)",
  "6. Integração por rota (tabela do I2)",
  "7. Demonstração (roteiro do I3)" ]
```

**2. Tabela de evidências (R2).**

```json
[ { "evidencia": "Print da saída recusada", "fluxo": "I3 passo 2 · UAT 'Saída maior que o saldo'", "ambiente": "blox-demo", "data": "", "quemExecutou": "" },
  { "evidencia": "Cobertura de linhas", "fluxo": "mvnw.cmd verify em B10", "ambiente": "local", "data": "", "quemExecutou": "" },
  { "evidencia": "Saída da suíte Playwright", "fluxo": "I2, PW_BASE_URL=http://localhost:8081", "ambiente": "blox-e2e", "data": "", "quemExecutou": "" } ]
```

**3. Revisão com cada autor (R3, R4).**

**4. Conferir os links.** Abra cada link do documento e confirme que leva ao fluxo, ao teste ou à linha da UAT certa.

## Alternativa simples

Um Markdown de entrega com links. Não gere PDF nem site de documentação, a não ser que o grupo peça.
