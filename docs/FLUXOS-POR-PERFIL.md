# #95 — Fluxos por perfil

**Card:** #95 · **Responsável:** ClauDiana
**Fontes:** Apêndice A do PLANO-V1-BLING.md, roteiro I3 (Mauro), router.jsx (frontend), UAT (Alexandre)
**Entrega para:** Mauro (consolidação) e grupo

Documento que descreve, passo a passo, o que cada perfil (Operador e Administrador) faz no Portal, a regra que pode impedir cada passo e onde ele termina. Serve para a banca e para quem for testar.

## Posso começar quando

Agora, a partir do contrato e das telas que já existem. Cada fluxo só ganha "verificado em" depois de executado.

## Posso concluir quando

Cada perfil tem seus fluxos descritos, com regra, mensagem e tela final; as linhas de evidência ficam vazias até alguém executar a UAT; Mauro recebeu o documento.

## Perfis (R1)

| Perfil | Pessoas | Pode |
|---|---|---|
| **Operador** | Ronaldo, Valdir | Início, buscar, ver Detalhe, registrar entrada, saída e ajuste, avisar falta, Meu perfil |
| **Administrador** | Márcia, Carlos | Tudo do Operador, mais Histórico, Dashboard, Usuários e Configurações, e as telas novas: cadastrar, editar e inativar produto, Análise, Auditoria e resolver aviso |

> **Nota:** Conferido contra `frontend/src/app/router/router.jsx` em 28/11/2026. Se o código mudar, esta tabela vence.

## Regras do Contrato (Apêndice A)

- **A.1 - Formato de erro:** 422 (regra de negócio), 429 (cota excedida), 503 (Bling não respondeu), 502 (token inválido/erro inesperado), INCERTO (pedido enviado, sem confirmação)
- **A.6 - Movimentações:** Ordem no back é `valida campos → confere usuário ativo → busca produto no Bling → lê saldo físico → na saída, recusa qtd maior que saldo (422) → lança no Bling → grava movimentação`
- **Resultado incerto (INCERTO):** 503 com `sku` — front trata como `INCERTO`, não oferece reenvio de escrita que pode ter sido aplicada

## Fluxos por Perfil (R2, R3, R5)

Cada fluxo segue o modelo:

- **passos:** lista sequencial de ações
- **resultado esperado:** o que deve aparecer no front (toast, tela, estado de saldo)
- **regraQuePodeImpedir:** regra do contrato que pode bloquear o passo (códigos 422/429/503, regra de saldo, etc.)
- **telaFinal:** estado final da tela após o fluxo
- **verificado em:** **vazio** — fica para quem executar a UAT preencher
- **evidência:** **vazio** — aponta para linha da planilha UAT de Alexandre (I4-uat.md)

---

### Fluxos do Operador

#### 1. Operador — Buscar por localização

**Passos:**
1. Acessar Início
2. Digitar termo de busca (sem acento) → aplicar filtro por localização
3. Selecionar produto nos resultados

**Resultado Esperado:**
- Lista filtrada mostrando apenas produtos da localização informada
- Campo de busca mantém o termo digitado

**Regra Que Pode Impedir:**
- Se o produto tiver acento no nome/localização e o usuário digitar sem acento, pode não aparecer; o contrato prevê busca normalizando acentos

**Tela Final:**
- Página Início / Resultados da Busca

**Verificado em:**

**Evidência:**

---

#### 2. Operador — Registrar entrada

**Passos:**
1. Acessar Início ou Buscar produto
2. Ir ao Detalhe do produto
3. Clicar em "Registrar entrada"
4. Informar quantidade e confirmar

**Resultado Esperado:**
- Toast com quantidade atualizada
- Campo Qtd no Detalhe atualiza com novo saldo
- Pendência: confirmar se o histórico registra a entrada de operação de entrada e sob que condições (backend/backend de teste).

**Regra Que Pode Impedir:**
- Entrada com quantidade inválida (negativa ou zero): verificar regra exata no contrato A.6. Não se deve assumir recusa automática com 422 sem confirmação específica para operação de entrada.

**Tela Final:**
- Detalhe do produto

**Verificado em:**

**Evidência:**

---

#### 3. Operador — Registrar saída com motivo Avaria

**Passos:**
1. Acessar Detalhe do produto
2. Clicar em "Registrar saída"
3. Selecionar motivo "Avaria"
4. Informar quantidade e confirmar

