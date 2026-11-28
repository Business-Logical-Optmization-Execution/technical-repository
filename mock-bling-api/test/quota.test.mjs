// Cota simulada por configuração: resposta 429 sem contador, espera ou carga.

import assert from 'node:assert/strict';
import { rm } from 'node:fs/promises';
import test from 'node:test';

import { api, produtoValido, readDb } from '../test-support/api.mjs';
import { startMockServer } from '../test-support/server.mjs';

async function abrirComCota(mode) {
  return startMockServer({ env: { BLING_MOCK_QUOTA: mode }, cleanup: false });
}

test('modo second responde 429 com limite 3 sem gravar', async (t) => {
  const server = await abrirComCota('second');
  t.after(async () => {
    await server.stop();
    await rm(server.dataDir, { recursive: true, force: true });
  });

  const antes = await readDb(server);
  const response = await api(server, 'POST', '/produtos', { body: produtoValido() });

  assert.equal(response.status, 429);
  assert.equal(response.body.error.type, 'TOO_MANY_REQUESTS');
  assert.equal(response.body.error.limit, 3);
  assert.equal(response.body.error.period, 'second');
  assert.ok(response.body.error.message.length > 0);
  assert.ok(response.body.error.description.length > 0);
  assert.deepEqual(await readDb(server), antes);
});

test('modo day responde 429 com limite 120000 sem gravar', async (t) => {
  const server = await abrirComCota('day');
  t.after(async () => {
    await server.stop();
    await rm(server.dataDir, { recursive: true, force: true });
  });

  const antes = await readDb(server);
  const response = await api(server, 'POST', '/produtos', { body: produtoValido() });

  assert.equal(response.status, 429);
  assert.equal(response.body.error.type, 'TOO_MANY_REQUESTS');
  assert.equal(response.body.error.limit, 120000);
  assert.equal(response.body.error.period, 'day');
  assert.deepEqual(await readDb(server), antes);
});

test('cota vem depois de autenticação e escopo', async (t) => {
  const server = await startMockServer({
    env: { BLING_MOCK_QUOTA: 'day', BLING_MOCK_DENIED_OPERATIONS: 'POST /produtos' },
    cleanup: false,
  });
  t.after(async () => {
    await server.stop();
    await rm(server.dataDir, { recursive: true, force: true });
  });

  const semToken = await api(server, 'POST', '/produtos', { token: null, body: produtoValido() });
  assert.equal(semToken.status, 401);
  assert.equal(semToken.body.error.type, 'invalid_request');

  const negado = await api(server, 'POST', '/produtos', { body: produtoValido() });
  assert.equal(negado.status, 403);
  assert.equal(negado.body.error.type, 'insufficient_scope');

  const lista = await api(server, 'GET', '/produtos');
  assert.equal(lista.status, 429);
});

test('reabrir a base no modo padrão permite reenviar a escrita', async (t) => {
  const primeiro = await startMockServer({ env: { BLING_MOCK_QUOTA: 'second' }, cleanup: false });
  const dbPath = primeiro.dbPath;
  const dataDir = primeiro.dataDir;
  t.after(() => rm(dataDir, { recursive: true, force: true }));

  const falha = await api(primeiro, 'POST', '/produtos', {
    body: produtoValido({ nome: 'Broca após cota', codigo: '000950' }),
  });
  assert.equal(falha.status, 429);
  const antes = await readDb(primeiro);
  assert.equal(antes.produtos.some((produto) => produto.codigo === '000950'), false);
  await primeiro.stop();

  const segundo = await startMockServer({ dbPath, dataDir, cleanup: false });
  t.after(() => segundo.stop());

  const sucesso = await api(segundo, 'POST', '/produtos', {
    body: produtoValido({ nome: 'Broca após cota', codigo: '000950' }),
  });
  assert.equal(sucesso.status, 201);
  assert.equal(Number.isSafeInteger(sucesso.body.data.id), true);

  const lista = await api(segundo, 'GET', '/produtos?codigos[]=000950&filtroSaldoEstoque=0');
  assert.equal(lista.status, 200);
  assert.equal(lista.body.data.length, 1);
  assert.equal(lista.body.data[0].id, sucesso.body.data.id);
});
