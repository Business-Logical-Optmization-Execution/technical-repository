# #79 — GANTT da Sprint C

**Card:** #79 · **Consolida:** Tiago · **Informa os marcos do back:** Lesly  
**Fontes:** [mapa de dependências](../../PLANO-V1-BLING.md#21-mapa-de-dependências), [cronograma 2.4](../../PLANO-V1-BLING.md#24-cronograma-até-812) e o [índice da Sprint C](../README.md#mapa-de-dependências-e-entregas-antecipadas)  
**Entrega para:** todo o grupo e [Mauro](../Mauro/I3-slides.md), se o GANTT entrar nos slides

O GANTT mostra quem faz o quê, quando, e o que depende do quê, até a entrega. Ajuda o grupo a ver cedo onde vai faltar tempo.

## Posso começar quando

Agora. O GANTT não depende de código.

## Posso concluir quando

O GANTT mostra as dependências do back com os marcos informados por Lesly, as frentes do front em paralelo contra o mock, o congelamento de 4/12 e a entrega de 8/12, e o grupo revisou.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md (seções 2.1 e 2.4) e docs/sprint-c/Tiago/79-gantt.md. Vou montar o GANTT."* |
| Enunciado guiado | *"Enunciado do GANTT da Sprint C (#79)."* |
| Montar o Mermaid | *"Transforme estes marcos em um gantt Mermaid: (cole a lista)."* |
| Travei | *"O Mermaid não renderiza. O erro é este: (cole)."* |
| Correção | *"Revise meu GANTT contra o guia #79."* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Criar | `docs/GANTT-SPRINT-C.md` (Mermaid), ou uma planilha do grupo com o link registrado no índice |

## Regras

**R1. Datas fixas.** 4/12/2026 congelamento; 8/12/2026 entrega; 5 e 6/12 reserva. O resto são **estimativas**, atualizadas quando o marco real acontece; nunca prazo individual confirmado.

**R2. Back por Lesly.** Lesly informa os marcos dela (B0, B1 → B2 → B4, B5, B7, B10) e consolida com Alexandre os dele (Task 0, B3, primeiro PR de B9, saldo inicial de B6, B8).

**R3. Front em paralelo.** Nenhuma barra do front espera um exercício B para **começar**; a ligação com o back aparece só nos pontos 🔌 do I2.

**R4. Trilha I pelo 2.4.** I1 antes do congelamento (2/12); I2 nas rotas prontas a partir de 3/12 e completo em 7/12; I3 e I4 em 7/12. Os slides do #94 começam já; só o ensaio do I3 espera a integração.

**R5. Corte combinado.** O agrupamento por fornecedor do Dashboard sai primeiro. Auditoria e testes não são corte. Testes ficam dentro de cada exercício, não como fase separada.

## Passo a passo

**1. Marcos do back (R2).** Peça a Lesly a lista com dependências:

```json
[ { "exercicio": "B1", "responsavel": "Lesly", "dependeDe": ["Task 0"], "previsto": "2026-11-30" },
  { "exercicio": "B3", "responsavel": "Alexandre", "dependeDe": ["Task 0"], "previsto": "2026-11-30" } ]
```

As datas acima são exemplo de formato.

**2. Frentes do front (R3).**

```json
{ "F0 leitura": ["F2", "F3"], "F2": ["F4", "F9", "#81"], "F0 demais rotas": ["F5", "F6", "F7", "F8", "F10", "F11"], "F1": [] }
```

**3. Pontos 🔌 do I2.** `produtos` depois de B4/B5; `movimentacoes` depois de B6; `analise-estoque` e `dashboard` depois de B7; `avisos-falta` depois de B8; `auditoria` depois de B9.

**4. Trilha I e slides (R4).**

**5. Desenhar.** Em Markdown, o Mermaid renderiza no GitHub:

```json
gantt
    dateFormat YYYY-MM-DD
    title Sprint C (estimativa, atualizar com os marcos reais)
    section Back
    B1 cliente Bling        :b1, 2026-11-30, 1d
    B2 depósito padrão      :b2, after b1, 1d
    section Front
    F0 leitura              :f0, 2026-11-30, 1d
    F2 produto              :f2, after f0, 1d
    section Marcos
    Congelamento            :milestone, 2026-12-04, 0d
    Entrega                 :milestone, 2026-12-08, 0d
```

No arquivo `.md`, o bloco precisa da tag `mermaid` para renderizar; aqui ele aparece com `json` só pelo padrão destes guias. As barras são exemplo de sintaxe, não o cronograma do grupo.

**6. Revisão.** Mostre ao grupo, ajuste e registre o link no índice.

## Alternativa simples

Mermaid no repositório ou uma planilha. Não instale ferramenta de gestão.
