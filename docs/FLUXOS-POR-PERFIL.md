# #95 — Fluxos por perfil

**Responsável:** ClauDiana · **Entrega para:** Mauro (consolidação) e grupo
**Fontes:** [Contrato V1](./PLANO-V1-BLING.md), [router do front](../frontend/src/app/router/router.jsx), [I3](./sprint-c/Mauro/I3-slides.md) e [UAT](./sprint-c/Alexandre/I4-uat.md).

Este documento descreve os resultados esperados; não afirma que os fluxos foram executados. As telas novas são objetivos dos exercícios correspondentes e só devem ser marcadas como verificadas depois da integração e da UAT.

## Perfis

| Perfil | Usuários do seed | Acesso |
|---|---|---|
| Operador | Ronaldo, Valdir | Início, busca, detalhe, entrada, saída, ajuste, aviso de falta e Meu perfil. |
| Administrador | Márcia, Carlos | Acesso do Operador; Histórico, Usuários, Dashboard e Configurações; e, após integração, cadastro/edição/inativação, Análise, Auditoria e resolução de avisos. |

O mapa efetivo de rotas é o [`router.jsx`](../frontend/src/app/router/router.jsx). O documento não substitui o contrato: status e mensagens de erro seguem o Apêndice A.

## Mensagens de erro do contrato (A.1)

| Status | Mensagem |
|---|---|
| 400 | `Confira os campos destacados.` |
| 404 | `Produto não encontrado.` ou a mensagem do recurso da rota. |
| 409 | `Já existe um produto com o código 000402.` (exemplo de código duplicado). |
| 422 | Mensagem da regra de negócio; para saída maior que o saldo, ver fluxo 3. |
| 429 | `O Bling atingiu o limite de requisições. Tente de novo em alguns segundos.` |
| 502 | `A integração com o Bling não está configurada corretamente.` |
| 503 `NAO_APLICADO` | `Não foi possível falar com o Bling. Tente de novo.` |
| 503 `INCERTO` | `O Bling não confirmou o lançamento. Confira a quantidade antes de registrar de novo.` A resposta inclui `resultado` e os identificadores conhecidos. |

## Como registrar a evidência

Cada fluxo tem **Verificado em** e **Evidência (linha UAT)** em branco. Preencha-os somente após execução real; use a linha correspondente da planilha de UAT. Não copie o resultado esperado para resultado obtido e não registre prints que não existam.

## Fluxos do Operador

### 1. Buscar sem acento e por localização

**Passos:** Entrar como Ronaldo; buscar `nivel` e depois um termo que apareça na localização `D2`; abrir o resultado do Nível.
**Esperado:** A busca considera nome, SKU e localização, sem diferenciar acentos ou caixa (A.4).
**Regra que pode impedir:** Se não houver correspondência, a busca não retorna o produto. Não atribuir ao contrato uma mensagem específica de interface.
**Tela final:** Resultados da busca ou detalhe do produto.
**Verificado em:**
**Evidência (linha UAT):**

### 2. Registrar entrada

**Passos:** Abrir o Nível, registrar entrada de 5 unidades e confirmar.
**Esperado:** A entrada é registrada; no cenário do I3, o saldo passa de 2 para 7 unidades.
**Regra que pode impedir:** Quantidade inválida é erro 400; o campo deve ser inteiro maior que zero (A.1, A.6).
**Tela final:** Detalhe do produto com o saldo atualizado.
**Verificado em:**
**Evidência (linha UAT):**

### 3. Registrar saída por Avaria

**Passos:** Abrir o Nível; registrar saída de 1 unidade com motivo `Avaria`; confirmar.
**Esperado:** A saída e o motivo ficam registrados; o saldo é atualizado.
**Regra que pode impedir:** Saída maior que o saldo recebe 422: `Não dá para tirar {qtd} un.: a quantidade atual é {saldo} un.` (A.1, A.6).
**Tela final:** Detalhe do produto.
**Verificado em:**
**Evidência (linha UAT):**

### 4. Registrar saída por Outro

**Passos:** Abrir o Nível; registrar saída com motivo `Outro`, preencher a observação e confirmar.
**Esperado:** A saída e sua observação ficam registradas.
**Regra que pode impedir:** `Outro` exige observação de até 255 caracteres; campos inválidos recebem 400 (`Confira os campos destacados.`) com o campo correspondente em `erros` (A.1, A.6).
**Tela final:** Detalhe do produto.
**Verificado em:**
**Evidência (linha UAT):**