**Resultado Esperado:**
- Toast com quantidade removida
- Campo Qtd no Detalhe atualiza com novo saldo
- Se a saída for maior que o saldo disponível, botão é bloqueado (422)

**Regra Que Pode Impedir:**
- Saída maior que o saldo: back responde **422** "Não dá para tirar {qtd} un.: a quantidade atual é {saldo} un." (A.6)
- Se o pedido chegar ao back, a quantidade é descontada e não há segundo lançamento

**Tela Final:**
- Detalhe do produto

**Verificado em:**

**Evidência:**

---

#### 4. Operador — Registrar saída com motivo Outro

**Passos:**
1. Acessar Detalhe do produto
2. Clicar em "Registrar saída"
3. Selecionar motivo "Outro"
4. Informar quantidade e confirmar

**Resultado Esperado:**
- Resultado da operação ainda não confirmado na aplicação.
- **Pendência:** verificar se o backend grava o código "Outro" e se a interface exibe um toast de confirmação.

**Regra Que Pode Impedir:**
- Saída maior que o saldo: mesma regra do fluxo 3 (422)
- Aceitação de "Outro" sem descrição: não encontrada no contrato/aplicação; pendência de confirmação.

**Tela Final:**
- Detalhe do produto

**Verificado em:**

**Evidência:**

---

#### 5. Operador — Ajustar por contagem com justificativa

**Passos:**
1. Acessar Detalhe do produto
2. Clicar em "Ajustar contagem"
3. Informar nova quantidade e justificativa
4. Confirmar

**Resultado Esperado:**
- O comportamento da interface ao realizar ajuste ainda não foi verificado na aplicação.
- Pendência: confirmar se o campo "Quantidade" é atualizado e se há registro de toast/aviso ao usuário.

**Regra Que Pode Impedir:**
- Pendência: confirmar na aplicação se o ajuste que resulta em estoque negativo é bloqueado ou não na interface, e se o retorno ao usuário inclui mensagem ou toast.

**Tela Final:**
- Detalhe do produto

**Verificado em:**

**Evidência:**

---

#### 6. Operador — Avisar falta

**Passos:**
1. Acessar tela de "Avisar falta" (ou Dashboard → Avisos)
2. Selecionar produto
3. Confirmar criação do aviso

**Resultado Esperado:**
- Aviso criado e aparecendo na tela de "Avisos de falta"
- Campo do aviso contém código e nome do produto

**Regra Que Pode Impedir:**
- Produto inexistente no Bling: back responde 404 ou 422 (inativo) — **esses códigos vêm do contrato A.6 para operações de movimentação, mas devem ser confirmados especificamente para a operação "avisar falta".**
- Aviso já aberto para o mesmo produto: **comportamento não definido** no contrato; registro como pendência de confirmação.

**Tela Final:**
- Tela de Avisos de falta

**Verificado em:**

**Evidência:**

---

### Fluxos do Administrador

#### 7. Administrador — Acessar Histórico

**Passos:**
1. Logar como Admin
2. Navegar para Histórico
3. Filtrar por perfil ou data (se disponível)

**Resultado Esperado:**
- Lista do que o Operador já realizou (entradas, saídas, ajustes) — conteúdo exato da lista ainda não verificado na aplicação.
- Pendência: confirmar se cada item da lista mostra data, ação e produto.

**Regra Que Pode Impedir:**
- Admin logado visualiza tudo do Operador; não há bloqueio conhecido

**Tela Final:**
- Página Histórico

**Verificado em:**

**Evidência:**

---

#### 8. Administrador — Análise → Detalhe → Ajustar

**Passos:**
1. Acessar tela de Análise de Estoque
2. Selecionar produto (ex: Broca 5 mm)
3. Ir ao Detalhe do produto
4. Ajustar contagem para 0 ou outro valor
5. Confirmar

**Resultado Esperado:**
- Análise classifica produto conforme a classificação do Apêndice A.5 (NEGATIVO, ZERADO, BAIXO ou OK).
- Após ajuste, estoque reflete novo valor.
- Pendência: confirmar se a classificação do backend se reflete na interface da tela de Análise.

**Regra Que Pode Impedir:**
- Ajuste para quantidade negativa: back classifica como NEGATIVO (A.5 do contrato). **Não afirmar comportamento de bloqueio na UI sem confirmação.**
- Se o produto já estiver inativo, PATCH responde 422

