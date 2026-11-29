# B1 — Cliente do Bling e Adapter

**Cards:** #92, #96, #88 · **Responsável:** Lesly  
**Contrato:** [B1, A.1 e Apêndice B](../../PLANO-V1-BLING.md#exercício-b1--cliente-do-bling)  
**Entrega para:** B2, B4–B8 e Mauro (I1)

## Posso começar quando

A base comum for anunciada. B1 independe de B0 e B3; a configuração pode ser injetada quando B0 entrar.

## Problema e padrão

O Bling fala em envelope `data`, `codigo`, `saldoFisicoTotal`, filtros `idsProdutos[]` e erros próprios. O Portal fala em `Produto`, `sku`, `quantidade` e no erro A.1. Se controllers e services conhecerem o formato externo, cada tela repetirá essa tradução.

O **Adapter** é o cliente/mapeador que concentra essa diferença. Consulte [Adapter](https://refactoring.guru/pt-br/design-patterns/adapter). Ele não exige interface, herança nem biblioteca de mapeamento.

## Posso concluir quando

O cliente cobre as chamadas do Apêndice B, token/timeouts/envelopes funcionam, erros são traduzidos e `/bling/status` diferencia conexão, autenticação, cota e resposta inesperada.

## Faça e confira

1. **Faça:** use `RestClient` do Spring e configuração tipada.
   **Confira:** toda chamada leva `Authorization: Bearer`; `RestClient.Builder` é um builder fornecido, não motivo para criar Builder próprio.
2. **Faça:** modele somente os records externos necessários.
   **Confira:** `BlingProduto.codigo` não vira o DTO público por acidente.
3. **Faça:** traduza envelope e erro em um ponto.
   **Confira:** `fields[].element` vira `erros[].campo`; 429/502/503 preservam os significados de A.1.
4. **Faça:** teste com `MockRestServiceServer`.
   **Confira:** há cenários 200, 400 com fields, 401, 404, 429 e conexão recusada.

## Exemplo da diferença

```text
Bling (GET /estoques/saldos/1?idsProdutos[]=6423817762&filtroSaldoEstoque=1):
  { data: [ { produto: { id: 6423817762, codigo: "000402" }, saldoFisicoTotal: 2, saldoVirtualTotal: 2 } ] }
Portal (parte do Produto de A.4):
  { id: 6423817762, sku: "000402", quantidade: 2 }
```

Nas rotas de saldo, `data` é uma lista (Apêndice C.2); no detalhe do produto, é um objeto.

## Versão mínima

Um cliente concreto com métodos explícitos e um mapper direto passa no teste. Não adicione Feign, MapStruct ou outra biblioteca sem aprovação.
