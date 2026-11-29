# I3 / #94 — Roteiro da demonstração e slides V3

**Card:** #94 · **Responsável:** Mauro  
**Contrato:** [I3](../../PLANO-V1-BLING.md#exercício-i3--roteiro-da-demonstração)  
**Recebe de:** [I2](I2-integracao.md) (rotas integradas), [#97 no índice](../README.md#97--mudanças-desta-entrega-portal-como-interface-do-bling) e [GANTT de Tiago](../Tiago/79-gantt.md)  
**Entrega para:** o grupo, na apresentação de 8/12

O roteiro de 5 minutos mostra o Portal funcionando de ponta a ponta com os produtos do seed. Os slides contam a mudança para o Bling e mostram só resultados reais.

## Posso começar quando

Os slides começam agora. O ensaio do roteiro espera o I2 e um projeto de demonstração com seed limpo ([I1](I1-stack.md)).

## Posso concluir quando

O roteiro roda inteiro em 5 minutos a partir de um projeto de demonstração com seed limpo, e cada resultado nos slides aponta para o fluxo que o produziu.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Mauro/I3-slides.md. Vou preparar o roteiro e os slides."* |
| Enunciado guiado | *"Enunciado do exercício I3."* |
| Estrutura dos slides | *"Proponha uma estrutura de slides para o #94 com base na tabela do #97 do índice."* |
| Travei | *"O passo 4 do roteiro não bateu com o esperado: (descreva). Onde conferir?"* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Criar | Slides V3 na ferramenta do grupo; o link vai para a [consolidação do #95](95-consolidacao.md) |
| Usar sem mudar | `docker-compose.yml` (projeto de demonstração) |

## Regras

**R1. Slides só com resultado real.** Estrutura, narrativa, arquitetura (diagrama 1.1 do plano) e a tabela "antes / nesta entrega" do #97 podem ser feitas já. Prints, porcentagem de cobertura e resultado da UAT ficam vazios até existirem.

**R2. Seed limpo antes de cada ensaio.** O roteiro altera os dados; ensaiar duas vezes seguidas sem recriar dá números diferentes.

**R3. Totais mudam durante o roteiro.** 9/5/2/1 vale só **antes do passo 1**: a entrada de 5 tira o Nível do baixo estoque, e o ajuste do passo 3 tira a Broca 5 mm dos negativos. No passo 5, confira que o Dashboard bate com a Análise naquele momento, sem números decorados.

**R4. Origem de cada evidência.** Cada print aponta o passo do roteiro, o teste ou a linha da UAT que o produziu.

**R5. Tempo.** Até 5 minutos. Se passar, encurte a fala; não pule a regra do saldo nem a Auditoria.

## Roteiro de 5 minutos

| # | Perfil | Passo | Esperado |
|---|---|---|---|
| 1 | Ronaldo (Operador) | Buscar "nível" → Detalhe → Registrar entrada de 5 | Nível com 2 un. e selo Baixo; depois, toast "Quantidade agora: 7 un." |
| 2 | Ronaldo | Registrar saída de 100 → Ajustar por contagem | A regra do saldo impede a saída; o ajuste é o caminho |
| 3 | Márcia (Admin) | Análise de estoque → Broca 5 mm → Detalhe → Ajustar para 0 | Broca 5 mm negativa (−1); depois, 0 |
| 4 | Márcia | Cadastrar "Trena 3 m" → Editar o mínimo → Auditoria | As duas ações aparecem na Auditoria |
| 5 | Márcia | Histórico com o que Ronaldo fez → Dashboard | Histórico com os passos 1 e 2; Dashboard coerente com a Análise |
| 6 | — | Swagger, mock do Bling e árvore FSD no VS Code | Telas reais, sem dados secretos |

## Passo a passo

**1. Slides (R1).** Monte a estrutura agora.

**2. Recriar a demonstração (R2).**

```json
docker compose -p blox-demo down -v
docker compose -p blox-demo up -d --build
```

**3. Mostrar os totais no começo (R3), se fizer parte da fala.**

```json
{ "antesDoPasso1": { "totalProdutosAtivos": 9, "produtosBaixoEstoque": 5, "produtosZerados": 2, "produtosNegativos": 1 } }
```

**4. Ensaiar cronometrando (R5).** Anote a data e o tempo real.

**5. Ligar as evidências (R4).**

```json
{ "slide": "Regra do saldo", "evidencia": "print do passo 2", "origem": "I3 passo 2 · UAT linha 'Saída maior que o saldo'" }
```

**6. Plano B.** Se o mock do Bling cair na apresentação, a mensagem de 503 é uma demonstração válida de tratamento de erro.

## Alternativa simples

Slides na ferramenta que o grupo já usa. Não grave vídeo no lugar da demonstração ao vivo, a não ser que o grupo combine como plano B.
