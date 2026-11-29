# Portal Óttimos como interface do Bling — Decisões

Atualizado em 28/11/2026. O plano de execução, com os exercícios e o contrato, está em [`PLANO-V1-BLING.md`](PLANO-V1-BLING.md).

## Resumo

O Portal deixa de ter estoque próprio. O Bling passa a ser a única fonte do cadastro e do saldo, e o Portal vira uma interface que age direto nele pela API v3. Os fluxos de tela continuam os mesmos.

A conciliação deixa de existir, porque não há mais dois números para comparar. Somem as telas de divergência, importação e sincronização, e o mesmo dado deixa de existir em dois lugares.

O que fica nosso é o que o Bling não sabe: quem fez cada operação, por que fez e se o número faz sentido. Esse é o diferencial do produto: histórico, auditoria e análise de estoque. Em uma frase: o Bling guarda o número, e o Portal guarda a história.

O Portal registra entradas, saídas e ajustes por contagem. No cadastro com quantidade inicial positiva também lança um balanço, registrado como saldo inicial. As vendas acontecem no Bling e afetam o mesmo saldo; não aparecem no histórico do Portal.

## Escopo desta entrega

A V1 integra Portal, back e mock do Bling (`mock-bling-api`) para produtos simples movimentados em unidades inteiras. Os contratos versionados cobrem as operações usadas; a troca pelo serviço real exige OAuth2, controle de cota e homologação das hipóteses do mock, inclusive saldos fracionários e reservas.

Segurança, OAuth2 do Bling real, funcionamento sem conexão e a recuperação automática de operações incertas ficam para depois da V1. Distinguir recusa, cadastro parcial e resultado incerto, e orientar a conferência sem reenvio, já vale na V1.

Entrega em **8/12/2026**. Código e teste andam juntos: cada exercício do plano termina com o teste do que fez.

| Entregável da Sprint 2 | O que este plano entrega |
| --- | --- |
| Site em React e API finalizados (V1) | Todos os fluxos da v1 funcionando de ponta a ponta contra o mock do Bling. |
| Requisitos de UI, UX e acessibilidade | As telas atuais mantidas; as novas seguem os mesmos componentes e tokens. |
| Testes automatizados (unit + E2E) | JUnit e Mockito em cada exercício do back; Playwright em cada exercício do front. |
| Cobertura de 50% (JaCoCo) | Relatório do JaCoCo no build do back, com a regra de 50%. |
| Planilha de testes (UAT) | Cenários do núcleo do sistema, executados contra o mock, com evidências (exercício I4). |
| Documentação e GitHub atualizados | Este documento, o plano V1 e os READMEs. |
| Apresentação, GANTT e relatório | Fora deste documento; o GANTT pode seguir o cronograma do plano (seção 2.4). |

## Decisões tomadas

| Tema | Decisão |
| --- | --- |
| Fonte do saldo e do cadastro | O Bling (na V1, o mock), sempre. |
| Operações de produto | Todas as da v1, feitas no Bling pelo Portal: cadastrar, editar, inativar, entrada, saída e ajuste por contagem. |
| Movimentos que o Portal origina | Entrada, saída, ajuste por contagem e saldo inicial. Vendas são 100% Bling. |
| Motivos de saída | Só **Avaria** e **Outro**. "Outro" exige descrição. |
| Localização | Uma só, em texto, igual ao campo `estoque.localizacao` do Bling. |
| Depósito | O depósito marcado como padrão na conta do Bling (`padrao: true` em `GET /depositos`). |
| Saldo exibido e usado nas regras | O saldo **físico** desse depósito (`saldoFisicoTotal`). |
| Mínimo de estoque | Zero ou ausente herda o mínimo global. Zero no produto não desliga o alerta. |
| Busca e foto | Buscar por nome, SKU ou localização, sem distinguir acentos ou caixa. A URL da foto é editável e deve sobreviver à releitura do detalhe. |
| Antes e depois | Nas movimentações, registrar o saldo lido no depósito padrão e o saldo calculado. A leitura e o lançamento não são atômicos frente a vendas externas. |
| Falha de escrita | Distinguir recusa confirmada, cadastro parcialmente concluído e resultado desconhecido. O que foi feito responde 201 com aviso (cadastro sem saldo inicial; lançamento confirmado no Bling sem histórico gravado no Portal); o que não foi feito ou não se confirma responde com erro, os campos errados e um identificador (`resultado` e os IDs conhecidos). Não oferecer reenvio quando o Bling pode já ter aplicado a escrita. |
| Autenticação com o Bling | O token fixo do mock, em variável de ambiente do back. O OAuth2 do Bling real fica para depois. |
| Autor das ações | Autoria declarada, não autenticada. Nas escritas auditadas, exigir `X-Usuario-Id`; em movimentações e criação de aviso, exigir `usuarioId` no corpo e rejeitar divergência com o cabeçalho (400). Resolver aviso não registra o resolvedor. |
| Diferenciais | Histórico, auditoria e análise de estoque, feitos com os dados que o Bling devolve. |
| Ferramentas de teste | JUnit, Mockito e JaCoCo no back; Playwright no E2E. Escritos dentro de cada exercício, não em uma fase separada. |
| Mock do Bling | Concluído em 28/11: Produtos, Depósitos e Estoques, conferidos contra a especificação oficial. O padrão de `filtroSaldoEstoque` é só saldo positivo, e o back consulta os três valores (Apêndice B do plano). |
| Ordem do trabalho | Contrato fechado primeiro (Apêndice A do plano); mock do Bling, back e front em paralelo depois. |
| Sai do projeto | Divergências, Resolver divergência, Importar produtos e Integração com o Bling como sincronização, além do conceito de origem da movimentação e das tabelas de produto, categoria e fornecedor. |

