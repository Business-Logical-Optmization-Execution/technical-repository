# I4 / #83 — Planilha de UAT

**Card:** #83 · **Preparação:** Alexandre · **Execução:** autor de cada fluxo  
**Contrato:** [I4](../../PLANO-V1-BLING.md#exercício-i4--planilha-de-uat)  
**Entrega para:** Mauro, que coordena o aceite integrado

A UAT (teste de aceitação do usuário) confere, pessoa a pessoa e tela a tela, que o sistema faz o que o contrato promete, com evidência real. Alexandre prepara a planilha e o ambiente; quem fez cada fluxo executa e registra o resultado.

## Posso começar quando

Agora, escrevendo cenários e resultados esperados. Resultado obtido, evidência e situação ficam vazios até a execução real, depois de I2.

## Posso concluir quando

Todos os cenários foram executados no stack de demonstração, cada autor preencheu resultado, evidência e situação, e cada falha aponta o exercício responsável.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Alexandre/I4-uat.md. Vou montar a planilha de UAT."* |
| Enunciado guiado | *"Enunciado do exercício I4."* |
| Cenários | *"Liste os cenários de UAT que faltam para as regras do Apêndice A, com resultado esperado."* |
| Travei | *"Travei no cenário de cadastro parcial do I4. A resposta foi esta: (cole)."* |
| Correção | *"Revise minha planilha de UAT contra o guia I4."* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Criar | Planilha de UAT no espaço de documentos do grupo; o link vai para a [consolidação do #95](../Mauro/95-consolidacao.md) |
| Usar sem mudar | `docker-compose.yml` (stack de demonstração, projeto próprio) e o mock do Bling |

## Regras

**R1. Colunas.** `cenário | perfil | responsável | pré-condição | passos | resultado esperado | resultado obtido | evidência | situação`.

**R2. Cenários obrigatórios.** Um por passo do roteiro [I3](../Mauro/I3-slides.md) e um por regra de negócio: saída maior que o saldo; "Outro" sem descrição; ajuste sem justificativa; código repetido; produto inativo; último administrador; operador em tela de administrador; Bling fora do ar (mock parado); cota excedida (`BLING_MOCK_QUOTA=second`); busca sem acento e por localização; foto depois de recarregar; dois avisos ao mesmo tempo; cadastro parcialmente confirmado.

**R3. Evidência real.** O print mostra o fluxo e fica ligado à linha. "Esperado" nunca é copiado para "obtido". Sem dados secretos nos prints.

**R4. Ambiente próprio.** Execute num projeto Compose de demonstração com volumes próprios. Não use o projeto do grupo.

## Passo a passo

**1. Montar a planilha (R1, R2).** Escreva cenário, perfil, pré-condição, passos e resultado esperado. Exemplo de linha:

```json
{ "cenario": "Saída maior que o saldo", "perfil": "Operador (Ronaldo)", "responsavel": "Tiago", "precondicao": "Nível com 2 un.",
  "passos": "Buscar nível → Registrar saída de 100", "esperado": "Botão bloqueado; se o pedido chegar ao back, 422 'Não dá para tirar 100 un.: a quantidade atual é 2 un.'",
  "obtido": "", "evidencia": "", "situacao": "" }
```

**2. Preparar o ambiente (R4).**

```json
docker compose -p blox-uat up -d --build
docker compose -p blox-uat ps
```

**3. Cota excedida.** Repasse `BLING_MOCK_QUOTA=second` ao serviço `bling-mock` desse projeto e recrie só o mock. Volte para `off` depois.

**4. Cadastro parcial (stack exclusivo para este cenário).**

1. Com o depósito padrão ativo, chame `GET /api/bling/status` para preencher o cache de B2.
2. Leia e guarde o depósito original e inative-o no mock (sem reiniciar o Spring nem chamar o status de novo):

```json
curl.exe -H "Authorization: Bearer bling-test-token" http://localhost:3002/Api/v3/depositos/1
curl.exe -X PUT -H "Authorization: Bearer bling-test-token" -H "Content-Type: application/json" -d "{\"descricao\":\"Depósito Geral\",\"situacao\":0,\"padrao\":true,\"desconsiderarSaldo\":false}" http://localhost:3002/Api/v3/depositos/1
```

3. Pelo Portal, cadastre um SKU exclusivo com quantidade inicial 4.
4. **Mesmo se falhar**, restaure o depósito (`situacao: 1`) e chame o status de novo.
5. Registre as evidências reais:

```json
{ "resposta": { "status": 201, "aviso": { "resultado": "PARCIAL", "mensagem": "Produto cadastrado; saldo inicial não lançado." } },
  "produto": "existe no Bling e no Portal, com saldo 0",
  "auditoria": "PRODUTO_CRIADO registrado",
  "historico": "sem SALDO_INICIAL" }
```

Não repita o cadastro. Não use a cota para este cenário: ela bloquearia também a criação. Uma resposta simulada com `page.route` prova só a tela, não o efeito no Bling.

**5. Distribuir a execução.** Cada autor executa as linhas do seu fluxo e preenche obtido, evidência e situação. Alexandre acompanha e aponta a Mauro as falhas, com o exercício responsável.

**6. Limpar.**

```json
docker compose -p blox-uat down -v
```

## Alternativa simples

Uma planilha com as colunas de R1 basta. Não crie ferramenta de gestão de testes.
