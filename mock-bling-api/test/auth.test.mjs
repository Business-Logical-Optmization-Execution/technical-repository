// Autenticação e negação de escopo por configuração.

import assert from 'node:assert/strict';
import test from 'node:test';

import { api, readDb } from '../test-support/api.mjs';
import { TEST_TOKEN, startMockServer } from '../test-support/server.mjs';

test('sem cabeçalho Authorization responde 401 invalid_request', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const response = await api(server, 'GET', '/produtos', { token: null });
  assert.equal(response.status, 401);
  assert.equal(response.body.error.type, 'invalid_request');
  assert.equal(typeof response.body.error.message, 'string');
  assert.ok(response.body.error.message.length > 0);
  assert.equal(typeof response.body.error.description, 'string');
  assert.ok(response.body.error.description.length > 0);
});

test('cabeçalho malformado responde 401 invalid_request', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  for (const header of ['Token abc', 'Bearer', 'Bearer ', 'Basic abc']) {
    const response = await api(server, 'GET', '/produtos', {
      token: null,
      headers: { authorization: header },
    });
    assert.equal(response.status, 401, header);
    assert.equal(response.body.error.type, 'invalid_request', header);
  }
});

test('Bearer inválido responde 401 invalid_token', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const response = await api(server, 'GET', '/produtos', { token: 'outro-token' });
  assert.equal(response.status, 401);
  assert.equal(response.body.error.type, 'invalid_token');
  assert.ok(response.body.error.message.length > 0);
  assert.ok(response.body.error.description.length > 0);
});

test('Bearer válido acessa as operações liberadas', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const response = await api(server, 'GET', '/produtos');
  assert.equal(response.status, 200);
  assert.ok(Array.isArray(response.body.data));
});

test('escopo negado responde 403 insufficient_scope sem mutação', async (t) => {
  const operacoes = [
    ['GET /produtos/{idProduto}', 'GET', '/produtos/6423817751'],
    ['POST /produtos', 'POST', '/produtos', { nome: 'Negado', tipo: 'P', formato: 'S', situacao: 'A' }],
    ['PUT /produtos/{idProduto}', 'PUT', '/produtos/6423817751', { nome: 'Negado', tipo: 'P', formato: 'S', situacao: 'A' }],
    ['PATCH /produtos/{idProduto}', 'PATCH', '/produtos/6423817751', { preco: 1 }],
  ];

  for (const [operacao, method, path, body] of operacoes) {
    const server = await startMockServer({ env: { BLING_MOCK_DENIED_OPERATIONS: operacao } });
    t.after(() => server.stop());

    const antes = await readDb(server);
    const response = await api(server, method, path, { body });
    assert.equal(response.status, 403, operacao);
    assert.equal(response.body.error.type, 'insufficient_scope', operacao);
    assert.ok(response.body.error.message.length > 0, operacao);
    assert.ok(response.body.error.description.includes(operacao), operacao);
    assert.deepEqual(await readDb(server), antes, operacao);
  }
});

test('negar escopo não afeta as demais operações', async (t) => {
  const server = await startMockServer({
    env: { BLING_MOCK_DENIED_OPERATIONS: 'POST /produtos,GET /produtos/{idProduto}' },
  });
  t.after(() => server.stop());

  const lista = await api(server, 'GET', '/produtos');
  assert.equal(lista.status, 200);

  const detalhe = await api(server, 'GET', '/produtos/6423817751');
  assert.equal(detalhe.status, 403);

  const patch = await api(server, 'PATCH', '/produtos/6423817751', { body: { preco: 13 } });
  assert.equal(patch.status, 200);
});
