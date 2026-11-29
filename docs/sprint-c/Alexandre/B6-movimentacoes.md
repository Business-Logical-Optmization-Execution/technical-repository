# B6 — Movimentações

**Cards:** #96, #88 · **Responsável:** Alexandre  
**Contrato:** [B6 e A.6](../../PLANO-V1-BLING.md#exercício-b6--movimentações)  
**Entrega para:** Lesly (B5), João (F11) e Tiago (F5)

## Posso começar quando

B2 fornece o depósito padrão, B3 fornece histórico v6 e M3 já fornece lançamentos no mock.

## Posso concluir quando

Entrada, saída, ajuste, histórico e lista de produtos movimentados passam nos testes; concorrência local por produto/depósito foi tratada; falha remota ou local não causa reenvio automático.

## Faça e confira

1. **Faça:** siga a ordem A.6: validar → usuário ativo → produto ativo → saldo físico → regra de saída → POST no Bling → histórico.
   **Confira:** saída de 100 com saldo 2 responde 422 e não chama `POST /estoques`.
2. **Faça:** serialize, na instância da POC, operações concorrentes do mesmo produto e depósito.
   **Confira:** duas saídas concorrendo pela última unidade não são ambas aprovadas.
3. **Faça:** monte `observacoes` sem trechos vazios e limite a 255 caracteres.
   **Confira:** contém Portal, autor e tipo/motivo; observação/documento só aparecem quando preenchidos.
4. **Faça:** grave ID do lançamento, saldo observado, saldo calculado e cópia de produto.
   **Confira:** entrada de 5 no SKU `000402` registra 2 → 7 e o mock também passa a 7.
5. **Faça:** entregue cedo a operação reutilizável de `SALDO_INICIAL` para B5.
   **Confira:** balanço confirmado grava uma linha; quantidade inicial zero não chama o Bling.
6. **Faça:** implemente os GETs e testes.
   **Confira:** o histórico filtra `produtoId=6423817753` sem truncar e lista produtos pelo nome gravado.

## Falhas de escrita

- Recusa antes de efeito: `NAO_APLICADO`; pode oferecer nova tentativa após correção.
- Timeout após envio: `INCERTO`; conferir saldo, **não reenviar**.
- Bling confirmou e a gravação local falhou: `PARCIAL` (201 com aviso); o estoque mudou, **não reenviar**.
- Cadastro criado e saldo inicial falhou pertence ao fluxo `PARCIAL` de B5.

Formato decidido em 28/11 e registrado em [A.1](../../PLANO-V1-BLING.md#a1-formato-de-erro) (resumo nas [decisões de contrato](../README.md#decisões-de-contrato)):

```text
Recusa antes do efeito (422, 400, 429, conexão recusada) → erro com erros[] e resultado "NAO_APLICADO"
Tempo esgotado depois do POST /estoques                   → 503, resultado "INCERTO", produtoId
Bling confirmou, gravação do histórico falhou            → 201, Movimentacao com id: null, blingLancamentoId,
                                                            quantidadeAntes/Depois e aviso { resultado: "PARCIAL" }
```

No último caso o estoque mudou de fato no Bling, por isso não é erro. Não tente gravar o histórico de novo automaticamente; registre a falha no log com o `blingLancamentoId` para conferência.

Avise Tiago ([F5](../Tiago/F5-saida-erros.md)) quando o formato estiver implementado.

Use Mockito e o que o Spring já fornece. Uma fábrica simples de corpo de teste é útil só se vários casos repetirem o mesmo preparo; um objeto literal basta para um caso.
