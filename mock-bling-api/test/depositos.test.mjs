// Depósitos: listagem, filtros, detalhe, cadastro, alteração e depósito padrão.

import assert from 'node:assert/strict';
import test from 'node:test';

import { api, readDb } from '../test-support/api.mjs';
import { startMockServer } from '../test-support/server.mjs';

function deposito(overrides = {}) {
  return { descricao: 'Depósito Fundos', situacao: 1, padrao: false, desconsiderarSaldo: false, ...overrides };
}

test('lista os depósitos ativos por padrão, com os campos da especificação', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const resposta = await api(server, 'GET', '/depositos');
  assert.equal(resposta.status, 200);
  assert.deepEqual(resposta.body.data, [
    { id: 1, descricao: 'Depósito Geral', situacao: 1, padrao: true, desconsiderarSaldo: false },
    { id: 2, descricao: 'Depósito Loja 2', situacao: 1, padrao: false, desconsiderarSaldo: false },
  ]);
});

test('filtra por descrição e situação e pagina', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const porDescricao = await api(server, 'GET', '/depositos?descricao=geral');
  assert.deepEqual(porDescricao.body.data.map((item) => item.id), [1]);

  const inativos = await api(server, 'GET', '/depositos?situacao=0');
  assert.deepEqual(inativos.body.data, []);

  const pagina2 = await api(server, 'GET', '/depositos?limite=1&pagina=2');
  assert.deepEqual(pagina2.body.data.map((item) => item.id), [2]);

  const invalido = await api(server, 'GET', '/depositos?situacao=3');
  assert.equal(invalido.status, 400);
  assert.equal(invalido.body.error.type, 'VALIDATION_ERROR');
});

test('detalhe responde o depósito ou 404', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const detalhe = await api(server, 'GET', '/depositos/1');
  assert.equal(detalhe.status, 200);
  assert.equal(detalhe.body.data.padrao, true);

  for (const id of ['999', 'abc']) {
    const ausente = await api(server, 'GET', `/depositos/${id}`);
    assert.equal(ausente.status, 404);
    assert.equal(ausente.body.error.type, 'RESOURCE_NOT_FOUND');
  }
});

test('cadastra depósito, e um novo padrão desmarca o anterior', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const criado = await api(server, 'POST', '/depositos', { body: deposito({ padrao: true }) });
  assert.equal(criado.status, 201);
  assert.deepEqual(criado.body, { data: { id: 3 } });

  const lista = await api(server, 'GET', '/depositos');
  assert.deepEqual(lista.body.data.filter((item) => item.padrao).map((item) => item.id), [3]);
});

test('cadastro exige os quatro campos e valida tipos', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const semPadrao = await api(server, 'POST', '/depositos', { body: { descricao: 'X', situacao: 1, desconsiderarSaldo: false } });
  assert.equal(semPadrao.status, 400);
  assert.equal(semPadrao.body.error.type, 'MISSING_REQUIRED_FIELD_ERROR');
  assert.equal(semPadrao.body.error.fields[0].element, 'padrao');

  const situacaoErrada = await api(server, 'POST', '/depositos', { body: deposito({ situacao: 2 }) });
  assert.equal(situacaoErrada.status, 400);
  assert.equal(situacaoErrada.body.error.fields[0].element, 'situacao');

  const db = await readDb(server);
  assert.equal(db.depositos.length, 2, 'cadastro inválido não grava');
});

test('alteração responde id e alertas sem o envelope data, como declara a especificação', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const alterado = await api(server, 'PUT', '/depositos/2', { body: deposito({ descricao: 'Loja 2', situacao: 0 }) });
  assert.equal(alterado.status, 200);
  assert.deepEqual(alterado.body, { id: 2, alertas: [] });

  const inativos = await api(server, 'GET', '/depositos?situacao=0');
  assert.deepEqual(inativos.body.data.map((item) => item.descricao), ['Loja 2']);

  const ausente = await api(server, 'PUT', '/depositos/999', { body: deposito() });
  assert.equal(ausente.status, 404);
});

test('rotas de depósitos exigem token e respeitam a simulação de cota', async (t) => {
  const server = await startMockServer({ env: { BLING_MOCK_QUOTA: 'second' } });
  t.after(() => server.stop());

  const semToken = await api(server, 'GET', '/depositos', { token: null });
  assert.equal(semToken.status, 401);

  const cota = await api(server, 'POST', '/depositos', { body: deposito() });
  assert.equal(cota.status, 429);
  assert.equal(cota.body.error.type, 'TOO_MANY_REQUESTS');
  const db = await readDb(server);
  assert.equal(db.depositos.length, 2, 'falha por cota não grava');
});
