# B8 — Avisos de falta

**Cards:** #96, #88 · **Responsável:** Alexandre  
**Contrato:** [B8 e A.7](../../PLANO-V1-BLING.md#exercício-b8--avisos-de-falta)  
**Entrega para:** João (rotas do mock) e Tiago (F8)

## Posso começar quando

B3 entregar a persistência v6 e B4 entregar leitura de produto do Bling.

## Posso concluir quando

O produto é validado no Bling, a cópia de ID/SKU/nome é gravada, e o teste concorrente real no MySQL prova a unicidade do aviso aberto.

## Faça e confira

1. **Faça:** valide produto inexistente e inativo antes de gravar.
   **Confira:** respostas 404 e 422 não criam aviso.
2. **Faça:** garanta no banco no máximo um aviso `ABERTO` por produto, permitindo vários `RESOLVIDO`.
   **Confira:** a garantia está no DDL/repositório, não apenas em um `if` sujeito a corrida.
3. **Faça:** incremente atomicamente e trate a disputa de inserção.
   **Confira no MySQL:** dois POSTs simultâneos retornam um **201** e um **200** com `somado: true`; existe um único aberto com `quantidadeAvisos: 2`.
4. **Faça:** resolva o aviso e envie outro para o mesmo produto.
   **Confira:** o resolvido permanece; um novo aberto é criado.
5. **Faça:** cubra também os casos unitários com Mockito.
   **Confira:** o DTO continua legível mesmo se o produto for inativado depois.

## Exemplo esperado

```text
POST concorrente A → 201
POST concorrente B → 200, somado=true
MySQL → 1 ABERTO, contador=2
resolver → RESOLVIDO
novo POST → 201, novo ABERTO
```

## Alternativa simples

Use a restrição condicional prevista no DDL e a transação/repetição controlada do banco. Não adicione fila distribuída para a POC sem necessidade e aprovação.
