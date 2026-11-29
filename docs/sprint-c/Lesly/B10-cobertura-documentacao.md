# B10 — Cobertura, Swagger e README

**Cards:** #92, #96, apoio a #95 · **Responsável:** Lesly  
**Contrato:** [B10, A.13 e E.5](../../PLANO-V1-BLING.md#exercício-b10--swagger-e-readme)  
**Entrega para:** Mauro, João e ClauDiana (#95)

Fechamento do back: o Swagger mostra exatamente as rotas do Apêndice A, o README explica as variáveis do Bling e o `verify` passa a exigir 50% das linhas cobertas por testes.

## Posso começar quando

As interfaces do Swagger podem ser revisadas rota a rota, conforme os exercícios ficam prontos. O fechamento depende de B4 a B9.

## Posso concluir quando

`mvnw.cmd verify` falha abaixo de 50% de linhas e passa com 50% ou mais; o Swagger lista exatamente as rotas vigentes; o README documenta configuração e execução com números medidos de verdade.

## Como pedir ao agente

Diga sempre em qual passo você está e cole o erro inteiro.

| O quê | Como pedir |
|---|---|
| Começar uma conversa | *"Leia docs/PLANO-V1-BLING.md e docs/sprint-c/Lesly/B10-cobertura-documentacao.md. Vou fazer o exercício B10."* |
| Enunciado guiado | *"Enunciado do exercício B10."* |
| Enunciado de um passo | *"Enunciado guiado do passo 3 do B10."* |
| Dica | *"Quais services têm menos cobertura no relatório do JaCoCo? Dica de quais testes escrever primeiro."* |
| Travei | *"Travei no passo 2 do B10. O erro é este: (cole o erro inteiro)."* |
| Correção | *"Corrija o exercício B10."* |

## Arquivos

| Ação | Arquivo |
|---|---|
| Modificar | `backend/backend/blox/src/main/java/com/portalblox/controller/docs/*.java` (exemplos com o seed) |
| Criar | Interfaces de documentação das rotas novas em `controller/docs/` (por exemplo `BlingApi`, `AnaliseEstoqueApi`, `AuditoriaApi`) |
| Deletar | `controller/docs/FornecedorApi.java`, se B3 não tiver apagado |
| Modificar | `backend/backend/blox/pom.xml` (execução `cobertura-minima` do JaCoCo) |
| Modificar | `backend/README.md` (variáveis do Bling, rotas, cobertura medida) |
| Criar | Testes que faltarem em `backend/backend/blox/src/test/java/com/portalblox/` |

## Regras

**R1. Swagger = Apêndice A.** Toda rota de A.4 a A.12 aparece, com exemplo que funciona no "Try it out" usando o seed. Nenhuma rota de A.13 aparece (fornecedores, `PUT /produtos/{id}`, `DELETE /produtos/{id}`, `PATCH /produtos/{id}/quantidade`).

**R2. README.** Documenta `BLING_API_URL` e `BLING_API_TOKEN`, como rodar com o mock e a cobertura medida no último `verify`.

**R3. Cobertura.** A execução `cobertura-minima` (E.5) roda no `verify` com `LINE` / `COVEREDRATIO` mínimo `0.50`.

**R4. Exclusões só do que não tem regra.** Pode excluir `PortalBloxApplication`, DTOs e interfaces de `controller/docs`. Nunca exclua services nem mappers para bater a meta.

**R5. Número real.** A porcentagem no README vem do relatório (`target/site/jacoco/index.html`), não do limite configurado.

## Passo a passo

**1. Swagger (R1).** Para cada rota pronta, atualize ou crie a interface em `controller/docs/` e confira no navegador (`http://localhost:8080/swagger-ui.html`). Exemplo de resposta para o detalhe do produto:

```json
{ "id": 6423817762, "sku": "000402", "nome": "Nível de Alumínio 60 cm", "preco": 49.9, "descricao": "Nível com três bolhas",
  "marca": "Ferragens Óttimos", "unidade": "UN", "fotoUrl": null, "localizacao": "D2",
  "estoqueMinimo": 3, "estoqueMinimoEfetivo": 3, "quantidade": 2, "ativo": true }
```

**2. Regra de 50% (R3, R4).** Acrescente a execução `cobertura-minima` ao plugin do JaCoCo e as exclusões permitidas.

```json
cd backend/backend/blox
mvnw.cmd verify
```

Confira o comportamento: abaixo de 50%, o build **falha** com a mensagem do JaCoCo; com 50% ou mais, `BUILD SUCCESS`.

**3. Subir a cobertura.** Abra `target/site/jacoco/index.html`, ordene por cobertura de linhas e escreva testes primeiro nos services com menos cobertura.

**4. README (R2, R5).** Atualize o `backend/README.md` com as variáveis, o comando do `verify` e o número medido.

**5. Entrega para o #95.** Mande a Mauro os links do Swagger e da seção do README, o comando executado e a evidência real:

```json
{ "comando": "mvnw.cmd verify", "testesExecutados": "<número real>", "coberturaDeLinhas": "<porcentagem real>", "data": "<data da execução>" }
```

**Se travar:** se o JaCoCo não acha dados de execução, o `prepare-agent` de B0 não está rodando antes dos testes.

## Alternativa simples

Documente nas interfaces e no README que já existem. Não adicione gerador de documentação; para biblioteca nova, siga a [regra de dependências](../README.md#regra-comum-de-cada-guia).
