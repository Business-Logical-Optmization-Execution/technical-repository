// Fornecedor do produto: aparece no detalhe (DTO completo) e não na listagem (DTO de resumo).

import assert from 'node:assert/strict';
import test from 'node:test';

import { api } from '../test-support/api.mjs';
import { startMockServer } from '../test-support/server.mjs';

const BROCA_3 = 6423817751;
const CHAVE = 6423817758;

test('detalhe traz o fornecedor no formato ProdutoFornecedorDTO; lista não traz', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const detalhe = await api(server, 'GET', `/produtos/${BROCA_3}`);
  assert.deepEqual(detalhe.body.data.fornecedor, {
    id: 9001,
    contato: { id: 501, nome: 'Distribuidora Paulista de Ferragens' },
    codigo: 'DIST-000101',
    precoCusto: 6.5,
    precoCompra: 6.5,
  });

  const semFornecedor = await api(server, 'GET', `/produtos/${CHAVE}`);
  assert.equal(semFornecedor.body.data.fornecedor, undefined);

  const lista = await api(server, 'GET', '/produtos?criterio=5');
  for (const produto of lista.body.data) {
    assert.equal('fornecedor' in produto, false, `lista não deve expor fornecedor (${produto.id})`);
  }
});
