// Seed de ferragens: forma esperada, inicialização, preservação e restauração.

import assert from 'node:assert/strict';
import { execFile } from 'node:child_process';
import { mkdtemp, readFile, rm, writeFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';
import { promisify } from 'node:util';

import { PACKAGE_ROOT, startMockServer } from '../test-support/server.mjs';

const execFileAsync = promisify(execFile);
const SEED_PATH = join(PACKAGE_ROOT, 'db.seed.json');

async function readSeed() {
  return JSON.parse(await readFile(SEED_PATH, 'utf8'));
}

test('seed tem IDs numéricos, códigos com zero inicial e saldos em dois depósitos', async () => {
  const seed = await readSeed();
  assert.ok(Array.isArray(seed.produtos));
  assert.ok(seed.produtos.length >= 3);

  const ids = new Set();
  const situacoes = new Set();
  const categorias = new Set();
  const lojas = new Set();
  const saldosTotais = new Set();

  for (const produto of seed.produtos) {
    assert.equal(Number.isSafeInteger(produto.id), true, `id de ${produto.nome}`);
    assert.ok(produto.id > 0);
    assert.equal(ids.has(produto.id), false, `id duplicado: ${produto.id}`);
    ids.add(produto.id);

    assert.equal(typeof produto.codigo, 'string');
    assert.match(produto.codigo, /^0\d+$/, `SKU com zero inicial: ${produto.codigo}`);
    assert.equal(typeof produto.gtin, 'string');
    assert.match(produto.gtin, /^0\d+$/, `GTIN com zero inicial: ${produto.gtin}`);

    assert.equal(produto.tipo, 'P');
    assert.equal(produto.formato, 'S');
    situacoes.add(produto.situacao);
    assert.match(produto.dataInclusao, /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/);
    assert.match(produto.dataAlteracao, /^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/);

    assert.equal(Number.isInteger(produto.categoria?.id), true);
    categorias.add(produto.categoria.id);

    assert.ok(Array.isArray(produto._local?.lojas));
    for (const loja of produto._local.lojas) lojas.add(loja);

    const saldos = produto._local?.saldos ?? {};
    assert.deepEqual(Object.keys(saldos).sort(), ['1', '2'], `depósitos de ${produto.nome}`);
    const total = Object.values(saldos).reduce((sum, value) => sum + Number(value), 0);
    saldosTotais.add(Math.sign(total));
  }

  assert.deepEqual([...situacoes].sort(), ['A', 'I']);
  assert.ok(categorias.size >= 2);
  assert.deepEqual([...lojas].sort((a, b) => a - b), [1, 2]);
  assert.deepEqual([...saldosTotais].sort((a, b) => a - b), [-1, 0, 1]);
  assert.ok(seed.produtos.some((produto) => produto._local.excluido === true));
});

test('base ausente é inicializada com o seed', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  assert.equal(server.info.dbCreated, true);
  assert.deepEqual(JSON.parse(await readFile(server.dbPath, 'utf8')), await readSeed());
});

test('base existente não é sobrescrita na inicialização', async (t) => {
  const dataDir = await mkdtemp(join(tmpdir(), 'bling-mock-existente-'));
  const dbPath = join(dataDir, 'db.json');
  const existente = {
    produtos: [
      {
        id: 7,
        nome: 'Produto preservado',
        codigo: '000007',
        tipo: 'P',
        formato: 'S',
        situacao: 'A',
        _local: { excluido: false, lojas: [], saldos: {} },
      },
    ],
  };
  await writeFile(dbPath, `${JSON.stringify(existente, null, 2)}\n`, 'utf8');

  const server = await startMockServer({ dbPath, dataDir });
  t.after(() => server.stop());

  assert.equal(server.info.dbCreated, false);
  assert.deepEqual(JSON.parse(await readFile(dbPath, 'utf8')), existente);
});

test('restauração explícita repõe o seed com o processo parado', async (t) => {
  const dataDir = await mkdtemp(join(tmpdir(), 'bling-mock-reset-'));
  t.after(() => rm(dataDir, { recursive: true, force: true }));
  const dbPath = join(dataDir, 'dados', 'db.json');

  await writeFile(join(dataDir, 'marcador.txt'), 'x', 'utf8');
  await execFileAsync(process.execPath, [join(PACKAGE_ROOT, 'scripts', 'reset-db.mjs')], {
    cwd: PACKAGE_ROOT,
    env: { ...process.env, BLING_MOCK_DB_PATH: dbPath },
  });

  assert.deepEqual(JSON.parse(await readFile(dbPath, 'utf8')), await readSeed());
});