**Tela Final:**
- Detalhe do produto

**Verificado em:**

**Evidência:**

---

#### 9. Administrador — Cadastrar produto (incluindo cadastro 201 com aviso)

**Passos:**
1. Acessar tela de Cadastrar produto
2. Preencher campos obrigatórios (SKU, nome)
3. Informar quantidade inicial > 0
4. Confirmar cadastro

**Resultado Esperado:**
- Back responde **201** com `Produto` e `aviso` "Produto cadastrado; saldo inicial não lançado." (A.1, apêndice).
- **Pendência**: confirmar se o front exibe esse aviso ao abrir o Detalhe do produto ou se o aviso permanece somente no nível do backend.
- O cadastro não é repetido se já existir (contrato: não criar duplicidade).

**Regra Que Pode Impedir:**
- Campos obrigatórios faltando: back responde 400
- SKU duplicado: back responde 409
- Cota excedida no Bling: back responde **429** "O Bling atingiu o limite de requisições. Tente de novo em alguns segundos." (A.1)
- Se o balanço for recusado, responder 201 com aviso "Produto cadastrado; saldo inicial não confirmado." (A.1)
- Tempo esgotado na criação é tratado como **INCERTO** (503 com o `sku`)

**Tela Final:**
- Página de Cadastro / Detalhe do produto (com aviso)

**Verificado em:**

**Evidência:**

---

#### 10. Administrador — Editar produto

**Passos:**
1. Acessar Detalhe do produto
2. Clicar em "Editar"
3. Alterar campos (nome, estoque mínimo, etc.)
4. Confirmar

**Resultado Esperado:**
- Back responde **200** com Product atualizado
- Detalhe reflete as alterações

**Regra Que Pode Impedir:**
- Editar produto inativo: back responde **422** (já inativo) (Apêndice A)
- Campos inválidos: back responde 400

**Tela Final:**
- Detalhe do produto editado

**Verificado em:**

**Evidência:**

---

#### 11. Administrador — Inativar produto

**Passos:**
1. Acessar Detalhe do produto
2. Clicar em "Inativar"
3. Confirmar inativação

**Resultado Esperado:**
- Back responde **204** (sem conteúdo) ou **404** se produto não existir
- 422 se produto já estiver inativo
- Detalhe do produto passa a mostrar status "Inativo"

**Regra Que Pode Impedir:**
- Inativar produto já inativo: back responde **422** (contrato)
- Se houver movimentações pendentes, o comportamento pode variar

**Tela Final:**
- Detalhe do produto com status Inativo

**Verificado em:**

**Evidência:**

---

#### 12. Administrador — Resolver aviso

**Passos:**
1. Acessar tela de Avisos ou Detalhe com aviso pendente
2. Clicar em "Resolver"
3. Confirmar resolução

**Resultado Esperado:**
- Aviso removido ou marcado como resolvido
- Histórico não é gravado novamente sozinho (back não tenta gravar histórico de novo)

**Regra Que Pode Impedir:**
- O back não tenta gravar o histórico de novo sozinho; o lançamento fica sem linha no histórico do Portal (A.1)
- Se a escrita foi enviada e não houve confirmação, tratar como **INCERTO** (503)

**Tela Final:**
- Tela de Avisos ou Detalhe sem aviso pendente

**Verificado em:**

**Evidência:**

---

#### 13. Administrador — Auditoria com filtro

**Passos:**
1. Acessar tela de Auditoria
2. Aplicar filtro (por ação, por data, por usuário)
3. Visualizar resultados

**Resultado Esperado:**
- Lista de lançamentos com: id, usuário_id, acao, alvo_tipo, alvo_descricao, detalhe, criado_em
- Filtros permitem narrow down the list

**Regra Que Pode Impedir:**
- Filtros por ação, data ou usuário: **não confirmados exclusivamente no Apêndice A.11**, que define códigos de lançamento (Entrada/Saída/Ajuste), mas nãonecessariamente filtros de interface. Pendência de confirmação na tela de Auditoria.
- Filtro por data — depende de implementação back

**Tela Final:**
- Página Auditoria com resultados filtrados

**Verificado em:**

**Evidência:**

---

#### 14. Administrador — Acessar Dashboard

**Passos:**
1. Logar como Admin
2. Navegar para Dashboard

