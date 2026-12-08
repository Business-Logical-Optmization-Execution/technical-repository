# F10 — Auditoria

**Cards:** #86, #88 · **Responsável:** ClauDiana  
**Contrato:** [F10 e A.11](../../PLANO-V1-BLING.md#exercício-f10--auditoria)  
**Figma:** layout do TL11 (Histórico, `3:41512`)  
**Entrega para:** Mauro (I2 de `auditoria`, roteiro I3) e Alexandre (UAT)

Uma tela nova, só para Administrador, com o registro das ações que não são movimento de estoque. Mesma estrutura do Histórico (filtros na URL, lista em frases, carregar mais), aplicada a outro tipo de registro. Auditoria é obrigatória e não entra em corte de prazo.

## Posso começar quando

A fatia de auditoria do PR 2 de [F0](../Joao/F0-dados-api-mock.md) entregar `GET /auditoria` com eventos de exemplo e `listarAuditoria`. A consulta real no Spring é de [B9](../Alexandre/B9-auditoria.md).

## Posso concluir quando

Rota `/auditoria` só para Admin, item de menu, filtros Usuário, Ação e Período na URL, linhas em frase, carregar 25 por vez, três estados e `e2e/auditoria.spec.js` passando.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro. O agente está em modo professor ([frontend/CLAUDE.md](../../../frontend/CLAUDE.md)): ele dá enunciado, dica e correção, não a solução.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md, frontend/CLAUDE.md e docs/sprint-c/ClauDiana/F10-auditoria.md. Vou fazer o exercício F10."* |
| Enunciado guiado | *"Enunciado do exercício F10."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do F10."* |
| Dica | *"Dica para montar a frase de cada ação no passo 3 do F10, sem mostrar a resposta."* |
| Travei | *"Travei no passo 4 do F10. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício F10."* |

## Arquivos

Base: `frontend/`.

| Ação | Arquivo |
|---|---|
| Criar | `src/entities/auditoria/lib/frases.js` e `src/entities/auditoria/config/acoes.js` (rótulos); exportar no `index.js` (a API vem de F0) |
| Criar | `src/pages/auditoria/index.js`, `ui/AuditoriaPage.jsx`, `ui/FiltrosAuditoria.jsx`, `ui/ListaAuditoria.jsx` (+ `.module.css`) |
| Modificar | `src/app/router/router.jsx` (rota dentro de `ExigeAdmin`), `src/shared/config/rotas.js` (`auditoria: '/auditoria'`), `src/widgets/cabecalho/config/itensMenu.js` |
| Criar | `e2e/auditoria.spec.js` |
| Usar como modelo | `src/pages/historico/` (filtros na URL, lista e carregar mais) |

## Regras

**R1. Acesso.** Rota `/auditoria` só para Admin; item "Auditoria" com selo ADMIN. Operador não vê o item e recebe "Acesso negado" pela URL.

**R2. Lista.** `listarAuditoria({ limite: 25 })`, mais recente primeiro. "Carregar mais" aumenta o limite em 25 (A.11 não tem página).

**R3. Frase.** Autor, verbo, alvo e detalhe, com a data relativa. O texto exato segue o tom do brief.

**R4. Filtros na URL.** Usuário, Ação (as oito de A.11 com rótulo legível) e Período (`de`, `ate`).

**R5. Estados.** Carregando; erro com "Tentar de novo"; vazio.

**R6. Frases no lugar certo.** As frases da auditoria ficam em `entities/auditoria`, separadas das do Histórico.

## Passo a passo

**1. Rota e menu (R1).** Confira com Ronaldo e com Márcia.

**2. Lista (R2).**

```json
{ "chamada": "listarAuditoria({ limite: 25 })",
  "item": { "id": 4, "acao": "PRODUTO_EDITADO", "dataHora": "2026-11-28T16:10:00", "usuario": { "id": 1, "nome": "Márcia" },
            "alvo": { "tipo": "PRODUTO", "id": 6423817762, "descricao": "000402 – Nível de Alumínio 60 cm" }, "detalhe": "Estoque mínimo: 3 → 1" } }
```

**3. Frase (R3, R6).** Pense: as frases do Histórico estão em `entities/movimentacao`; por que as da Auditoria não ficam lá?

```json
{ "item": "o do passo 2", "frase": "Márcia editou 000402 – Nível de Alumínio 60 cm: Estoque mínimo: 3 → 1 · hoje 16:10" }
```

**4. Filtros (R4).** Use o Histórico como modelo.

```json
[ { "url": "/auditoria?acao=USUARIO_DESATIVADO", "chamada": "listarAuditoria({ acao: 'USUARIO_DESATIVADO', limite: 25 })" },
  { "url": "/auditoria?usuarioId=1&de=2026-11-28&ate=2026-11-28", "chamada": "listarAuditoria({ usuarioId: 1, de: '2026-11-28', ate: '2026-11-28', limite: 25 })" } ]
```

**5. Estados (R5).** Confira os três, com o mock parado para o erro.

**6. Teste `e2e/auditoria.spec.js`.**

| Cenário | Confira |
|---|---|
| Editar o mínimo do Nível e desativar um **usuário criado no teste** | As duas frases no topo |
| Filtro Ação = Produto editado | Só a frase do Nível |
| Fim do teste | Mínimo do Nível de volta para 3 |

Não desative o Valdir: F8 depende dele e não há reativação de usuário ([regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário)).

```json
npm run lint
npm run build
npm run e2e
```

## Alternativa simples

Repita a estrutura do Histórico com outra entidade. Não generalize Histórico e Auditoria num componente só: os dados e as frases evoluem separados.
