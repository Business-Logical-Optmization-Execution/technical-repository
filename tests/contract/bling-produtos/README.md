# Contrato de Produtos do Bling v3

Recorte do [OpenAPI oficial](https://developer.bling.com.br/build/assets/openapi-Dfpp2fup.json) usado como referência de conformidade das verificações. Contém somente as nove operações cuja tag é exatamente `Produtos`, mais os componentes e a segurança de que elas dependem.

## Arquivos

| Arquivo | Papel |
|---|---|
| `openapi/bling-produtos.openapi.json` | Recorte fixado: 4 caminhos, 9 operações, 44 componentes (37 esquemas, 5 parâmetros e 2 esquemas de segurança). |
| `openapi/source.json` | Procedência: URL, SHA-256 e tamanho do snapshot de origem; SHA-256 e contagens do recorte. |
| `scripts/extract-openapi.mjs` | Regenera o recorte a partir da URL registrada ou de uma cópia local. |
| `scripts/verify-slice.mjs` | Confere procedência, caminhos, operações, referências e segurança. |
| `src/config.mjs` | Lê `BLING_MOCK_BASE_URL`, `BLING_MOCK_TOKEN` e `BLING_CONTRACT_DATA_DIR`; aceita só loopback. |
| `src/client.mjs` | Instância Axios com Bearer, timeout e `validateStatus` neutro. |
| `test/` | Verificações da configuração e do isolamento da instalação. |

## Instalar e executar a suíte

A pasta tem `package.json` e `package-lock.json` próprios; não usa dependências do frontend.

```bash
npm ci
npm test
```

Variáveis reconhecidas (todas opcionais):

| Variável | Padrão | Regra |
|---|---|---|
| `BLING_MOCK_BASE_URL` | `http://127.0.0.1:3002/Api/v3` | HTTP(S) em `127.0.0.1`, `localhost` ou `::1`, terminando em `/Api/v3`. |
| `BLING_MOCK_TOKEN` | `bling-test-token` | Não vazio, sem quebra de linha. |
| `BLING_CONTRACT_DATA_DIR` | ausente | Se definido, precisa ficar fora de `technical-repository`. |

A suíte recusa qualquer destino fora de loopback antes de enviar requisições.


## Regenerar e conferir

Requer Node.js 20+; os scripts não têm dependências externas.

```bash
node scripts/extract-openapi.mjs
node scripts/verify-slice.mjs
```

Para trabalhar offline ou repetir a extração de uma cópia já baixada:

```bash
node scripts/extract-openapi.mjs --source caminho/para/openapi.json
node scripts/verify-slice.mjs --source caminho/para/openapi.json
```

A extração recusa um snapshot cujo SHA-256 difira do registrado. Se a mudança for intencional, revise as diferenças e repita com `--update-provenance`; o `verify-slice.mjs` então valida o novo hash.

## Observações

- O snapshot oficial lista as operações com a tag `Produtos`, mas a coleção `tags` do documento não declara essa tag (declara apenas variações como `Produtos - Lotes`). O recorte preserva essa inconsistência em vez de corrigi-la.
- `ErrorResponse` no snapshot tem um `required` incompatível com as próprias propriedades. O recorte mantém o original; os testes de erros de negócio validam a estrutura aninhada de `error`, sem alterar o JSON oficial.
- O recorte é evidência de contrato, não runtime: o mock não o carrega para responder requisições.
