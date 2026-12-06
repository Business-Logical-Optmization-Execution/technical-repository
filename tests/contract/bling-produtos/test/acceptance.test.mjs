import assert from 'node:assert/strict';
import { spawn } from 'node:child_process';
import { mkdtemp, readFile, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import test from 'node:test';
import { fileURLToPath } from 'node:url';

import axios from 'axios';

import { createClient } from '../src/client.mjs';

const CONTRACT_ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const REPO_ROOT = resolve(CONTRACT_ROOT, '..', '..', '..', '..');
const MOCK_ROOT = resolve(REPO_ROOT, 'technical-repository', 'mock-bling-api');
const MOCK_SERVER = join(MOCK_ROOT, 'src', 'server.mjs');
const SEED_PATH = join(MOCK_ROOT, 'db.seed.json');

async function startMock({ dbPath, env = {}, cleanup = true } = {}) {
  const dataDir = dbPath ? dirname(dbPath) : await mkdtemp(join(tmpdir(), 'bling-contract-'));
  const finalDbPath = dbPath ?? join(dataDir, 'db.json');

  const child = spawn(process.execPath, [MOCK_SERVER], {
    cwd: MOCK_ROOT,
    env: {
      ...process.env,
      BLING_MOCK_PORT: '0',
      BLING_MOCK_HOST: '127.0.0.1',
      BLING_MOCK_DB_PATH: finalDbPath,
      ...env,
    },
    stdio: ['ignore', 'pipe', 'pipe'],
  });

  let stdout = '';
  let stderr = '';
  const info = await new Promise((resolveInfo, rejectInfo) => {
    const timer = setTimeout(
      () => rejectInfo(new Error(`Timeout aguardando mock.\nstdout:\n${stdout}\nstderr:\n${stderr}`)),
      12_000,
    );

    child.stdout.setEncoding('utf8');
    child.stderr.setEncoding('utf8');

    child.stdout.on('data', (chunk) => {
      stdout += chunk;
      let idx = stdout.indexOf('\n');
      while (idx >= 0) {
        const line = stdout.slice(0, idx).trim();
        stdout = stdout.slice(idx + 1);
        idx = stdout.indexOf('\n');
        if (!line) continue;
        try {
          const event = JSON.parse(line);
          if (event.event === 'listening') {
            clearTimeout(timer);
            resolveInfo(event);
          }
        } catch {
          // ignora logs não JSON
        }
      }
    });

    child.stderr.on('data', (chunk) => {
      stderr += chunk;
    });

    child.on('exit', (code) => {
      clearTimeout(timer);
      rejectInfo(new Error(`Mock encerrou com código ${code}.\nstderr:\n${stderr}`));
    });
  });

  return {
    info,
    child,
    dataDir,
    dbPath: finalDbPath,
    baseUrl: `http://127.0.0.1:${info.port}/Api/v3`,
    async stop() {
      if (child.exitCode === null) {
        await new Promise((resolveExit) => {
          child.once('exit', resolveExit);
          child.kill('SIGTERM');
          setTimeout(() => child.kill('SIGKILL'), 3_000).unref();
        });
      }
      if (cleanup) await rm(dataDir, { recursive: true, force: true });
    },
  };
}

function query(ids) {
  const params = new URLSearchParams();
  for (const id of ids) params.append('idsProdutos[]', String(id));
  return params.toString();
}

test('fluxo Axios ponta a ponta (6.1): cria, altera, inativa, reinicia e exclui', async (t) => {
  const seedAntes = await readFile(SEED_PATH, 'utf8');

  const primeiro = await startMock({ cleanup: false });
  const dbPath = primeiro.dbPath;
  const dataDir = primeiro.dataDir;
  t.after(() => rm(dataDir, { recursive: true, force: true }));

  const client1 = createClient({ baseUrl: primeiro.baseUrl, token: 'bling-test-token' });

  const p1 = await client1.post('/produtos', {
    nome: 'Broca Axios 10 mm',
    codigo: '000961',
    tipo: 'P',
    formato: 'S',
    situacao: 'A',
    preco: 31,
  });
  const p2 = await client1.post('/produtos', {
    nome: 'Broca Axios 12 mm',
    codigo: '000962',
    tipo: 'P',
    formato: 'S',
    situacao: 'A',
    preco: 39,
  });

  assert.equal(p1.status, 201);
  assert.equal(p2.status, 201);
  const ids = [p1.data.data.id, p2.data.data.id];

  const patch = await client1.patch(`/produtos/${ids[0]}`, { preco: 35.5 });
  assert.equal(patch.status, 200);

  const loteInativar = await client1.post('/produtos/situacoes', {
    idsProdutos: ids,
    situacao: 'I',
  });
  assert.equal(loteInativar.status, 204);

  await primeiro.stop();

  const segundo = await startMock({ dbPath, cleanup: false });
  t.after(() => segundo.stop());
  const client2 = createClient({ baseUrl: segundo.baseUrl, token: 'bling-test-token' });

  const inativos = await client2.get(`/produtos?criterio=3&filtroSaldoEstoque=0&${query(ids)}`);
  assert.equal(inativos.status, 200);
  assert.deepEqual(inativos.data.data.map((p) => p.id).sort((a, b) => a - b), [...ids].sort((a, b) => a - b));

  const excluir = await client2.delete(`/produtos?${query(ids)}`);
  assert.equal(excluir.status, 204);

  const todos = await client2.get(`/produtos?criterio=5&filtroSaldoEstoque=0&${query(ids)}`);
  assert.equal(todos.status, 200);
  assert.deepEqual(todos.data.data.map((p) => p.id).sort((a, b) => a - b), [...ids].sort((a, b) => a - b));

  const detalhe = await client2.get(`/produtos/${ids[0]}`);
  assert.equal(detalhe.status, 404);

  const seedDepois = await readFile(SEED_PATH, 'utf8');
  assert.equal(seedDepois, seedAntes);
});

test('matriz das 9 operações e cenários de guias/hipóteses (6.2)', async (t) => {
  const server = await startMock();
  t.after(() => server.stop());

  const client = createClient({ baseUrl: server.baseUrl, token: 'bling-test-token' });

  const created = await client.post('/produtos', {
    nome: 'Matriz Produto',
    codigo: '000970',
    tipo: 'P',
    formato: 'S',
    situacao: 'A',
    preco: 50,
  });
  const id = created.data.data.id;

  const snapshot = {
    'GET /produtos': await client.get('/produtos?idsProdutos[]=' + id + '&filtroSaldoEstoque=0'),
    'GET /produtos/{idProduto}': await client.get(`/produtos/${id}`),
    'POST /produtos': created,
    'PUT /produtos/{idProduto}': await client.put(`/produtos/${id}`, {
      nome: 'Matriz Produto v2',
      tipo: 'P',
      formato: 'S',
      situacao: 'A',
      preco: 52,
    }),
    'PATCH /produtos/{idProduto}': await client.patch(`/produtos/${id}`, { preco: 55 }),
    'PATCH /produtos/{idProduto}/situacoes': await client.patch(`/produtos/${id}/situacoes`, { situacao: 'I' }),
    'POST /produtos/situacoes': await client.post('/produtos/situacoes', {
      idsProdutos: [id, 999999],
      situacao: 'A',
    }),
    'DELETE /produtos': await client.delete(`/produtos?idsProdutos[]=${id}&idsProdutos[]=999999`),
    'DELETE /produtos/{idProduto}': await client.delete('/produtos/6423817751'),
  };

  assert.equal(snapshot['GET /produtos'].status, 200);
  assert.equal(snapshot['GET /produtos/{idProduto}'].status, 200);
  assert.equal(snapshot['POST /produtos'].status, 201);
  assert.equal(snapshot['PUT /produtos/{idProduto}'].status, 200);
  assert.equal(snapshot['PATCH /produtos/{idProduto}'].status, 200);
  assert.equal(snapshot['PATCH /produtos/{idProduto}/situacoes'].status, 204);
  assert.equal(snapshot['POST /produtos/situacoes'].status, 200);
  assert.equal(snapshot['DELETE /produtos'].status, 200);
  assert.equal(snapshot['DELETE /produtos/{idProduto}'].status, 204);

  const guiado400 = await client.get(
    '/produtos?dataInclusaoInicial=2024-06-01%2012:00:00&dataInclusaoFinal=2025-06-02%2012:00:00',
  );
  assert.equal(guiado400.status, 400);
  assert.equal(guiado400.data.error.type, 'VALIDATION_ERROR');

  const oauth401 = await axios.get(`${server.baseUrl}/produtos`, {
    headers: { Authorization: 'Bearer token-invalido' },
    validateStatus: () => true,
  });
  assert.equal(oauth401.status, 401);
  assert.equal(oauth401.data.error.type, 'invalid_token');

  const oauth401Missing = await axios.get(`${server.baseUrl}/produtos`, {
    validateStatus: () => true,
  });
  assert.equal(oauth401Missing.status, 401);
  assert.equal(oauth401Missing.data.error.type, 'invalid_request');

  const semEscopo = await startMock({ env: { BLING_MOCK_DENIED_OPERATIONS: 'POST /produtos' } });
  t.after(() => semEscopo.stop());
  const clientSemEscopo = createClient({ baseUrl: semEscopo.baseUrl, token: 'bling-test-token' });
  const oauth403 = await clientSemEscopo.post('/produtos', {
    nome: 'Sem escopo',
    codigo: '000971',
    tipo: 'P',
    formato: 'S',
    situacao: 'A',
  });
  assert.equal(oauth403.status, 403);
  assert.equal(oauth403.data.error.type, 'insufficient_scope');

  const cota = await startMock({ env: { BLING_MOCK_QUOTA: 'second' } });
  t.after(() => cota.stop());
  const clientCota = createClient({ baseUrl: cota.baseUrl, token: 'bling-test-token' });
  const quota429 = await clientCota.post('/produtos', {
    nome: 'Com cota',
    codigo: '000972',
    tipo: 'P',
    formato: 'S',
    situacao: 'A',
  });
  assert.equal(quota429.status, 429);
  assert.equal(quota429.data.error.type, 'TOO_MANY_REQUESTS');

  const hipotesePutId = await client.put('/produtos/999999999', {
    nome: 'Inexistente',
    tipo: 'P',
    formato: 'S',
    situacao: 'A',
  });
  assert.equal(hipotesePutId.status, 400);

  const hipoteseDetalheExcluido = await client.get('/produtos/6423817751');
  assert.equal(hipoteseDetalheExcluido.status, 404);

  const categorias = {
    snapshot: Object.fromEntries(Object.entries(snapshot).map(([chave, resp]) => [chave, resp.status])),
    guiasChangelog: {
      periodo400: guiado400.status,
      oauthInvalidToken: oauth401.status,
      oauthMissingHeader: oauth401Missing.status,
      oauthInsufficientScope: oauth403.status,
      quota429: quota429.status,
    },
    hipotesesLocais: {
      putIdInexistente: hipotesePutId.status,
      detalheExcluido: hipoteseDetalheExcluido.status,
    },
  };

  assert.deepEqual(categorias.snapshot, {
    'GET /produtos': 200,
    'GET /produtos/{idProduto}': 200,
    'POST /produtos': 201,
    'PUT /produtos/{idProduto}': 200,
    'PATCH /produtos/{idProduto}': 200,
    'PATCH /produtos/{idProduto}/situacoes': 204,
    'POST /produtos/situacoes': 200,
    'DELETE /produtos': 200,
    'DELETE /produtos/{idProduto}': 204,
  });
  assert.deepEqual(categorias.guiasChangelog, {
    periodo400: 400,
    oauthInvalidToken: 401,
    oauthMissingHeader: 401,
    oauthInsufficientScope: 403,
    quota429: 429,
  });
  assert.deepEqual(categorias.hipotesesLocais, {
    putIdInexistente: 400,
    detalheExcluido: 404,
  });
});

test('foto gravada em midia aparece em imagemURL na releitura (6.3)', async (t) => {
  const server = await startMock();
  t.after(() => server.stop());

  const client = createClient({ baseUrl: server.baseUrl, token: 'bling-test-token' });
  const primeira = 'https://exemplo.local/imagens/trena.jpg';
  const criado = await client.post('/produtos', {
    nome: 'Trena com foto',
    codigo: '000980',
    tipo: 'P',
    formato: 'S',
    situacao: 'A',
    midia: { imagens: { imagensURL: [{ link: primeira }] } },
  });
  assert.equal(criado.status, 201);
  const id = criado.data.data.id;

  const detalhe = await client.get(`/produtos/${id}`);
  assert.equal(detalhe.status, 200);
  assert.equal(detalhe.data.data.imagemURL, primeira);

  const segunda = 'https://exemplo.local/imagens/trena-2.jpg';
  const patch = await client.patch(`/produtos/${id}`, {
    midia: { imagens: { imagensURL: [{ link: segunda }] } },
  });
  assert.equal(patch.status, 200);

  const relido = await client.get(`/produtos/${id}`);
  assert.equal(relido.status, 200);
  assert.equal(relido.data.data.imagemURL, segunda);
});