**Resultado Esperado:**
- Totais: total de produtos ativos, produtos com baixo estoque, produtos zerados, produtos negativos
- Lista de produtos por categoria de estoque
- Gráficos ou tabelas resumo

**Regra Que Pode Impedir:**
- Dados dependem do estado atual do banco/mock; após passos do roteiro I3, totais mudam (R3 de I3)

**Tela Final:**
- Página Dashboard

**Verificado em:**

**Evidência:**

---

#### 15. Administrador — Gerenciar Usuários (último Admin)

**Passos:**
1. Acessar tela de Usuários
2. Ver lista de perfis e nomes
3. (Somente o último Admin) Excluir ou editar usuários

**Resultado Esperado:**
- Lista de usuários com perfil e status
- Se for o último Admin, pode remover outros admins; se tentar remover o último, bloqueio conhecido

**Regra Que Pode Impedir:**
- Remover o último Admin: **contrato não define regra específica de "último Admin"** no Apêndice A; lógica de proteção pode existir no back, mas não é regra confirmada neste documento.
- Usuário sem permissão de Admin: front bloqueia via `ExigeAdmin` no router

**Tela Final:**
- Tela de Usuários

**Verificado em:**

**Evidência:**

---

#### 16. Administrador — Acessar Configurações

**Passos:**
1. Logar como Admin
2. Navegar para Configurações

**Resultado Esperado:**
- Tela de configurações do sistema (ex: exibir fotos, estoque mínimo global, etc.)

**Regra Que Pode Impedir:**
- Acesso restrito a Admin (já garantido por `ExigeAdmin` no router)

**Tela Final:**
- Página Configurações

**Verificado em:**

**Evidência:**

---

### Fluxo de Acesso Negado

#### 17. Operador em tela de Administrador — Restrição de Perfil

**Passos:**
1. Logar como Operador (Ronaldo/Valdir)
2. Tentar acessar qualquer rota protegida por `ExigeAdmin` (Histórico, Dashboard, Usuários, Configurações, etc.)
3. Observar a restrição de acesso ao perfil

**Resultado Esperado:**
- Acesso à rota de Administrador é impedido pelo componente `ExigeAdmin` no router.
- **Pendência**: confirmar na aplicação a mensagem ou comportamento exato ao Operador ao tentar acessar tais rotas.

**Regra Que Pode Impedir:**
- Implementada via `ExigeAdmin` no `frontend/src/app/router/router.jsx` (linhas 38-50) — **restrição de perfil confirmada no código**.

**Tela Final:**
- Comportamento a ser confirmado na aplicação — o Operador não tem permissão de acesso ao perfil de Administrador.

**Verificado em:**

**Evidência:**

---

## Próximos Passos (quando houver execução da UAT)

1. Cada autor executa seus fluxos e preenche **resultado obtido**, **evidência** (print) e **situação** na planilha UAT (I4-uat.md, de Alexandre)
2. Mauro consolida todas as evidências em `docs/ENTREGA-V1.md`, linkando cada fluxo à sua linha de UAT
3. Verificar se algum fluxo previsto aqui ainda não está disponível na aplicação e criar issue para implementação

## Pendências para Confirmar

1. **Mensagens exatas de toast/mensagem** para 422/429/503/INCERTO no front — o contrato define status codes mas algumas mensagens de UI ainda não foram conferidas em componentes específicos
2. **Tratamento de cadastro 201 com aviso** — verificar se a tela de cadastro já exibe o aviso "saldo inicial não lançado/confirmado" ou se é apenas no back
3. **Filtros de Auditoria** — conferir quais filtros (por ação, data, usuário) estão implementados na tela de Auditoria
4. **Usuário "último Admin"** — confirmar se há bloqueio UI/back para remover o último administrador cadastrado
5. **Cota excedida (429) visual** — o front já tem tratamento visual para quando o Bling retorna 429, ou depende apenas do back?
6. **Resultado incerto (INCERTO) no front** — mensagem de toast genérica "Não foi possível falar com o Bling" ou varia conforme contexto (cadastro vs movimentação)?

> **Observação:** Vários fluxos acima são **previstos pelo contrato** mas **ainda não estão disponíveis na aplicação** como implementação pronta. Eles servem como guia para desenvolvimento futuro e para a banca entender o que o contrato exige. Após execução da UAT, os fluxos que realmente rodarem ganham "verificado em" e evidência preenchidos; os demais permanecem como previstos, mas pendentes de implementação.