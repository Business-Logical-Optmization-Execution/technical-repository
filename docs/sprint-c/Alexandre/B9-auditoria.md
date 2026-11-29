# B9 — Auditoria

**Cards:** #96, #88 · **Responsável:** Alexandre  
**Contrato:** [B9 e A.11](../../PLANO-V1-BLING.md#exercício-b9--auditoria)  
**Entrega para:** Lesly (B5) e ClauDiana (F10)

## Posso começar quando

B3 tiver criado a entidade/tabela/repositório de auditoria. O desenho do service e dos testes pode começar antes.

## Posso concluir quando

Registro, autoria obrigatória, consulta/filtros e testes estiverem prontos. B9 pode usar dois PRs menores:

1. **Marco de liberação:** `AuditoriaService.registrar(...)` e uma escrita de usuário provam o autor correto. Depois do merge, Lesly pode conectar B5.
2. **Fechamento:** demais escritas, `GET /auditoria`, filtros e testes WebMvc.

## Caminhos

- `backend/backend/blox/src/main/java/com/portalblox/service/AuditoriaService.java`
- `.../controller/AuditoriaController.java`
- services/controllers de usuário e configuração
- testes equivalentes em `src/test/java`

## Faça e confira

1. **Faça:** registre autor, ação, alvo e detalhe sem acoplar o service ao DTO da tela.
   **Confira:** desativar Valdir como Márcia produz `USUARIO_DESATIVADO` com Márcia autora. Faça isso no seu stack próprio ou descartável: não há reativação de usuário, e o Valdir é usado por F8 nos stacks compartilhados.
2. **Faça:** exija `X-Usuario-Id` nas rotas da tabela A.2.
   **Confira:** cabeçalho ausente responde 400 antes da escrita; com cabeçalho, o usuário existe e é o autor.
3. **Faça:** implemente consulta por usuário, ação, período e limite, mais recente primeiro.
   **Confira:** os IDs de produto/alvo usam `Long`; um filtro por alvo grande não trunca `6423817762`.
4. **Faça:** cubra service e controllers.
   **Confira:** o primeiro PR tem consumidor e teste identificados; o aceite só fecha com a consulta completa.

## Exemplo esperado

```json
{"acao":"USUARIO_DESATIVADO","usuario":{"id":1,"nome":"Márcia"},"alvo":{"tipo":"USUARIO"}}
```

## Alternativa simples

Um service concreto chamado pelos services existentes basta. Não crie barramento de eventos ou biblioteca nova para um fluxo síncrono pequeno.
