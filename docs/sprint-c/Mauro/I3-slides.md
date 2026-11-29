# I3 / #94 — Roteiro da demonstração e slides V3

**Cards:** #94 · **Responsável:** Mauro  
**Contrato:** [I3](../../PLANO-V1-BLING.md#exercício-i3--roteiro-da-demonstração)  
**Recebe de:** [I2](I2-integracao.md) (rotas integradas), [#97 no índice](../README.md#97--mudanças-desta-entrega-portal-como-interface-do-bling) e [GANTT de Tiago](../Tiago/79-gantt.md)  
**Entrega para:** o grupo, na apresentação de 8/12

## Posso começar quando

Os slides começam agora, em paralelo. O ensaio do roteiro espera I2 e um projeto de demonstração com seed limpo ([I1](I1-stack.md)).

## Posso concluir quando

O roteiro roda inteiro em 5 minutos a partir de um projeto de demonstração com seed limpo, e os slides mostram só resultados reais.

## Slides: o que pode ser feito antes

- Estrutura e narrativa: problema, “Portal como interface do Bling”, arquitetura (diagrama 1.1 do plano), a tabela “antes / nesta entrega” de #97.
- Espaços reservados para prints, percentual de cobertura e resultado da UAT, **vazios** até existirem.
- Não simule print, porcentagem ou resultado de teste.

## Roteiro de 5 minutos

Antes de cada ensaio: `docker compose -p blox-demo down -v` e `up -d --build`, como em [I1](I1-stack.md). O roteiro **altera** o seed; ensaiar duas vezes seguidas sem recriar dá números diferentes.

| # | Perfil | Passo | Esperado |
|---|---|---|---|
| 1 | Ronaldo (Operador) | Buscar “nível” → Detalhe → Registrar entrada de 5 | Nível de Alumínio com 2 un. e selo Baixo; depois, toast “Quantidade agora: 7 un.” |
| 2 | Ronaldo | Registrar saída de 100 → Ajustar por contagem | Regra do saldo impede a saída; o ajuste é o caminho |
| 3 | Márcia (Admin) | Análise de estoque → Broca 5 mm → Detalhe → Ajustar por contagem para 0 | Broca 5 mm negativa (−1); depois do ajuste, 0 |
| 4 | Márcia | Cadastrar “Trena 3 m” → Editar o mínimo → Auditoria | As duas ações aparecem na Auditoria |
| 5 | Márcia | Histórico com o que Ronaldo fez → Dashboard | Histórico com as ações do passo 1–2 |
| 6 | — | Swagger, mock do Bling e árvore FSD no VS Code | Telas reais, sem dados secretos |

## Faça e confira

1. **Faça:** cronometre um ensaio completo a partir do seed limpo.
   **Confira:** até 5 minutos. Se passar, encurte a fala, não pule a regra do saldo nem a Auditoria.
2. **Faça:** para cada slide com resultado, anote de onde ele veio: qual passo do roteiro, qual teste ou qual linha da UAT.
   **Confira:** cada print aponta para o fluxo que o produziu; nenhum número foi digitado à mão.
3. **Faça:** os totais 9/5/2/1 valem só **antes do passo 1**: a entrada de 5 já tira o Nível do baixo estoque, e o ajuste do passo 3 tira a Broca 5 mm dos negativos. Se for mostrá-los, mostre no começo. No passo 5, confira que o Dashboard bate com a Análise naquele momento, sem números decorados.
4. **Faça:** tenha um plano B: se o Bling mock cair, mostrar a mensagem de 503 é uma demonstração válida de tratamento de erro.

## Teste

O ensaio cronometrado, registrado com data. A [UAT](../Alexandre/I4-uat.md) tem uma linha por passo deste roteiro.

## Alternativa simples

Slides na ferramenta que o grupo já usa. Não grave vídeo como substituto da demonstração ao vivo, a não ser que o grupo combine como plano B.
