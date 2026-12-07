do# Sprint C — Portal como interface do Bling

Guias de execução da entrega de **8/12/2026**. Este diretório distribui o trabalho; não substitui o contrato em [`PLANO-V1-BLING.md`](../PLANO-V1-BLING.md) nem as decisões em [`DECISOES-PORTAL-BLING.md`](../DECISOES-PORTAL-BLING.md).

> Escrever o guia não conclui o exercício. A conclusão exige código, teste, validação e PR revisado.

## Comece por aqui

1. Alexandre conclui a [Task 0](Alexandre/00-base-comum.md), confere a `development` remota e compartilha o hash. A base inclui estes guias.
2. A partir desse hash, **B0, B1 e B3 podem começar em paralelo**. F0 e F1 também podem avançar; UAT e GANTT podem ser preparados antes. **Toda branch de implementação parte desse hash**; antes dele, só leitura, cenários e rascunhos.
3. Escolha sua pasta e leia “Posso começar quando” e “Posso concluir quando”. Dependência de conclusão não deve virar espera para começar.
4. Use o [Apêndice A do plano V1](../PLANO-V1-BLING.md#apêndice-a--contrato-da-api-do-portal-v1) como contrato único. As duas decisões de contrato de 28/11 estão resumidas em [Decisões de contrato](#decisões-de-contrato).
5. Depois do merge de B3, o back exige o banco v6 e não sobe contra o volume v5 do projeto `portal-blox`. Para o dia a dia, use um projeto v6 próprio (por exemplo, `docker compose -p blox-v6 up -d --build`) e não apague o volume v5.

## Pessoas

| Pessoa | Primeira entrega | Guias |
|---|---|---|
| Alexandre | Base comum, depois B3 | [Alexandre/](Alexandre/README.md) |
| Lesly | B0 e preparação de B1 | [Lesly/](Lesly/README.md) |
| João | F0: seed, API e rotas do mock | [Joao/](Joao/README.md) |
| ClauDiana | Preparar F2 com o contrato | [ClauDiana/](ClauDiana/README.md) |
| Tiago | F1 e GANTT | [Tiago/](Tiago/README.md) |
| Mauro | Preparar E2E, I1/I2 e slides | [Mauro/](Mauro/README.md) |

Os dois perfis de Mauro no Trello representam uma pessoa e, por isso, existe uma única pasta.

## Cobertura dos 11 cards

| Card | Membros no export | Responsabilidade nesta divisão |
|---|---|---|
| [#79 GANTT](https://trello.com/c/na1eWDbt) | Tiago, Lesly | [Tiago consolida](Tiago/79-gantt.md); Lesly informa os marcos do back. GANTT: [GANTT-SPRINT-C.md](../GANTT-SPRINT-C.md). |
| [#81 Dashboard](https://trello.com/c/AronT55t) | João, Tiago, ClauDiana, Mauro | [Integração](Joao/81-dashboard-integracao.md), [indicadores](ClauDiana/81-dashboard-indicadores.md), [reposição](Tiago/81-dashboard-reposicao.md) e [última movimentação/E2E](Mauro/81-dashboard-e2e.md). Só Dashboard, sem relatório separado. |
| [#83 UAT](https://trello.com/c/cAPwcdym) | Alexandre | [Alexandre prepara a planilha](Alexandre/I4-uat.md); cada autor executa e preenche seu fluxo. |
| [#86 React](https://trello.com/c/vM0DRmpa) | João, ClauDiana, Tiago | F0–F11 distribuídos nas três pastas; F12 é aceito no #81. |
| [#88 Testes](https://trello.com/c/KtlC51MT) | Mauro, Alexandre, Lesly | [Mauro prepara Playwright](Mauro/F0-playwright.md); cada autor testa seu exercício. |
| [#90 Aplicação finalizada](https://trello.com/c/wyEiRYnm) | **Sem membro no export** | O grupo confirmou [Mauro como coordenador de I1/I2](Mauro/I1-stack.md); cada autor corrige sua rota/tela. |
| [#92 Cobertura e padrão](https://trello.com/c/GW2VVzIy) | **Sem membro no export** | O grupo confirmou Lesly: [B0](Lesly/B0-configuracao-testes.md), Adapter em [B1/B4](Lesly/B1-cliente-bling.md) e [B10](Lesly/B10-cobertura-documentacao.md). |
| [#94 Slides V3](https://trello.com/c/WpLBLc6z) | Mauro | [Slides e roteiro I3](Mauro/I3-slides.md). |
| [#95 Documentação](https://trello.com/c/hzBUlyIr) | Mauro, João, ClauDiana | [Proxy e ambientes](Joao/95-proxy-ambientes.md), [fluxos por perfil](ClauDiana/95-fluxos-perfil.md) e [consolidação](Mauro/95-consolidacao.md). Documento de entrega: [ENTREGA-V1.md](../ENTREGA-V1.md). |
| [#96 Backend V1](https://trello.com/c/7rcS6lfn) | Lesly, Alexandre | B0–B10 nas pastas de ambos; Alexandre também libera a base comum. |
| [#97 Mudanças para o projeto V2](https://trello.com/c/7YB6ERXE) | Todo o grupo | Cada frente revisa a comparação abaixo. O subtítulo desta entrega é **“Mudanças desta entrega: Portal como interface do Bling”**. |

## Mapa de dependências e entregas antecipadas

| Entrega verificável | Teste mínimo | Quem pode avançar depois |
|---|---|---|
| Task 0 na `development` | Arquivos conferidos no hash remoto | Todos abrem branches; B0, B1 e B3 são independentes. |
| F0 leitura (PR menor) | `D2` encontra SKU `000402`, saldo 2 | ClauDiana em F2 e João em F3. |
| F0 demais rotas e funções de API (PRs por grupo de rotas) | Cada rota responde o contrato do Apêndice A, e a função correspondente está exportada | F5–F11, uma tela por rota pronta. |
| B9 registro (PR menor) | Escrita de usuário grava autor correto | Lesly conecta auditoria de produto em B5. |
| B6 saldo inicial | Balanço confirmado cria `SALDO_INICIAL` | Lesly fecha cadastro com saldo em B5. |
| B4 leitura | Busca por `nível`, `000402` e `D2` | B5, B7, B8 e integrações de produto. |
| B7 leitura de análise/Dashboard | Seed: 9 ativos, 5 baixos, 2 zerados, 1 negativo | Partes do Dashboard e análise no front. |

F0 e B9 são as exceções combinadas à regra de uma branch por exercício: podem usar PRs menores para liberar consumidores, mas mantêm um único aceite final por exercício.

O mock ampliado (`913e8d9`) e os recortes de Produtos/Estoques são trabalho entregue da trilha M. A projeção da imagem principal após gravar mídia continua pendente em B5.

## Decisões de contrato

Decididas em 28/11/2026 e registradas no plano V1. O texto completo está no apêndice; aqui fica o resumo.

| Tema | Regra | Implementa | Consome |
|---|---|---|---|
| [Resultado das escritas (A.1)](../PLANO-V1-BLING.md#a1-formato-de-erro) | O que foi feito responde **201 com `aviso`** (`PARCIAL`): cadastro cujo saldo inicial não foi lançado ou confirmado, e movimentação confirmada no Bling cujo histórico o Portal não gravou (`id: null`). O que não foi feito ou não se confirma responde com **erro**, os campos errados em `erros` e um identificador: `resultado` (`NAO_APLICADO` ou `INCERTO`) e os IDs conhecidos (`produtoId`, `sku`). `INCERTO` é só o tempo esgotado depois do envio (503) | Lesly em [B5](Lesly/B5-produtos-escrita.md) e Alexandre em [B6](Alexandre/B6-movimentacoes.md) | Tiago em [F5](Tiago/F5-saida-erros.md) e [F6](Tiago/F6-cadastrar-produto.md); Alexandre na [UAT](Alexandre/I4-uat.md) |
| [Desempate da análise (A.5)](../PLANO-V1-BLING.md#a5-análise-de-estoque) | Na mesma classe e na mesma proporção, ordenar pelo nome normalizado e depois pelo ID | Lesly em [B7](Lesly/B7-analise-dashboard.md) | ClauDiana em [F4](ClauDiana/F4-inicio.md), João em [F9](Joao/F9-analise.md) e o #81 |

## Regra comum de cada guia

Cada guia segue o mesmo formato:

1. **Cabeçalho:** card, responsável, contrato e quem recebe a entrega, seguido de um parágrafo sobre o que é o exercício.
2. **Posso começar quando** e **Posso concluir quando**.
3. **Como pedir ao agente:** começar a conversa, enunciado guiado, enunciado de um passo, dica, "travei" e correção. Só os exercícios de infraestrutura (🧱: B0, F0 e a configuração do Playwright) aceitam pedir a implementação.
4. **Arquivos:** o que criar, modificar, deletar, usar sem mudar e não mexer, com o caminho real.
5. **Regras** (R1, R2...): o que o código precisa obedecer.
6. **Passo a passo:** cada passo diz qual regra aplica e traz um exemplo do que conferir; onde costuma travar, diz o sintoma e a causa.
7. **Alternativa simples.**

Exemplos de código, respostas da API e comandos de terminal ficam em blocos com a tag `json`.

- **Contrato:** referencie o plano; não invente uma segunda versão de DTO.
- **Arquivos compartilhados:** as funções de API do front nascem em [F0](Joao/F0-dados-api-mock.md), exceto `listarAvisos`, `criarAviso` e `resolverAviso`, criadas por Tiago em [F8](Tiago/F8-avisos.md). As entidades do back nascem em [B3](Alexandre/B3-banco-v6.md). Quem precisar mudar esses arquivos combina com o dono antes.
- **KISS/DRY:** compartilhe regras realmente iguais; não crie abstração por semelhança de nome.
- **Padrões:** Adapter é aplicado no cliente Bling. Factory de dados de teste é opcional. Não criar Builder próprio.
- **Dependências:** Playwright, JUnit, Mockito e JaCoCo são obrigatórios no projeto e não precisam de autorização. Qualquer outra biblioteca exige explicar o problema e a alternativa com o que já existe e ter aprovação explícita da pessoa responsável pela tarefa.
- **Testes E2E:** siga a [regra de isolamento](Mauro/F0-playwright.md#estado-isolado-por-cenário). Não altere de forma irreversível dados do seed, restaure o que mudar e inative o que criar.
- **Escritas remotas:** diferencie `NAO_APLICADO`, `PARCIAL` e `INCERTO`; nunca recomende reenvio cego.
- **Evidência:** resultado esperado não é resultado obtido. Não invente prints, percentuais, hashes, testes ou UAT.
- **Front:** os guias orientam; não entregam a solução inteira. Respeite FSD, CSS Modules, tokens e acessibilidade.

## #97 — Mudanças desta entrega: Portal como interface do Bling

Esta tabela é revisada por cada frente, mas não bloqueia o início do código.

| Antes | Nesta entrega | Card | Aceite |
|---|---|---|---|
| Portal guardava produto e saldo próprios | Bling é a fonte do catálogo e do saldo do depósito padrão | #96 | Busca/detalhe refletem o mock do Bling. |
| Havia conciliação, importação e divergências | Essas telas e o conceito de origem saem | #86 | Menu limpo; rota antiga cai em página não encontrada. |
| Histórico dependia do cadastro local | Histórico guarda cópia de ID, SKU e nome | #96 | Produto inativo continua legível no histórico. |
| Não havia auditoria completa | Escritas relevantes registram autor, alvo e detalhe | #96/#86 | Filtro e frase legível na tela de Auditoria. |
| Dashboard tratava saldo não negativo | Negativo, zerado e baixo são classes distintas | #81 | Seed mostra 9/5/2/1 sem dupla contagem. |
| Testes não cobriam o stack V1 | Unitários, E2E e UAT acompanham cada fluxo | #88/#83/#90 | Suítes e evidências reais no ambiente indicado. |

## Datas de coordenação

- **4/12/2026:** congelamento previsto de funcionalidades; depois, integração, correção e testes.
- **8/12/2026:** entrega.

São datas-alvo do grupo, não promessa de capacidade individual. O fim de semana é reserva. Se houver corte acordado, retire primeiro o agrupamento opcional por fornecedor; não corte auditoria ou testes em silêncio.
