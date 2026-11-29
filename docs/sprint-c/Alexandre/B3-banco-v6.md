# B3 — Banco v6 e limpeza do modelo local

**Cards:** #96, apoio a #88 · **Responsável:** Alexandre  
**Contrato:** [B3 e Apêndice D](../../PLANO-V1-BLING.md#exercício-b3--banco-v6-e-limpeza)  
**Entrega para:** Lesly (B4/B5/B7), Alexandre (B6/B8/B9) e Mauro (I1)

## Posso começar quando

A [base comum](00-base-comum.md) for anunciada. B3 não depende de B0 nem B1.

## Posso concluir quando

O esquema v6 sobe em projeto Compose e volumes exclusivos, o Hibernate o valida, Márcia entra e os testes dos mappers/enums passam. O teste de ajustar −1 para 0 é um aceite **posterior com B6**, não requisito para declarar que o DDL subiu.

## Caminhos

- `backend/database/Dockerfile`
- `backend/database/script-banco-v6.sql` e `backend/database/zz-seed-demo.sql`
- `backend/backend/blox/src/main/java/com/portalblox/{entity,repository,dto,mapper,service,controller}`

## Passos

1. **Faça:** copie o v6 no Dockerfile do banco e modele as tabelas do Apêndice D.
   **Confira:** não existem tabelas de produto, localização, categoria ou fornecedor; `produto_id`, IDs de alvo e de lançamento aceitam `BIGINT`.
2. **Faça:** mantenha usuários, perfis e configurações no seed; use IDs reais do seed do mock em movimentos e avisos.
   **Confira:** `6423817753` cabe no banco e em `Long` nos filtros e resumos Java.
3. **Faça:** ajuste `MovimentacaoEstoque`, `AvisoFalta`, enums e crie `Auditoria`; remova classes exclusivas do catálogo local.
   **Confira:** quantidades históricas antes/depois aceitam números negativos e não existe `ESTORNO` nem origem.
4. **Faça:** onde a regra depende do Bling e ainda não foi refeita, deixe 501 e referência ao exercício responsável.
   **Confira:** nenhum retorno temporário parece sucesso.
5. **Faça:** teste os mappers de movimentação/aviso e os enums.
   **Confira:** DTO copia ID, SKU e nome sem buscar uma entidade `Produto`.

## Verificações separadas

**Aceite de B3 agora:** stack v6 descartável sobe, Hibernate valida e login funciona.

**Aceite posterior em B6:**

```text
Broca 5 mm: saldo observado -1
AJUSTE para 0 → histórico com produtoId 6423817753, antes -1, depois 0
```

Não migre nem apague o volume v5 do grupo. Use outro nome de projeto Compose e volumes próprios.

## Ao fazer o merge

Depois do merge, o back v6 não sobe contra o volume v5 do projeto `portal-blox` (`ddl-auto=validate`). Anuncie ao grupo o projeto v6 do dia a dia (por exemplo, `docker compose -p blox-v6 up -d --build`) e lembre que o volume v5 não deve ser apagado.

## Alternativa simples

Prefira os records/DTOs e mappers diretos já usados no projeto. Não adicione biblioteca de migração ou mapeamento sem explicar a necessidade, a alternativa atual e obter aprovação.
