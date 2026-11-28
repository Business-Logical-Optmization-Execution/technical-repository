import assert from 'node:assert/strict';
import { isAbsolute, join } from 'node:path';
import test from 'node:test';

import {
  DEFAULT_DB_PATH,
  DEFAULT_HOST,
  DEFAULT_PORT,
  DEFAULT_TOKEN,
  PACKAGE_ROOT,
  loadConfig,
} from '../src/config.mjs';

test('padrões apontam para loopback e para db.json do próprio pacote', () => {
  const config = loadConfig({});
  assert.equal(config.port, DEFAULT_PORT);
  assert.equal(config.host, DEFAULT_HOST);
  assert.equal(config.token, DEFAULT_TOKEN);
  assert.equal(config.dbPath, DEFAULT_DB_PATH);
  assert.equal(config.dbPath, join(PACKAGE_ROOT, 'db.json'));
  assert.equal(config.packageRoot, PACKAGE_ROOT);
});

test('porta 0 é aceita para testes e portas inválidas são recusadas', () => {
  assert.equal(loadConfig({ BLING_MOCK_PORT: '0' }).port, 0);
  assert.equal(loadConfig({ BLING_MOCK_PORT: '3002' }).port, 3002);
  for (const value of ['-1', '65536', '3002.5', 'abc', '']) {
    assert.throws(() => loadConfig({ BLING_MOCK_PORT: value }), /Porta inválida/i, value);
  }
});

test('caminho de dados é resolvido para absoluto', () => {
  const relativePath = join('dados', 'teste.json');
  const config = loadConfig({ BLING_MOCK_DB_PATH: relativePath });
  assert.equal(config.dbPath, join(PACKAGE_ROOT, relativePath));
  assert.equal(isAbsolute(config.dbPath), true);
  assert.equal(isAbsolute(loadConfig({ BLING_MOCK_DB_PATH: join('outro', 'db.json') }).dbPath), true);
});

test('host vazio volta ao padrão e token vazio é recusado', () => {
  assert.equal(loadConfig({ BLING_MOCK_HOST: '  ' }).host, DEFAULT_HOST);
  assert.equal(loadConfig({ BLING_MOCK_HOST: '0.0.0.0' }).host, '0.0.0.0');
  assert.throws(() => loadConfig({ BLING_MOCK_TOKEN: ' ' }), /vazio/i);
  assert.throws(() => loadConfig({ BLING_MOCK_TOKEN: 'a\nb' }), /quebra de linha/i);
});

test('operações negáveis são validadas e a cota aceita off, second e day', () => {
  assert.deepEqual([...loadConfig({}).deniedOperations], []);
  assert.deepEqual(
    [...loadConfig({ BLING_MOCK_DENIED_OPERATIONS: 'POST /produtos, PATCH /produtos/{idProduto}' }).deniedOperations],
    ['POST /produtos', 'PATCH /produtos/{idProduto}'],
  );
  assert.throws(
    () => loadConfig({ BLING_MOCK_DENIED_OPERATIONS: 'GET /produtos' }),
    /não pode ser negada/i,
  );

  assert.deepEqual(loadConfig({}).quota, { mode: 'off', limit: null, period: null });
  assert.deepEqual(loadConfig({ BLING_MOCK_QUOTA: 'off' }).quota, {
    mode: 'off',
    limit: null,
    period: null,
  });
  assert.deepEqual(loadConfig({ BLING_MOCK_QUOTA: 'second' }).quota, {
    mode: 'second',
    limit: 3,
    period: 'second',
  });
  assert.deepEqual(loadConfig({ BLING_MOCK_QUOTA: 'DAY' }).quota, {
    mode: 'day',
    limit: 120000,
    period: 'day',
  });
  assert.throws(() => loadConfig({ BLING_MOCK_QUOTA: 'hour' }), /Cota inválida/i);
});
