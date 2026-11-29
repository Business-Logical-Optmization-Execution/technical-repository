# F10 — Auditoria

**Cards:** #86, #88 · **Responsável:** ClauDiana  
**Contrato:** [F10 e A.11](../../PLANO-V1-BLING.md#exercício-f10--auditoria)  
**Função de API:** `listarAuditoria(filtros)` na entidade `auditoria`, criada em [F0](../Joao/F0-dados-api-mock.md)  
**Figma:** layout do TL11 (Histórico, `3:41512`)  
**Entrega para:** Mauro (I2 de `auditoria`, roteiro I3) e Alexandre (UAT)

## Posso começar quando

O PR de demais rotas de F0 entregar `GET /auditoria` com eventos de exemplo. A consulta real no Spring é de [B9, de Alexandre](../Alexandre/B9-auditoria.md).

## Posso concluir quando

Rota `/auditoria` só para Admin, item de menu, filtros Usuário, Ação e Período na URL, linhas em frase, carregar 25 por vez, três estados e `e2e/auditoria.spec.js` passando. Auditoria é obrigatória e não entra em corte de prazo.

## Caminhos

- `entities/auditoria` (frases e rótulos das ações)
- `pages/auditoria/` (nova); use [`pages/historico`](../../../frontend/src/pages/historico/) como referência de filtros e lista
- [`widgets/cabecalho/config/itensMenu.js`](../../../frontend/src/widgets/cabecalho/config/itensMenu.js) e `shared/config/rotas.js`

## Faça e confira

1. **Faça:** crie a rota dentro de `ExigeAdmin` e o item “Auditoria” com selo ADMIN.
   **Confira:** Ronaldo (Operador) não vê o item e recebe “Acesso negado” ao digitar `/auditoria`; Márcia vê a página.
2. **Faça:** liste com `listarAuditoria({ limite: 25 })`, mais recente primeiro.
3. **Faça:** em `entities/auditoria`, escreva a frase de cada ação a partir de `usuario`, `acao`, `alvo` e `detalhe`, com a data relativa.
   **Confira:**

```text
{ acao: "PRODUTO_EDITADO", usuario: { nome: "Márcia" },
  alvo: { descricao: "000402 – Nível de Alumínio 60 cm" }, detalhe: "Estoque mínimo: 3 → 1" }
→ "Márcia editou 000402 – Nível de Alumínio 60 cm: Estoque mínimo: 3 → 1 · hoje 16:10"
```

   O texto exato segue o tom do brief; o importante é ter autor, verbo, alvo e detalhe.
   **Pense:** as frases do Histórico estão em `entities/movimentacao`; por que as da Auditoria não ficam lá?
4. **Faça:** filtros Usuário, Ação (as oito de A.11 com rótulo legível) e Período, guardados na URL.
   **Confira:** recarregar mantém os filtros; filtrar por `USUARIO_DESATIVADO` deixa só essas linhas.
5. **Faça:** “Carregar mais” aumenta o limite em 25; estados de carregando, erro com “Tentar de novo” e vazio.

## Exemplo verificável

Como Márcia: edite o mínimo do Nível de Alumínio para 1 e desative um **usuário criado no próprio teste**. Não use o Valdir: F8 depende dele, e o contrato não tem reativação de usuário.

```text
Esperado no topo: frase de USUARIO_DESATIVADO (usuário de teste) e frase de PRODUTO_EDITADO (Nível de Alumínio)
Filtro Ação = Produto editado → só a frase do Nível de Alumínio
```

No fim, volte o mínimo do Nível para 3, porque F4 e #81 usam o valor do seed.

## Teste

`e2e/auditoria.spec.js`: depois de editar um produto e desativar um usuário criado no teste, as duas frases aparecem no topo, e o filtro por ação deixa só uma. Siga a [regra de isolamento](../Mauro/F0-playwright.md#estado-isolado-por-cenário). Depende do [Playwright de Mauro](../Mauro/F0-playwright.md).

## Alternativa simples

Repita a estrutura do Histórico (filtros na URL, lista, carregar mais) com outra entidade. Não generalize Histórico e Auditoria num só componente: os dados e as frases evoluem separadamente.
