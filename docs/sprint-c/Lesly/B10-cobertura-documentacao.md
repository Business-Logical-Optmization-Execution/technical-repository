# B10 — Cobertura, Swagger e README

**Cards:** #92, #96, apoio a #95 · **Responsável:** Lesly  
**Contrato:** [B10, A.13 e E.5](../../PLANO-V1-BLING.md#exercício-b10--swagger-e-readme)  
**Entrega para:** Mauro, João e ClauDiana (#95)

## Posso começar quando

As interfaces de documentação podem ser revisadas por rota; o fechamento depende de B4–B9.

## Posso concluir quando

`mvnw.cmd verify` falha abaixo de **50% de linhas**, passa com 50% ou mais, o Swagger contém exatamente as rotas vigentes e o README documenta configuração/execução com resultados medidos.

## Faça e confira

1. **Faça:** atualize `controller/docs/` com exemplos do seed.
   **Confira:** “Try it out” funciona para produtos, movimentos, análise, avisos, auditoria, dashboard e status.
2. **Faça:** remova documentação das rotas de A.13 e registre as variáveis Bling.
   **Confira:** não aparecem fornecedores, mutações antigas de produto nem sincronização.
3. **Faça:** ative o `jacoco:check` no `verify` com `LINE/COVEREDRATIO >= 0.50`.
   **Confira:** execute de verdade; não informe porcentagem lendo o limite configurado.
4. **Faça:** priorize testes dos services com menor cobertura no relatório.
   **Confira:** exclusões se limitam a classes sem regra, como bootstrap, DTOs e interfaces de docs; não escondem services.
5. **Faça:** entregue a #95 links para Swagger, seção do README, comando executado e evidência real.

## Resultado esperado

```text
mvnw.cmd verify → testes > 0; BUILD SUCCESS; cobertura de linhas >= 50%
```

O texto acima é critério, não evidência. Registre os números produzidos na execução.

## Alternativa simples

Documente nas interfaces já existentes e no README atual. Não adicione gerador de documentação ou teste sem aprovação.
