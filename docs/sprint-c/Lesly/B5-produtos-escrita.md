# B5 — Produtos: escrita

**Cards:** #96, #88 · **Responsável:** Lesly  
**Contrato:** [B5, A.1 e A.4](../../PLANO-V1-BLING.md#exercício-b5--produtos-escrita)  
**Entrega para:** Tiago (F6), ClauDiana (F7/F10) e Alexandre (UAT)

## Posso começar quando

B4 lê produtos; B6 fornece o registro de saldo inicial; o primeiro marco de B9 fornece auditoria.

## Posso concluir quando

Cadastro, edição e inativação passam; duplicidade é detectada em qualquer saldo; criação parcial não é reenviada; foto gravada aparece após releitura; auditoria registra efeitos confirmados.

## Faça e confira

1. **Faça:** consulte o SKU nos filtros 0, 1 e 2 antes de criar ou trocar código.
   **Confira:** um SKU existente é 409 esteja o produto negativo, zerado ou positivo; na edição ignore apenas o próprio ID.
2. **Faça:** crie produto simples ativo; se quantidade inicial > 0, lance balanço e registre `SALDO_INICIAL`.
   **Confira:** Trena `000403`, inicial 4, aparece com 4 e uma linha de histórico.
3. **Faça:** em falha do balanço após criação, devolva `PARCIAL` com `produtoId`.
   **Confira:** a auditoria de criação permanece, o detalhe abre e o cadastro não é repetido.
4. **Faça:** PATCH envia só campos recebidos e inativação usa a rota de situação.
   **Confira:** inativo responde 422; mínimo `null` volta ao padrão.
5. **Faça:** grave mídia no formato do Bling e corrija o mock para projetar a primeira imagem.
   **Confira:** POST e PATCH devolvem a nova `fotoUrl` **após uma releitura**, não só ecoando o corpo.
6. **Faça:** teste SKUs duplicados com produtos em saldos distintos, inclusive `000103` e `000104`.

## Escrita incerta

Timeout após envio é `INCERTO` (503): informe o identificador conhecido, oriente conferência e não repita automaticamente. Se o Bling confirmou e só a gravação local falhou (auditoria ou histórico), a operação foi feita: responda 201 com `aviso` `PARCIAL`, sem nova tentativa automática.

## Formato das respostas

Decidido em 28/11 e registrado em [A.1](../../PLANO-V1-BLING.md#a1-formato-de-erro) (resumo nas [decisões de contrato](../README.md#decisões-de-contrato)):

```text
Cadastro criado, balanço recusado      → 201 Produto (quantidade 0) + aviso { resultado: "PARCIAL", mensagem: "Produto cadastrado; saldo inicial não lançado." }
Cadastro criado, balanço sem resposta  → 201 Produto (releitura) + aviso "Produto cadastrado; saldo inicial não confirmado."
SKU repetido, campo inválido, Bling recusou → erro (409/400/...) com erros[] e resultado "NAO_APLICADO"
Tempo esgotado na criação ou na edição → 503 com resultado "INCERTO" e o identificador conhecido (sku ou produtoId)
```

Avise Tiago ([F6](../Tiago/F6-cadastrar-produto.md)) quando o formato estiver implementado.

## Alternativa simples

Métodos diretos no service, reutilizando B4/B6/B9, são suficientes. Não crie saga/framework para duas chamadas na POC.