### 5. Ajustar por contagem com justificativa

**Passos:** Abrir um produto; informar a quantidade contada e uma justificativa; confirmar.
**Esperado:** O saldo passa a refletir a contagem e o ajuste é registrado.
**Regra que pode impedir:** A quantidade do ajuste deve ser maior ou igual a zero; a observação exige pelo menos 10 caracteres. Campos inválidos recebem 400 (`Confira os campos destacados.`) (A.1, A.6).
**Tela final:** Detalhe do produto.
**Verificado em:**
**Evidência (linha UAT):**

### 6. Avisar falta

**Passos:** Abrir o fluxo de aviso de falta, selecionar um produto e confirmar.
**Esperado:** O aviso é criado para o produto do Bling e conserva código e nome (A.7).
**Regra que pode impedir:** Produto inexistente recebe 404 (`Produto não encontrado.`); produto inativo recebe 422 com a mensagem da regra (A.1, A.7).
**Tela final:** Fluxo de avisos de falta.
**Verificado em:**
**Evidência (linha UAT):**

## Fluxos do Administrador

### 7. Consultar o Histórico do Operador

**Passos:** Entrar como Márcia; abrir Histórico; filtrar movimentações feitas por Ronaldo.
**Esperado:** Movimentações são exibidas da mais recente para a mais antiga, com a cópia do produto registrada na operação (A.6).
**Regra que pode impedir:** Filtros inválidos recebem 400 (`Confira os campos destacados.`) (A.1, A.6).
**Tela final:** Histórico filtrado.
**Verificado em:**
**Evidência (linha UAT):**

### 8. Análise → Detalhe → Ajuste

**Passos:** Abrir a Análise de estoque; selecionar um produto; abrir o detalhe e ajustar a contagem.
**Esperado:** A Análise usa as classes e a ordem do contrato; após o ajuste, o item passa a refletir o saldo e a classificação atualizados (A.5, A.6).
**Regra que pode impedir:** Ajuste negativo ou justificativa inválida recebe 400 (A.1, A.6).
**Tela final:** Detalhe do produto; a Análise pode ser consultada novamente.
**Verificado em:**
**Evidência (linha UAT):**

### 9. Cadastrar produto com saldo inicial parcialmente confirmado

**Passos:** Cadastrar um SKU exclusivo com quantidade inicial maior que zero; aguardar a resposta; abrir o produto.
**Esperado:** Se o produto foi criado, mas o saldo inicial não foi lançado ou confirmado, a API responde 201 com `aviso`. Abrir o detalhe e não repetir o cadastro (A.1, A.4).
**Regra que pode impedir:** Código duplicado recebe 409 (`Já existe um produto com o código 000402.` como mensagem de exemplo). Em cota excedida, recebe 429 com a mensagem da tabela e `NAO_APLICADO`. Timeout depois do envio pode ser `INCERTO` (503 com identificadores); consultar o estado antes de qualquer nova escrita (A.1).
**Tela final:** Detalhe do produto criado, com o aviso quando aplicável.
**Verificado em:**
**Evidência (linha UAT):**

### 10. Editar produto

**Passos:** Abrir o detalhe; alterar, por exemplo, o estoque mínimo; salvar.
**Esperado:** A API responde com o produto atualizado e a interface exibe essa resposta (A.4).
**Regra que pode impedir:** Campos inválidos recebem 400 (`Confira os campos destacados.`); código duplicado, 409 (mensagem da tabela); produto inativo, 422 com a mensagem da regra (A.1, A.4).
**Tela final:** Detalhe atualizado.
**Verificado em:**
**Evidência (linha UAT):**

### 11. Inativar produto

**Passos:** Abrir o detalhe de um produto ativo; escolher Inativar e confirmar.
**Esperado:** A inativação confirmada responde 204; o produto deixa de aparecer na busca de ativos. O detalhe por ID ainda pode ser consultado (A.4).
**Regra que pode impedir:** Produto inexistente recebe 404 (`Produto não encontrado.`); já inativo, 422 com a mensagem da regra (A.1, A.4).
**Tela final:** Início ou busca, sem o produto na lista de ativos.
**Verificado em:**
**Evidência (linha UAT):**

### 12. Resolver aviso de falta

