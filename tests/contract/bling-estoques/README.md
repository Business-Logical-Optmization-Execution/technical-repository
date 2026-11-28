# Contrato de Depósitos e Estoques do Bling v3

Recorte do [OpenAPI oficial](https://developer.bling.com.br/build/assets/openapi-Dfpp2fup.json) com as oito operações das tags `Depósitos` e `Estoques`, mais os componentes e a segurança de que elas dependem. A suíte sobe o mock (`mock-bling-api`), chama cada operação e valida o status e o corpo de cada resposta contra o schema do recorte.

## Arquivos

| Arquivo | Papel |
| --- | --- |
| `openapi/bling-estoques.openapi.json` | Recorte fixado: 6 caminhos, 8 operações, 20 componentes. |
| `openapi/source.json` | Procedência: URL, SHA-256 e tamanho do snapshot de origem; SHA-256 e contagens do recorte. |
| `scripts/extract-openapi.mjs` | Regenera o recorte a partir da URL registrada ou de uma cópia local. |
| `scripts/verify-slice.mjs` | Confere procedência, as oito operações, referências e segurança. |
| `src/schema.mjs` | Validador mínimo de respostas: `$ref`, `allOf`, tipos, `enum`, `required` e campos não declarados. |
| `test/acceptance.test.mjs` | Chama as oito operações no mock, nos caminhos de sucesso e de erro. |

## Executar

Sem dependências externas; requer Node.js 20+ e as dependências do mock instaladas (`npm ci` em `mock-bling-api`).

```bash
npm test                         # suíte de aceitação contra o mock
node scripts/verify-slice.mjs    # confere o recorte
```

## Regenerar

```bash
node scripts/extract-openapi.mjs                       # baixa a URL registrada
node scripts/extract-openapi.mjs --source openapi.json # usa uma cópia local
```

A extração recusa um snapshot cujo SHA-256 difira do registrado. Se a mudança for intencional, revise as diferenças e repita com `--update-provenance`.

## Observações

- **Quebras de linha:** o recorte é conferido por SHA-256, então `tests/contract/.gitattributes` mantém os arquivos `openapi/*.json` em LF no checkout.
- **`ErrorResponse`:** o schema oficial exige `error.type`, `message` e `description` no nível de fora, mas esses campos ficam dentro de `error`. O validador só exige obrigatórios que o schema declara como propriedade.
- **`PUT /depositos/{idDeposito}`:** a especificação declara o 200 como `{ id, alertas }`, sem o envelope `data`. O mock segue isso, e a suíte confere.
- **Campos a mais:** o validador recusa qualquer campo que o schema não declare, para o mock não expor dados internos (como `_local`) nem inventar campos.
- O recorte é evidência de contrato, não runtime: o mock não o carrega para responder.
