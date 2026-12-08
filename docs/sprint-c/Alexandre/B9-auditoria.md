# B9 — Auditoria

**Cards:** #96, #88 · **Responsável:** Alexandre  
**Contrato:** [B9, A.2 e A.11](../../PLANO-V1-BLING.md#exercício-b9--auditoria)  
**Entrega para:** Lesly (B5) e ClauDiana (F10)

Auditoria é o registro das ações que não são movimento de estoque: quem fez, sobre o quê e o que mudou. O autor vem do cabeçalho `X-Usuario-Id`, que o front envia depois do login (autoria declarada).

## Posso começar quando

B3 tiver criado a entidade, a tabela e o repositório de auditoria. O desenho do service e dos testes pode começar antes.

## Posso concluir quando

Registro, autoria obrigatória, consulta com filtros e testes estiverem prontos. B9 usa **dois PRs menores**:

1. **Marco de liberação:** `AuditoriaService.registrar(...)` e uma escrita de usuário provam o autor certo. Depois do merge, Lesly conecta B5.
2. **Fechamento:** as demais escritas, `GET /auditoria`, filtros e testes `@WebMvcTest`.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. B9 não é infraestrutura: peça enunciado, dica e correção, não a implementação pronta.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Alexandre/B9-auditoria.md. Vou fazer o exercício B9."* |
| Enunciado guiado | *"Enunciado do exercício B9."* |
| Enunciado de um passo | *"Enunciado guiado do passo 2 do B9."* |
| Dica | *"Dica para ler o X-Usuario-Id no passo 2 do B9, sem mostrar a resposta."* |
| Travei | *"Travei no passo 5 do B9. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B9."* |

## Arquivos

Base: `backend/backend/blox/src/`.

| Ação | Arquivo |
|---|---|
| Criar | `main/java/com/portalblox/entity/AcaoAuditoria.java` e `entity/AlvoAuditoria.java` (enums) |
| Criar | `main/java/com/portalblox/service/AuditoriaService.java` |
| Criar | `main/java/com/portalblox/controller/AuditoriaController.java` (`GET /auditoria`) |
| Criar | `main/java/com/portalblox/dto/AuditoriaResponseDto.java` e `mapper/AuditoriaMapper.java` |
| Modificar | `main/java/com/portalblox/controller/UsuarioController.java` e `service/UsuarioService.java` (cabeçalho e registro) |
| Modificar | `main/java/com/portalblox/controller/ConfiguracaoController.java` e `service/ConfiguracaoService.java` (cabeçalho e registro) |
| Usar sem mudar | `entity/Auditoria.java` e `repository/AuditoriaRepository.java` (B3) |
| Criar | `test/java/com/portalblox/service/AuditoriaServiceTest.java` e `test/java/com/portalblox/controller/UsuarioControllerTest.java` |

## Regras

**R1. Ações e alvos (A.11).**

```json
{ "acao": ["PRODUTO_CRIADO", "PRODUTO_EDITADO", "PRODUTO_INATIVADO", "USUARIO_CRIADO", "USUARIO_EDITADO", "USUARIO_DESATIVADO", "SENHA_ALTERADA", "CONFIGURACAO_ALTERADA"],
  "alvo.tipo": ["PRODUTO", "USUARIO", "CONFIGURACAO"] }
```

**R2. Cabeçalho obrigatório (A.2)** em `POST /produtos`, `PATCH /produtos/{id}`, `POST /produtos/{id}/inativar`, `POST /usuarios`, `PUT /usuarios/{id}`, `DELETE /usuarios/{id}`, `PATCH /usuarios/{id}/senha` e `PUT /configuracoes`. Sem ele, 400 "Informe o usuário que fez a ação." **antes** de escrever.

**R3. Registrar depois do efeito.** A auditoria é gravada só depois que a ação deu certo. As de produto ficam com B5, que chama este service.

**R4. Consulta.** `GET /auditoria` com `usuarioId`, `acao`, `de`, `ate` (AAAA-MM-DD) e `limite` (padrão 25), todos opcionais, mais recente primeiro. IDs de alvo são `Long`.

**R5. Service desacoplado.** `registrar(autorId, acao, alvo, detalhe)` não recebe DTO de tela.

## Passo a passo

**1. Enums e service (R1, R5).** Crie os enums e `AuditoriaService.registrar(...)`.

**2. Cabeçalho (R2).** Leia `X-Usuario-Id` nas rotas da tabela. Dica: `@RequestHeader` com `required = false` e a validação no código, para responder no formato de A.1.

```json
{ "requisicao": "DELETE /usuarios/4 sem X-Usuario-Id",
  "resposta": { "status": 400, "mensagem": "Informe o usuário que fez a ação.", "erros": [] } }
```

**3. Primeiro PR: escrita de usuário (R3).** Desativar o Valdir como Márcia registra:

```json
{ "acao": "USUARIO_DESATIVADO", "usuario": { "id": 1, "nome": "Márcia" },
  "alvo": { "tipo": "USUARIO", "id": 4, "descricao": "Valdir" }, "detalhe": null }
```

Faça isso no seu stack próprio ou descartável: não há reativação de usuário, e o Valdir é usado por F8 nos stacks compartilhados. Avise Lesly quando este PR entrar.

**4. Demais escritas.** Criar, editar, alterar senha e `PUT /configuracoes`:

```json
{ "acao": "CONFIGURACAO_ALTERADA", "usuario": { "id": 1, "nome": "Márcia" },
  "alvo": { "tipo": "CONFIGURACAO", "id": null, "descricao": "Configurações" }, "detalhe": "Estoque mínimo global: 5 → 6" }
```

Os textos de `descricao` e `detalhe` são exemplos; mantenha o padrão de A.11.

**5. Consulta (R4).**

```json
{ "requisicao": "GET /auditoria?acao=USUARIO_DESATIVADO&limite=25",
  "resposta": [ { "id": 4, "acao": "USUARIO_DESATIVADO", "dataHora": "2026-11-28T16:10:00", "usuario": { "id": 1, "nome": "Márcia" },
                  "alvo": { "tipo": "USUARIO", "id": 4, "descricao": "Valdir" }, "detalhe": null } ] }
```

**6. Testes.**

| Caso | Onde | Confira |
|---|---|---|
| Registrar com autor | `AuditoriaServiceTest` | Repositório recebe autor, ação, alvo e detalhe |
| Rota de A.2 sem cabeçalho | `UsuarioControllerTest` (`@WebMvcTest`) | 400 e o service de escrita não é chamado |
| Rota com cabeçalho | `UsuarioControllerTest` | Auditoria com o autor certo |
| Filtro por alvo grande | `AuditoriaServiceTest` | `6423817762` não é truncado |

**7. Conferência.**

```json
cd backend/backend/blox
mvnw.cmd verify
```

## Alternativa simples

Um service concreto chamado pelos services existentes basta. Não crie barramento de eventos nem adicione biblioteca para um fluxo síncrono pequeno.
