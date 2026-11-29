import assert from 'node:assert/strict';
import { readFile, readdir } from 'node:fs/promises';
import { join } from 'node:path';
import test from 'node:test';

import { PACKAGE_ROOT, startMockServer } from '../test-support/server.mjs';

test('inicia sozinho, cria a base configurada e responde em /health', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  assert.equal(server.info.event, 'listening');
  assert.ok(Number.isInteger(server.info.port) && server.info.port > 0);
  assert.equal(server.info.dbCreated, true);
  assert.equal(server.info.dbPath, server.dbPath);

  const health = await fetch(`${server.baseUrl}/health`);
  assert.equal(health.status, 200);
  assert.deepEqual(await health.json(), { status: 'ok' });

  const db = JSON.parse(await readFile(server.dbPath, 'utf8'));
  const seed = JSON.parse(await readFile(join(PACKAGE_ROOT, 'db.seed.json'), 'utf8'));
  assert.deepEqual(db, seed);
});

test('não expõe /db nem o CRUD genérico do JSON Server', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  for (const path of ['/db', '/db/produtos', '/produtos']) {
    const response = await fetch(`${server.baseUrl}${path}`);
    assert.equal(response.status, 404, path);
    const body = await response.json();
    assert.equal(body.error.type, 'RESOURCE_NOT_FOUND', path);
    assert.equal(body.produtos, undefined, path);
  }

  const writeAttempt = await fetch(`${server.baseUrl}/db`, {
    method: 'POST',
    headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ produtos: [{ id: 1 }] }),
  });
  assert.equal(writeAttempt.status, 404);
});

test('porta e caminho de dados são configuráveis', async (t) => {
  const server = await startMockServer({
    dbSubdir: 'dados',
    dbFileName: 'outra-base.json',
  });
  t.after(() => server.stop());

  assert.ok(server.info.port > 0);
  assert.ok(server.dbPath.endsWith(join('dados', 'outra-base.json')));
  assert.equal(server.info.dbPath, server.dbPath);

  const response = await fetch(`${server.baseUrl}/health`);
  assert.equal(response.status, 200);
});

test('instalação é independente do Portal, do frontend e da suíte de contrato', async () => {
  const packageJson = JSON.parse(await readFile(join(PACKAGE_ROOT, 'package.json'), 'utf8'));
  assert.equal(packageJson.private, true);
  assert.equal(packageJson.dependencies['json-server'], '0.17.4');
  assert.equal(packageJson.dependencies.express !== undefined, true);
  assert.equal(packageJson.workspaces, undefined);
  assert.match(import.meta.resolve('json-server'), /mock-bling-api\/node_modules\/json-server\//);

  const files = await readdir(join(PACKAGE_ROOT, 'src'), { recursive: true });
  for (const file of files) {
    if (!/\.(mjs|cjs|js)$/.test(file)) continue;
    const content = await readFile(join(PACKAGE_ROOT, 'src', file), 'utf8');
    assert.doesNotMatch(
      content,
      /\.\.\/+frontend|\.\.\/+backend|tests[\\/]contract|portal-ottimos/i,
      `src/${file} referencia outro projeto`,
    );
  }
});
