# #95 — Consolidação documental

**Card:** #95 · **Responsável:** Mauro (consolidação)  
**Recebe de:** [João — proxy e ambientes](../Joao/95-proxy-ambientes.md) · [ClauDiana — fluxos por perfil](../ClauDiana/95-fluxos-perfil.md) · [Lesly — Swagger e README do back (B10)](../Lesly/B10-cobertura-documentacao.md) · [Alexandre — UAT](../Alexandre/I4-uat.md)  
**Entrega para:** o grupo e a banca, em 8/12

## Posso começar quando

Agora, montando a estrutura e os links. O conteúdo de cada parte chega dos colegas; as evidências chegam de I2, da UAT e do ensaio de I3.

## Posso concluir quando

Um documento de entrada liga cada parte e cada evidência ao fluxo que a produziu, sem repetir o contrato e sem evidência inventada.

## Estrutura sugerida

```text
1. Visão geral: Portal como interface do Bling (link para #97 no índice da Sprint C)
2. Como rodar: ambientes, proxy e Docker  → parte de João
3. Fluxos por perfil                       → parte de ClauDiana
4. API: Swagger e README do back           → links de B10 (não copiar)
5. Testes: unitários + cobertura, E2E, UAT → links para relatório JaCoCo, saída do Playwright e planilha
6. Integração por rota                     → tabela de I2
7. Demonstração                            → roteiro de I3
```

## Faça e confira

1. **Faça:** crie o documento de entrada e ligue as partes por link, sem copiar o conteúdo delas.
   **Confira:** se o Apêndice A mudar, nada neste documento precisa ser reescrito.
2. **Faça:** para cada evidência, registre a origem:

| Evidência | Fluxo que a produziu | Ambiente | Data | Quem executou |
|---|---|---|---|---|
| Print da saída recusada | I3 passo 2 · UAT linha de saldo insuficiente | `blox-demo` | — | — |
| Percentual de cobertura | `./mvnw verify` em B10 | Local | — | — |
| Saída da suíte Playwright | I2, `PW_BASE_URL=http://localhost:8081` | `blox-e2e` | — | — |

   **Confira:** colunas vazias ficam vazias até a execução. “Esperado” nunca é copiado para “obtido”.
3. **Faça:** confira que Swagger e README do back são apenas referenciados, como combinado em B10.
4. **Faça:** revise com cada autor a parte dele antes de fechar.
   **Confira:** cada parte tem um único responsável e um único arquivo de origem.

## Teste

Percorra todos os links do documento e confirme que cada evidência abre o fluxo, o teste ou a linha da UAT correspondente.

## Alternativa simples

Um `README` de entrega em Markdown com links. Não gere PDF ou site de documentação, a não ser que o grupo peça.
