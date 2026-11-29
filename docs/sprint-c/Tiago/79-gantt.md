# #79 — GANTT da Sprint C

**Card:** #79 · **Consolida:** Tiago · **Informa os marcos do back:** Lesly  
**Fontes:** [mapa de dependências](../../PLANO-V1-BLING.md#21-mapa-de-dependências), [cronograma 2.4](../../PLANO-V1-BLING.md#24-cronograma-até-812) e o [índice da Sprint C](../README.md#mapa-de-dependências-e-entregas-antecipadas)  
**Entrega para:** todo o grupo e [Mauro](../Mauro/I3-slides.md), se o GANTT entrar nos slides

## Posso começar quando

Agora. O GANTT não depende de código.

## Posso concluir quando

O GANTT mostra as dependências do back com os marcos informados por Lesly, as frentes do front que andam em paralelo contra o mock, o congelamento de 4/12 e a entrega de 8/12, e o grupo revisou.

## Datas fixas

- **4/12/2026:** congelamento previsto de funcionalidades.
- **8/12/2026:** entrega.
- 5 e 6/12: reserva.

As demais datas são **estimativas**. Não as apresente como prazo individual confirmado; atualize quando o marco real acontecer.

## Faça e confira

1. **Faça:** peça a Lesly os marcos reais do back. Ela informa os dela (B0, B1 → B2 → B4, B5, B7 e B10) e consolida com Alexandre os dele (Task 0, B3, primeiro PR de B9, saldo inicial de B6, B8).
   **Confira:** cada barra do back tem um responsável e uma dependência explícita.
2. **Faça:** desenhe o front em frentes paralelas que começam no mock, não no Spring:

```text
F0 leitura ──► F2 ──► F4, F9, #81
          └──► F3
F0 demais rotas ──► F5, F6, F7, F8, F10, F11 (uma tela por rota pronta)
F1 (independente)
```

   **Confira:** nenhuma barra do front espera um exercício B para **começar**; a ligação com o back aparece só em I2.
3. **Faça:** marque os pontos 🔌 de I2: `produtos` após B4/B5, `movimentacoes` após B6, `analise-estoque`/`dashboard` após B7, `avisos-falta` após B8, `auditoria` após B9.
4. **Faça:** posicione a trilha I como no cronograma 2.4: I1 antes do congelamento (2/12); I2 nas rotas prontas a partir de 3/12 e completo em 7/12; I3 e I4 em 7/12. Os slides do #94 começam já, em paralelo; só o ensaio do roteiro I3 espera a integração. Os testes ficam dentro de cada exercício, não como fase separada.
5. **Faça:** marque o corte combinado: o agrupamento por fornecedor no Dashboard sai primeiro. Auditoria e testes não são corte.

## Exemplo de formato

Qualquer ferramenta serve. Em Markdown, o Mermaid renderiza no GitHub:

```mermaid
gantt
    dateFormat YYYY-MM-DD
    title Sprint C (estimativa — atualizar com os marcos reais)
    section Back
    B1 cliente Bling        :b1, 2026-11-30, 1d
    B2 depósito padrão      :b2, after b1, 1d
    B4 produtos leitura     :b4, after b2, 1d
    section Front
    F0 leitura              :f0, 2026-11-30, 1d
    F2 produto              :f2, after f0, 1d
    section Marcos
    Congelamento            :milestone, 2026-12-04, 0d
    Entrega                 :milestone, 2026-12-08, 0d
```

As barras acima são exemplo de sintaxe, não o cronograma do grupo.

## Alternativa simples

Mermaid no repositório ou uma planilha. Não instale ferramenta de gestão para isso.