**Passos:** Abrir os avisos abertos; escolher um aviso e acionar Resolver.
**Esperado:** A solicitação usa `PATCH /avisos-falta/{id}/resolver` (A.7). Confirmar a mensagem e o estado visual na UAT, sem presumir texto ou resposta não especificados no contrato.
**Regra que pode impedir:** A API valida o produto associado; inexistente recebe 404 (`Produto não encontrado.`) e inativo, 422 com a mensagem da regra (A.1, A.7).
**Tela final:** Lista de avisos após a resolução.
**Verificado em:**
**Evidência (linha UAT):**

### 13. Consultar Auditoria com filtro

**Passos:** Abrir Auditoria; filtrar por usuário, ação e/ou período.
**Esperado:** Eventos aparecem do mais recente para o mais antigo, com autor, ação, alvo e detalhe (A.11).
**Regra que pode impedir:** Filtros inválidos recebem 400 (`Confira os campos destacados.`) com os erros correspondentes; as datas `de` e `ate` são inclusivas (A.1, A.11).
**Tela final:** Auditoria filtrada.
**Verificado em:**
**Evidência (linha UAT):**

### 14. Consultar Dashboard

**Passos:** Abrir Dashboard e conferir os indicadores com a resposta de `GET /dashboard/resumo`.
**Esperado:** Os totais vêm prontos da API. Zerados e negativos são categorias separadas; no seed, 2 zerados e 1 negativo (A.5, A.10).
**Regra que pode impedir:** Se a API falhar, registrar a resposta observada na UAT; não substituir totais por cálculos locais.
**Tela final:** Dashboard.
**Verificado em:**
**Evidência (linha UAT):**

### 15. Tentar desativar o último Administrador

**Passos:** Em Usuários, tentar desativar o único Administrador restante.
**Esperado:** A operação é recusada; o último Administrador não é removido (A.1, A.9).
**Regra que pode impedir:** Regra de negócio recebe 422. Usar a mensagem retornada pela API; o contrato não fixa uma frase específica para este caso.
**Tela final:** Usuários, sem alteração no Administrador.
**Verificado em:**
**Evidência (linha UAT):**

### 16. Consultar e alterar Configurações

**Passos:** Abrir Configurações; consultar o mínimo global e a opção de exibir fotos; alterar e salvar uma configuração.
**Esperado:** A leitura usa `GET /configuracoes`; a gravação envia `estoqueMinimoGlobal` e `exibirFotos` por `PUT` (A.8).
**Regra que pode impedir:** Campos inválidos recebem 400 (`Confira os campos destacados.`); a escrita exige `X-Usuario-Id` (A.1, A.2, A.8).
**Tela final:** Configurações com os valores retornados pela API.
**Verificado em:**
**Evidência (linha UAT):**

## Acesso e falhas de integração

### 17. Operador tenta abrir rota administrativa

**Passos:** Entrar como Ronaldo e acessar diretamente uma rota protegida por `ExigeAdmin`.
**Esperado:** A rota é bloqueada e a página de acesso negado é exibida.
**Regra que pode impedir:** Perfil sem permissão administrativa; controle aplicado por `ExigeAdmin` no router.
**Tela final:** Acesso negado.
**Verificado em:**
**Evidência (linha UAT):**

### Regras de escrita em caso de falha do Bling

- **429:** a cota foi excedida; a operação não foi aplicada (`NAO_APLICADO`). A mensagem de A.1 orienta aguardar alguns segundos antes de tentar novamente.
- **503 `NAO_APLICADO`:** a operação não foi aplicada; usar a mensagem e os identificadores devolvidos pela API.
- **503 `INCERTO`:** o pedido foi enviado, mas não houve confirmação. Consultar o estado no Bling antes de decidir o próximo passo; não repetir a escrita às cegas.
- **201 com `aviso` / `PARCIAL`:** a operação principal foi confirmada, mas uma etapa posterior falhou. Não repetir a operação principal.

Essas regras seguem [A.1](./PLANO-V1-BLING.md#a1-formato-de-erro). Resultado esperado não é resultado obtido.

## Entrega e UAT

Compartilhar este documento com [Mauro, responsável pela consolidação](./sprint-c/Mauro/95-consolidacao.md). Depois que Alexandre publicar a planilha, cada responsável executa seus fluxos e preenche a linha de UAT correspondente. As evidências permanecem vazias até essa execução; não são produzidas nem presumidas por este documento.
