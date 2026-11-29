# 00 — Liberar a base comum

**Card:** #96 · **Responsável:** Alexandre  
**Entrega para:** todo o grupo

## Posso começar quando

Agora. Esta tarefa antecede as branches de implementação. A preparação da UAT e do GANTT não precisa esperá-la.

## Posso concluir quando

A `development` **remota** contiver os itens abaixo em um mesmo ponto de partida, Alexandre tiver conferido esse commit remoto e compartilhado seu hash com o grupo:

- `mock-bling-api/` ampliado a partir de `913e8d9`;
- `tests/contract/bling-produtos/` e `tests/contract/bling-estoques/`;
- `docs/DECISOES-PORTAL-BLING.md`;
- `docs/PLANO-V1-BLING.md`;
- `docs/sprint-c/` (estes guias), que apontam para seções do plano revisado e precisam chegar junto com ele.

O merge ainda não foi realizado por este guia. Não registre hash ou sucesso antes de conferi-los no remoto.

## Faça e confira

1. **Faça:** compare a branch que receberá a base com a `development` remota. Preserve alterações locais de outras pessoas.
   **Confira:** os cinco grupos de arquivos acima aparecem no commit remoto escolhido.
2. **Faça:** rode as verificações documentadas nos READMEs dos dois recortes e do mock.
   **Confira:** anote os resultados reais; não copie a contagem histórica do plano como evidência nova.
3. **Faça:** compartilhe no canal do grupo o hash e a frase “novas branches partem deste commit”.
   **Confira:** B0, B1 e B3 podem abrir branches independentes a partir dele.

## Exemplo de comunicação

```text
Base da Sprint C conferida na development remota: <hash real>.
Contém mock, recortes de Produtos/Estoques, os dois documentos revisados e os guias da Sprint C.
```

## Alternativa simples

Se a base ainda estiver em mais de um PR, liste objetivamente o que falta e não anuncie liberação parcial como base concluída.
