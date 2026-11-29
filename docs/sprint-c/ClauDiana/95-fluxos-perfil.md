# #95 — Fluxos por perfil

**Card:** #95 · **Responsável:** ClauDiana (esta parte)  
**Fontes:** [Apêndice A](../../PLANO-V1-BLING.md#apêndice-a--contrato-da-api-do-portal-v1), roteiro [I3](../Mauro/I3-slides.md) e as telas F2–F12 da Sprint C  
**Entrega para:** [Mauro, que consolida #95](../Mauro/95-consolidacao.md) e liga cada fluxo às evidências

## Posso começar quando

Agora, descrevendo os fluxos a partir do contrato e das telas que já existem. Cada fluxo só ganha “verificado em” depois de executado no ambiente indicado.

## Posso concluir quando

Cada perfil tem seus fluxos descritos passo a passo, com a regra que pode impedir o passo, a mensagem esperada e a tela onde termina; Mauro recebeu o documento e as linhas de evidência foram preenchidas por quem executou.

## Perfis do seed

| Perfil | Pessoas | Pode |
|---|---|---|
| Operador | Ronaldo, Valdir | Início, buscar, ver Detalhe, registrar entrada, saída e ajuste, avisar falta, Meu perfil |
| Administrador | Márcia, Carlos | Tudo do Operador, mais Histórico, Dashboard, Usuários e Configurações (já protegidos por `ExigeAdmin`), e as telas novas: cadastrar, editar e inativar produto, Análise, Auditoria e resolver aviso |

Tabela conferida contra [`app/router/router.jsx`](../../../frontend/src/app/router/router.jsx) em 28/11/2026. Se o código mudar, ele vence e a diferença vai para o grupo.

## Formato de cada fluxo

```markdown
### Operador — Registrar saída
1. Buscar "nivel" → Detalhe do Nível de Alumínio (2 un.).
2. Registrar saída → motivo Avaria → quantidade 1 → confirmar.
Resultado esperado: toast com "1 un."; o Detalhe mostra 1 un. (o Histórico é conferido por um Administrador).
Regra que pode impedir: saída maior que o saldo — a tela bloqueia o botão; se o pedido chegar ao back, ele recusa com 422 "Não dá para tirar 100 un.: a quantidade atual é 2 un."
Tela final: Detalhe.
Verificado em: (vazio até execução) · Evidência: (linha da UAT)
```

## Fluxos mínimos

1. **Operador:** buscar sem acento e por localização; entrada; saída com Avaria e com Outro (descrição obrigatória); ajuste por contagem com justificativa; avisar falta.
2. **Administrador:** Histórico com o que o Operador fez; Análise → Detalhe → ajuste; cadastrar produto (incluindo `PARCIAL`, sem repetir o cadastro); editar e inativar; resolver aviso; Auditoria com filtro; Dashboard; Usuários (último Admin) e Configurações.
3. **Acesso:** Operador abrindo uma rota de Administrador vê “Acesso negado”.
4. **Erros do Bling:** 429, 503 e resultado incerto com a mensagem e a ação permitida de A.1, sem orientar reenvio de uma escrita que pode ter sido aplicada.

## Faça e confira

1. **Faça:** escreva os fluxos no formato acima, um por ação.
   **Confira:** cada passo usa o texto real da tela ou do brief.
2. **Faça:** para cada regra, cite o status e a mensagem de A.1 ou A.6.
   **Confira:** nenhuma regra nova foi criada aqui.
3. **Faça:** deixe “Verificado em” e “Evidência” vazios até alguém executar; aponte para a linha da [planilha de UAT](../Alexandre/I4-uat.md).
   **Confira:** nenhum resultado esperado foi copiado como obtido.

## Fora desta parte

Proxy e ambientes são de [João](../Joao/95-proxy-ambientes.md); Swagger e README do back, de [Lesly em B10](../Lesly/B10-cobertura-documentacao.md).

## Alternativa simples

Um Markdown por perfil ou um só com seções. Não produza vídeo ou prints novos para esta parte; as evidências vêm da UAT.
