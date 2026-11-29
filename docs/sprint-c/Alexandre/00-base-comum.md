# 00 — Liberar a base comum

**Card:** #96 · **Responsável:** Alexandre  
**Entrega para:** todo o grupo

Antes de qualquer exercício, a `development` remota precisa ter um ponto de partida único com o mock do Bling, os recortes de contrato, o plano revisado e estes guias. Alexandre confere esse commit no remoto e divulga o hash; todas as branches de implementação partem dele.

## Posso começar quando

Agora. A preparação da UAT e do GANTT não precisa esperar esta tarefa.

## Posso concluir quando

A `development` **remota** contém os cinco grupos de arquivos abaixo num mesmo commit, Alexandre conferiu esse commit e compartilhou o hash com o grupo. Não registre hash ou sucesso antes de conferir no remoto.

## Como pedir ao agente

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/sprint-c/Alexandre/00-base-comum.md. Vou liberar a base comum da Sprint C."* |
| Enunciado guiado | *"Enunciado da Task 0 da Sprint C."* |
| Conferir o remoto | *"Confira se o commit <hash> da development remota tem os cinco grupos de arquivos do guia 00, sem alterar nada."* |
| Travei | *"Travei no passo 2 da Task 0. A saída do git foi esta: (cole)."* |

## Arquivos que precisam estar no commit

| Grupo | Caminho | Onde está hoje |
|---|---|---|
| Mock do Bling ampliado | `mock-bling-api/` (a partir de `913e8d9`) | `feat/bling-mock-refatoracao` |
| Recortes de contrato | `tests/contract/bling-produtos/` e `tests/contract/bling-estoques/` | `feat/bling-mock-refatoracao` |
| Decisões | `docs/DECISOES-PORTAL-BLING.md` | `docs/sprint-c-guias` |
| Plano | `docs/PLANO-V1-BLING.md` | `docs/sprint-c-guias` |
| Guias | `docs/sprint-c/` | `docs/sprint-c-guias` |

A branch `docs/sprint-c-guias` parte de `feat/bling-mock-refatoracao`; juntar a primeira na `development` leva os cinco grupos.

## Regras

**R1. Um commit só.** Os cinco grupos precisam estar juntos no mesmo ponto da `development` remota.

**R2. Conferir no remoto.** A conferência é feita no commit da `origin/development`, não na cópia local.

**R3. Preservar o trabalho dos outros.** Não descarte alterações locais de colegas nem reescreva o histórico da `development`.

**R4. Resultado real.** Rode as verificações dos READMEs e anote o que saiu; não copie as contagens do plano como evidência nova.

## Passo a passo

**1. Juntar na `development`.** Abra o PR de `docs/sprint-c-guias` para `development`, revise com o grupo e faça o merge pelo GitHub.

**2. Conferir o remoto (R2).**

```json
git fetch origin
git log -1 --oneline origin/development
git ls-tree -d --name-only origin/development mock-bling-api tests/contract/bling-produtos tests/contract/bling-estoques docs/sprint-c
git ls-tree --name-only origin/development docs/PLANO-V1-BLING.md docs/DECISOES-PORTAL-BLING.md
```

Confira: as duas últimas linhas listam todos os caminhos pedidos.

**3. Rodar as verificações (R4).**

```json
cd mock-bling-api
npm test
cd ../tests/contract/bling-produtos
npm test
node scripts/verify-slice.mjs
cd ../bling-estoques
npm test
node scripts/verify-slice.mjs
```

**4. Divulgar.** No canal do grupo:

```json
{ "mensagem": "Base da Sprint C conferida na development remota: <hash real>. Contém mock, recortes de Produtos/Estoques, os dois documentos revisados e os guias da Sprint C. Novas branches partem deste commit." }
```

Confira: B0, B1 e B3 podem abrir branches independentes a partir dele.

**Se travar:** se a base ainda estiver espalhada em mais de um PR, liste o que falta e não anuncie liberação parcial como base concluída.
