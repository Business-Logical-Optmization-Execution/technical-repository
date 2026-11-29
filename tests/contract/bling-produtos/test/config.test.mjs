import assert from 'node:assert/strict';
import { readFile, readdir, rm, stat } from 'node:fs/promises';
import { isAbsolute, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import test from 'node:test';

import {
  API_PATH_SUFFIX,
  DEFAULT_BASE_URL,
  DEFAULT_TOKEN,
  REPOSITORY_ROOT,
  createTempDataDir,
  loadConfig,
  normalizeBaseUrl,
  normalizeToken,
} from '../src/config.mjs';
import { createClient } from '../src/client.mjs';

const CONTRACT_ROOT = resolve(fileURLToPath(new URL('..', import.meta.url)));

function isInside(child, parent) {
  const rel = relative(parent, child);
  return rel === '' || (!rel.startsWith('..') && !isAbsolute(rel));
}

test('baseURL padrão aponta para loopback na raiz /Api/v3', () => {
  assert.equal(DEFAULT_BASE_URL, 'http://127.0.0.1:3002/Api/v3');
  assert.equal(normalizeBaseUrl(DEFAULT_BASE_URL), DEFAULT_BASE_URL);
});

test('aceita as três formas de loopback e normaliza a barra final', () => {
  assert.equal(normalizeBaseUrl('http://127.0.0.1:3002/Api/v3/'), 'http://127.0.0.1:3002/Api/v3');
  assert.equal(normalizeBaseUrl('http://localhost:3002/Api/v3'), 'http://localhost:3002/Api/v3');
  assert.equal(normalizeBaseUrl('http://[::1]:3002/Api/v3'), 'http://[::1]:3002/Api/v3');
  assert.equal(normalizeBaseUrl('https://127.0.0.1/Api/v3'), 'https://127.0.0.1/Api/v3');
});

test('recusa destinos fora de loopback', () => {
  for (const baseUrl of [
    'https://api.bling.com.br/Api/v3',
    'https://developer.bling.com.br/api/bling',
    'http://192.168.0.10:3002/Api/v3',
    'http://example.com/Api/v3',
    'http://0.0.0.0:3002/Api/v3',
    'http://127.0.0.1.example.com/Api/v3',
  ]) {
    assert.throws(() => normalizeBaseUrl(baseUrl), /loopback/i, baseUrl);
  }
});

test('recusa protocolo, credenciais, caminho e URL inválidos', () => {
  assert.throws(() => normalizeBaseUrl('ftp://127.0.0.1/Api/v3'), /Protocolo/i);
  assert.throws(() => normalizeBaseUrl('http://usuario:senha@127.0.0.1/Api/v3'), /credenciais/i);
  assert.throws(() => normalizeBaseUrl('http://127.0.0.1:3002'), new RegExp(API_PATH_SUFFIX));
  assert.throws(() => normalizeBaseUrl('nao-e-url'), /inválida/i);
  assert.throws(() => normalizeBaseUrl('   '), /vazia/i);
});

test('configuração padrão não cria diretório e usa token de teste', () => {
  const config = loadConfig({});
  assert.equal(config.baseUrl, DEFAULT_BASE_URL);
  assert.equal(config.token, DEFAULT_TOKEN);
  assert.equal(config.dataDir, null);
});

test('token vazio ou com quebra de linha é recusado', () => {
  assert.throws(() => normalizeToken(''), /vazio/i);
  assert.throws(() => normalizeToken('  '), /vazio/i);
  assert.throws(() => normalizeToken('abc\ndef'), /quebra de linha/i);
});

test('ambiente pode apontar baseURL de loopback e diretório temporário externo', async (t) => {
  const dataDir = await createTempDataDir('bling-produtos-config-');
  t.after(() => rm(dataDir, { recursive: true, force: true }));

  const config = loadConfig({
    BLING_MOCK_BASE_URL: 'http://localhost:3999/Api/v3/',
    BLING_MOCK_TOKEN: ' outro-token ',
    BLING_CONTRACT_DATA_DIR: dataDir,
  });
  assert.equal(config.baseUrl, 'http://localhost:3999/Api/v3');
  assert.equal(config.token, 'outro-token');
  assert.equal(config.dataDir, resolve(dataDir));
});

test('base de dados dentro do repositório é recusada', () => {
  assert.throws(
    () => loadConfig({ BLING_CONTRACT_DATA_DIR: join(REPOSITORY_ROOT, 'frontend', 'mock') }),
    /dentro do repositório/i,
  );
  assert.throws(
    () => loadConfig({ BLING_CONTRACT_DATA_DIR: REPOSITORY_ROOT }),
    /dentro do repositório/i,
  );
});

test('ambiente com destino remoto é recusado pela configuração da suíte', () => {
  assert.throws(
    () => loadConfig({ BLING_MOCK_BASE_URL: 'https://api.bling.com.br/Api/v3' }),
    /loopback/i,
  );
});

test('cliente Axios envia Bearer e não lança em status de erro', () => {
  const client = createClient({ config: loadConfig({}) });
  assert.equal(client.defaults.baseURL, DEFAULT_BASE_URL);
  assert.equal(client.defaults.timeout, 10_000);
  const authorization =
    typeof client.defaults.headers.get === 'function'
      ? client.defaults.headers.get('Authorization')
      : client.defaults.headers.Authorization;
  assert.equal(authorization, `Bearer ${DEFAULT_TOKEN}`);
  assert.equal(client.defaults.validateStatus(400), true);
  assert.equal(client.defaults.validateStatus(500), true);
});

test('cliente recusa sobrescrita de baseURL para fora de loopback', () => {
  assert.throws(
    () => createClient({ baseUrl: 'https://api.bling.com.br/Api/v3' }),
    /loopback/i,
  );
  assert.throws(() => createClient({ token: ' ' }), /vazio/i);
});

test('diretórios temporários são criados fora do repositório e são distintos', async (t) => {
  const first = await createTempDataDir('bling-produtos-teste-');
  const second = await createTempDataDir('bling-produtos-teste-');
  t.after(() => Promise.all([
    rm(first, { recursive: true, force: true }),
    rm(second, { recursive: true, force: true }),
  ]));

  assert.notEqual(first, second);
  assert.ok((await stat(first)).isDirectory());
  assert.equal(isInside(resolve(first), REPOSITORY_ROOT), false);
  assert.equal(isInside(resolve(second), REPOSITORY_ROOT), false);
});

test('instalação é independente do frontend', async () => {
  const packageJson = JSON.parse(await readFile(join(CONTRACT_ROOT, 'package.json'), 'utf8'));
  assert.equal(packageJson.private, true);
  assert.equal(packageJson.dependencies.axios !== undefined, true);
  assert.equal(packageJson.workspaces, undefined);

  const resolved = import.meta.resolve('axios');
  assert.match(resolved, /\/bling-produtos\/node_modules\/axios\//);

  for (const directory of ['src', 'scripts', 'test']) {
    const files = await readdir(join(CONTRACT_ROOT, directory), { recursive: true });
    for (const file of files) {
      if (!/\.(mjs|cjs|js|json)$/.test(file)) continue;
      const content = await readFile(join(CONTRACT_ROOT, directory, file), 'utf8');
      assert.doesNotMatch(content, /\.\.\/+frontend|technical-repository[\\/]frontend/i,
        `${directory}/${file} referencia o frontend`);
    }
  }
});