## O que a API do Bling oferece

A API v3 cobre todos os nossos fluxos, mas o estoque fica na tag Estoques, não em Produtos. A API não tem rota para listar o histórico de lançamentos de estoque. Tudo abaixo foi conferido na [especificação OpenAPI oficial](https://developer.bling.com.br/build/assets/openapi-Dfpp2fup.json), a mesma registrada em `tests/contract/bling-produtos`.

| Nosso fluxo | Operação no Bling | Observação |
| --- | --- | --- |
| Entrada | `POST /estoques` com `operacao: "E"` | Obrigatórios: `produto.id`, `deposito.id`, `operacao`, `quantidade`. Responde 201 com o id do lançamento. |
| Saída por avaria | `POST /estoques` com `operacao: "S"` | O motivo e o autor só cabem em `observacoes`, em texto livre. |
| Ajuste por contagem | `POST /estoques` com `operacao: "B"` (balanço) | Valor absoluto: define o saldo em vez de somar. |
| Saldo | `GET /estoques/saldos/{idDeposito}?idsProdutos[]=` | Devolve `saldoFisicoTotal` e `saldoVirtualTotal` por produto. |
| Busca e catálogo | `GET /produtos` | Filtros por nome, códigos, situação (`criterio`) e tipo. Páginas de até 100 itens. |
| Mínimo e localização | Campo `estoque` do produto | `minimo` e `localizacao` (texto único). |
| Cadastrar, editar, inativar | `POST /produtos`, `PATCH /produtos/{id}`, `PATCH /produtos/{id}/situacoes` | Já simulados no mock. |
| Depósito padrão | `GET /depositos` | Campo `padrao`. |
| Autenticação | OAuth2 com código de autorização | No Bling real: `/oauth/authorize` e `/oauth/token`. Na V1, o mock aceita um token fixo em `Authorization: Bearer`. |

Consequências:

- **O mock já cobre Produtos, Depósitos e Estoques.** A geração da imagem principal a partir da mídia gravada ainda precisa de ajuste e teste para B5.
- **O registro de autoria é nosso.** No Bling, todo lançamento aparece feito pela mesma integração.
- **O Dashboard só conhece o histórico do Portal.** Para produtos sem saldo, exibe a última movimentação registrada no Portal ou “Sem data registrada”; não estima há quanto tempo o estoque está zerado.
- **Limite de requisições:** 3 por segundo e 120 mil por dia, segundo a documentação do mock. O mock simula o erro 429 quando configurado.
- **Troca para o Bling real:** URL base `https://api.bling.com.br/Api/v3` (a do mock é `http://<host>:3002/Api/v3`) e o fluxo OAuth2 no lugar do token fixo.

## Nosso banco

O v6 parte de um volume novo de demonstração, sem migrar nem apagar volumes v5. O esquema completo está no Apêndice D do plano.

| Fica ou entra | O que guarda |
| --- | --- |
| `usuarios`, `perfis_acesso` | Acessos ao Portal. Sem mudança; o login atual continua. |
| `configuracoes` | Exibir fotos e o mínimo global. O Bling não tem esses campos. |
| `avisos_falta` | Avisos de produto em falta, com o nome e o código do produto no momento. |
| `movimentacoes_estoque` | Quem, quando, o quê, por quê, o saldo antes e depois e o id do lançamento no Bling, com o nome e o código do produto no momento. |
| `auditoria` (nova) | Cadastro, edição e inativação de produto, ações sobre usuários e mudanças de configuração. |

| Sai | Por quê |
| --- | --- |
| `produtos`, `produto_localizacoes` | O cadastro, o saldo, o mínimo e a localização vêm do Bling. |
| `categorias`, `fornecedores` | O Bling tem as duas. |

A tabela `campanhas` continua no esquema, sem uso na V1.

## Pontos em aberto

- [x] **Mock do Bling:** a trilha M foi feita pelo agente em 28/11. Vale o Alexandre revisar, porque o pacote é dele.

## Depois da V1

- **Segurança:** autenticação na API do Portal (JWT) e senhas com hash. Com o Bling real, deixa de ser opcional, porque a API alteraria o estoque real da loja.
- **Bling real:** OAuth2 com renovação de token, credenciais guardadas de forma protegida e limite de requisições respeitado no back.
- **Funcionamento sem conexão:** fila de diferenças (+3, −1) enviada na reconexão, com o ajuste por contagem bloqueado durante a queda.
- **Cópias do catálogo:** antes de cada operação destrutiva e periódicas, para desfazer, para ler sem conexão e para detectar mudanças feitas fora do Portal.
- **Integridade:** recuperação automática de operações com resultado incerto (conciliação com o Bling e retentativa idempotente). Na V1, o Portal só distingue os casos e orienta a conferência (Apêndice A.1 do plano).
- **Reposição por fornecedor no Dashboard:** opcional na V1. O detalhe já traz `fornecedor.contato`; o agrupamento usa o ID desse contato, não o ID do vínculo produto–fornecedor.
- **Campanhas:** banco de imagens e textos para banners de incentivo aos funcionários.
- **Estado da conexão:** tela para conectar e reconectar a conta do Bling.

## Fontes

- [Especificação OpenAPI da API v3 do Bling](https://developer.bling.com.br/build/assets/openapi-Dfpp2fup.json), lida em 28/11/2026.
- [`docs/mock-bling-api.md`](mock-bling-api.md) e [`mock-bling-api/README.md`](../mock-bling-api/README.md).
