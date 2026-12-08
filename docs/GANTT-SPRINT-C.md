# #79 — GANTT da Sprint C

**Card:** #79 · **Fontes:** [mapa de dependências](PLANO-V1-BLING.md#21-mapa-de-dependências), [cronograma 2.4](PLANO-V1-BLING.md#24-cronograma-até-812) e [índice da Sprint C](sprint-c/README.md)

Datas fixas: **4/12/2026** congelamento, **5 e 6/12** reserva, **8/12/2026** entrega.

As barras concluídas usam a **data real do merge** de cada PR na `development` (histórico do GitHub). O dia em que cada pessoa começou não está registrado, por isso cada barra ocupa só o dia do merge. As barras de 7 e 8/12 são o restante combinado, não prazo individual confirmado.

```mermaid
gantt
    dateFormat YYYY-MM-DD
    axisFormat %d/%m
    title Sprint C (merges reais até 07/12; restante estimado)

    section Base
    Base comum, mock do Bling e plano (#32)   :done, base, 2026-11-29, 1d
    B3 banco v6 (#33)                         :done, b3, 2026-11-30, 1d
    B0 configuração e testes (#34, #35)       :done, b0, 2026-12-01, 1d

    section Back
    B1 cliente Bling (#36)                    :done, b1, 2026-12-03, 1d
    B2 depósito padrão (#37)                  :done, b2, 2026-12-04, 1d
    B4 produtos leitura (#38)                 :done, b4, 2026-12-04, 1d
    B7 análise e dashboard (#40)              :done, b7, 2026-12-05, 1d
    B6 movimentações (#41)                    :done, b6, 2026-12-05, 1d
    B9 auditoria (#43–#45)                    :done, b9, 2026-12-05, 1d
    B5 produtos escrita (#49)                 :done, b5, 2026-12-06, 1d
    B8 avisos de falta (#53)                  :done, b8, 2026-12-06, 1d
    B10 cobertura e documentação (#54)        :done, b10, 2026-12-06, 1d

    section Front (em paralelo, contra o mock)
    F0 Playwright (#42)                       :done, f0p, 2026-12-06, 1d
    F0 dados e autoria (#46)                  :done, f0d, 2026-12-06, 1d
    F2 produto do Bling (#39)                 :done, f2, 2026-12-06, 1d
    F3 busca paginada (#48)                   :done, f3, 2026-12-06, 1d
    F11 filtro do histórico (#52)             :done, f11, 2026-12-06, 1d
    F1 limpeza (#55)                          :done, f1, 2026-12-07, 1d
    F5 saída e erros (#56)                    :done, f5, 2026-12-07, 1d
    F6 cadastrar produto (#57)                :done, f6, 2026-12-07, 1d
    F9 análise de estoque (#58)               :done, f9, 2026-12-07, 1d
    F8 avisos (#59)                           :done, f8, 2026-12-07, 1d
    F4 Início (#60)                           :done, f4, 2026-12-07, 1d
    F7 editar e inativar (#61)                :done, f7, 2026-12-07, 1d
    F10 auditoria (#62)                       :done, f10, 2026-12-07, 1d

    section #81 Dashboard
    Indicadores (#51)                         :done, d1, 2026-12-06, 1d
    Integração, reposição e E2E               :active, d2, 2026-12-07, 1d

    section Integração e entrega
    I1 stack de demonstração                  :i1, 2026-12-07, 1d
    I2 suíte contra o Docker                  :i2, after i1, 1d
    I4 UAT no stack de demonstração           :i4, after i1, 1d
    I3 ensaio do roteiro                      :i3, after i2, 1d

    section Documentação (#95)
    Fluxos por perfil (#47)                   :done, doc1, 2026-12-06, 1d
    Proxy, GANTT e entrega                    :active, doc2, 2026-12-07, 1d

    section Marcos
    Congelamento                              :milestone, 2026-12-04, 0d
    Entrega                                   :milestone, 2026-12-08, 0d
```

## Leitura

- **Atraso em relação ao 2.4.** O cronograma previa I1 antes do congelamento (2/12) e I2 a partir de 3/12. B1 entrou em 3/12 e B5 só em 6/12, então quase todo o front entrou depois do congelamento de 4/12, usando a reserva de 5 e 6/12.
- **O front não esperou o back para começar** (R3): as telas foram feitas contra o mock e a ligação com o Spring acontece no I2, rota por rota.
- **Corte combinado (R5):** o agrupamento por fornecedor do Dashboard saiu. Auditoria e testes não foram cortados; os testes estão dentro de cada exercício.
- **Pontos 🔌 do I2:** `produtos` depois de B4/B5; `movimentacoes` depois de B6; `analise-estoque` e `dashboard` depois de B7; `avisos-falta` depois de B8; `auditoria` depois de B9. Todos os B já estão na `development`.
