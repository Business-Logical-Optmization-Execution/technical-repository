# B3 — Banco v6 e limpeza do modelo local

**Cards:** #96, apoio a #88 · **Responsável:** Alexandre  
**Contrato:** [B3 e Apêndice D](../../PLANO-V1-BLING.md#exercício-b3--banco-v6-e-limpeza)  
**Entrega para:** Lesly (B4/B5/B7), Alexandre (B6/B8/B9) e Mauro (I1)

O banco deixa de guardar produtos, categorias e fornecedores: isso agora vive no Bling. Movimentações e avisos passam a guardar o ID do Bling e uma cópia do código e do nome. Entra a tabela de auditoria. Como o Hibernate só valida o esquema (`ddl-auto=validate`), banco e entidades mudam juntos.

## Posso começar quando

Alexandre anunciar a [base comum](00-base-comum.md). B3 não depende de B0 nem de B1. **Faça cedo:** B4 a B9 dependem dele.

## Posso concluir quando

O esquema v6 sobe num projeto Compose com volumes próprios, o Hibernate valida, Márcia entra e os testes dos mappers e enums passam. O ajuste da Broca 5 mm de −1 para 0 é um aceite **posterior, com B6**.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B3 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Alexandre/B3-banco-v6.md. Vou fazer o exercício B3."* |
| Enunciado guiado | *"Enunciado do exercício B3."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do B3."* |
| Dica | *"Dica para a unicidade condicional do passo 2 do B3, sem mostrar a resposta."* |
| Travei | *"Travei no passo 5 do B3. O Hibernate deu este erro: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B3."* |

## Arquivos

Base do Java: `backend/backend/blox/src/main/java/com/portalblox/`.

| Ação | Arquivo |
|---|---|
| Criar | `backend/database/script-banco-v6.sql` |
| Modificar | `backend/database/Dockerfile` (copiar o v6 no lugar do v5) |
| Modificar | `backend/database/zz-seed-demo.sql` |
| Modificar | `entity/MovimentacaoEstoque.java`, `entity/AvisoFalta.java` (ID `Long` do Bling + cópia de SKU e nome) |
| Modificar | `entity/MotivoMovimentacao.java` (`AVARIA`, `OUTRO`) e `entity/TipoMovimentacao.java` (sem `ESTORNO`) |
| Criar | `entity/Auditoria.java` e `repository/AuditoriaRepository.java` |
| Modificar | `mapper/MovimentacaoMapper.java`, `mapper/AvisoFaltaMapper.java`, `dto/MovimentacaoResponseDto.java`, `dto/AvisoFaltaResponseDto.java`, `dto/MovimentacaoFiltro.java` |
| Deletar | `entity/Produto.java`, `ProdutoLocalizacao.java`, `Categoria.java`, `Fornecedor.java`, `OrigemMovimentacao.java` |
| Deletar | `repository/ProdutoRepository.java`, `CategoriaRepository.java`, `FornecedorRepository.java` |
| Deletar | `controller/FornecedorController.java`, `controller/docs/FornecedorApi.java`, `service/FornecedorService.java`, `mapper/FornecedorMapper.java`, `dto/FornecedorRequestDto.java`, `dto/FornecedorResponseDto.java` |
| Deletar | `exception/CategoriaNaoEncontradaException.java` e as quatro `Fornecedor*Exception.java` |
| Modificar (501 temporário) | Métodos de `ProdutoService`, `MovimentacaoService`, `MovimentacaoEstoqueService`, `DashboardService` e `AvisoFaltaService` que dependiam do produto local |
| Criar | `backend/backend/blox/src/test/java/com/portalblox/mapper/MovimentacaoMapperTest.java` e `AvisoFaltaMapperTest.java` |

## Regras

**R1. Tabelas do Apêndice D.** Saem `produtos`, `produto_localizacoes`, `categorias` e `fornecedores`. Ficam `usuarios`, `perfis_acesso`, `configuracoes` e `campanhas`, sem mudança.

**R2. ID do Bling.** `produto_id` é `BIGINT` sem chave estrangeira e `Long` no Java, inclusive em filtros e resumos. `6423817753` precisa caber em todo lugar.

**R3. Cópia do produto.** `movimentacoes_estoque` e `avisos_falta` guardam `produto_sku` (VARCHAR 60) e `produto_nome` (VARCHAR 150) do momento da operação.

**R4. Saldos negativos.** Não transporte os `CHECK >= 0` do v5 em `quantidade_antes` e `quantidade_depois`.

**R5. Um aviso aberto por produto no DDL.** A unicidade condicional que B8 usa já nasce no v6: no máximo um `ABERTO` por produto, vários `RESOLVIDO`.

**R6. 501 que não parece sucesso.** Onde a regra depende do Bling e ainda não foi refeita, responda 501 com um comentário apontando o exercício que refaz (B4 a B9).

**R7. Volume v5 intocado.** O v6 sobe num volume novo. Não migre nem apague o volume v5 do grupo.

## Passo a passo

**1. Limpeza.** Apague as classes da tabela "Deletar". Use os erros do compilador para achar quem ainda as usa e troque por 501 (R6).

**2. DDL v6 (R1 a R5).** Escreva `script-banco-v6.sql` a partir do v5, aplicando o Apêndice D. Para R5, pesquise "unique index on generated column MySQL": uma coluna que vale o `produto_id` quando o aviso está aberto e `NULL` quando resolvido, com índice único.

**3. Seed.** Mantenha usuários, perfis e configurações (mínimo global 5). Movimentações e um aviso de demonstração usam IDs do seed do mock do Bling:

```json
{ "movimentacao": { "produto_id": 6423817762, "produto_sku": "000402", "produto_nome": "Nível de Alumínio 60 cm", "tipo": "ENTRADA" },
  "aviso": { "produto_id": 6423817761, "produto_sku": "000401", "produto_nome": "Fita Métrica 5 m", "status": "ABERTO", "quantidade_avisos": 1 } }
```

**4. Entidades, enums e Dockerfile.** Ajuste as entidades ao DDL, crie `Auditoria` (colunas de D: `usuario_id`, `acao`, `alvo_tipo`, `alvo_id`, `alvo_descricao`, `detalhe`, `criado_em`) e troque o v5 pelo v6 no Dockerfile do banco.

**5. Subir num projeto próprio (R7).**

```json
docker compose -p blox-b3 up -d --build
docker compose -p blox-b3 logs backend
docker compose -p blox-b3 down -v
```

Confira: o log do backend não mostra erro de validação do Hibernate e Márcia entra pelo front em `http://localhost:8081`. Pare antes o projeto do grupo (`docker compose -p portal-blox stop`), porque as portas são as mesmas.

**6. Testes.** Em `MovimentacaoMapperTest` e `AvisoFaltaMapperTest`, confira que o DTO leva ID, SKU e nome da cópia, sem buscar produto:

```json
{ "entidade": { "produtoId": 6423817753, "produtoSku": "000103", "produtoNome": "Broca Aço Rápido 5 mm", "quantidadeAntes": -1, "quantidadeDepois": 0 },
  "dto": { "produto": { "id": 6423817753, "sku": "000103", "nome": "Broca Aço Rápido 5 mm" }, "quantidadeAntes": -1, "quantidadeDepois": 0 } }
```

**7. Ao fazer o merge.** O back v6 não sobe contra o volume v5 do projeto `portal-blox`. Anuncie ao grupo o projeto v6 do dia a dia e lembre que o volume v5 não deve ser apagado:

```json
docker compose -p blox-v6 up -d --build
```

**Se travar:**
- `Schema-validation: missing column` ou `wrong column type`: a entidade e o DDL não batem; compare nome e tipo da coluna citada.
- O seed não roda: o MySQL só executa os scripts de inicialização com o volume vazio. Use um projeto novo ou `down -v` **no seu projeto**, nunca no do grupo.

## Aceite posterior, com B6

```json
{ "acao": "AJUSTE da Broca 5 mm para 0", "historico": { "produtoId": 6423817753, "quantidadeAntes": -1, "quantidadeDepois": 0 } }
```

## Alternativa simples

Entidades e mappers diretos como os que o projeto já usa. Não adicione biblioteca de migração ou de mapeamento; para biblioteca nova, siga a [regra de dependências](../README.md#regra-comum-de-cada-guia).
