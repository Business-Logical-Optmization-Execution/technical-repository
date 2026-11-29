# I4 / #83 — Planilha de UAT

**Card:** #83 · **Preparação:** Alexandre · **Execução:** autor de cada fluxo  
**Contrato:** [I4](../../PLANO-V1-BLING.md#exercício-i4--planilha-de-uat)  
**Entrega para:** Mauro, que coordena o aceite integrado

## Posso começar quando

Agora, criando cenários e resultados esperados. Resultado obtido, situação e evidência ficam vazios até a execução real em I2.

## Posso concluir quando

Todos os cenários forem executados no stack de demonstração, cada autor preencher resultado, evidência e situação, e falhas apontarem para o exercício responsável.

## Estrutura da planilha

`cenário | perfil | responsável | pré-condição | passos | resultado esperado | resultado obtido | evidência | situação`

Inclua I3 e as regras de A.1–A.11: saldo insuficiente; Outro sem descrição; ajuste sem justificativa; SKU repetido; inativo; último Admin; acesso de operador; Bling indisponível; cota; busca sem acento/localização; foto após releitura; avisos concorrentes; cadastro parcial.

## Cadastro parcial reproduzível

Use stack e volumes exclusivos.

1. **Faça:** com depósito padrão ativo, consulte `/api/bling/status` para preencher o cache de B2.
   **Confira:** status conectado e depósito padrão identificado.
2. **Faça:** leia e guarde o depósito original no mock; envie `PUT /Api/v3/depositos/{id}` com os campos de escrita e `situacao: 0`.
   **Confira:** o depósito ficou inativo. Não reinicie o Spring nem atualize o status.
3. **Faça:** pelo Portal, cadastre um SKU exclusivo com quantidade inicial 4.
   **Confira:** o produto foi criado, mas o balanço foi recusado.
4. **Faça, mesmo após falha:** restaure o depósito original e atualize `/api/bling/status`.
5. **Confira e registre evidências reais:**
   - resposta 201 do Portal com `aviso.resultado: "PARCIAL"` e o `id` do produto (A.1);
   - produto existente no Bling/Portal, saldo 0;
   - auditoria de criação;
   - ausência de `SALDO_INICIAL` no histórico.

Não repita o cadastro. Não use `BLING_MOCK_QUOTA=second`, pois ela bloquearia também a criação. `page.route` comprova a mensagem da tela, não que o produto remoto foi criado.

## Responsabilidade por evidência

Alexandre prepara a linha e o ambiente; o autor do fluxo executa e corrige sua parte. Um print deve mostrar o fluxo e ser ligado à linha correspondente, sem dados secretos. “Esperado” nunca deve ser copiado para “obtido”.
