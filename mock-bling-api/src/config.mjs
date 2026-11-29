// Configuração de execução: porta, host, caminho da base e token de teste.
// Tudo vem do ambiente; nada é lido do Portal ou do frontend.

import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

export const PACKAGE_ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
export const DEFAULT_PORT = 3002;
export const DEFAULT_HOST = '127.0.0.1';
export const DEFAULT_TOKEN = 'bling-test-token';
export const DEFAULT_DB_PATH = join(PACKAGE_ROOT, 'db.json');

// Operações cujo snapshot declara 403 e que podem ser negadas por configuração.
export const DENIABLE_OPERATIONS = [
  'GET /produtos/{idProduto}',
  'POST /produtos',
  'PUT /produtos/{idProduto}',
  'PATCH /produtos/{idProduto}',
];

const QUOTA_MODES = {
  second: { mode: 'second', limit: 3, period: 'second' },
  day: { mode: 'day', limit: 120_000, period: 'day' },
};

function parsePort(value) {
  const text = typeof value === 'number' ? String(value) : String(value ?? '').trim();
  if (text === '') {
    throw new Error(`Porta inválida: "${value}". Use um inteiro entre 0 e 65535.`);
  }
  const port = Number(text);
  if (!Number.isInteger(port) || port < 0 || port > 65535) {
    throw new Error(`Porta inválida: ${value}. Use um inteiro entre 0 e 65535.`);
  }
  return port;
}

function normalizeToken(value) {
  const token = typeof value === 'string' ? value.trim() : '';
  if (token === '') throw new Error('Token de teste vazio: defina BLING_MOCK_TOKEN.');
  if (/[\r\n]/.test(token)) throw new Error('Token de teste contém quebra de linha.');
  return token;
}

function normalizeHost(value) {
  const host = typeof value === 'string' ? value.trim() : '';
  return host === '' ? DEFAULT_HOST : host;
}

function parseDeniedOperations(value) {
  const text = typeof value === 'string' ? value.trim() : '';
  if (text === '') return new Set();
  const operations = text
    .split(',')
    .map((item) => item.trim())
    .filter((item) => item !== '');
  for (const operation of operations) {
    if (!DENIABLE_OPERATIONS.includes(operation)) {
      throw new Error(
        `Operação não pode ser negada: "${operation}". ` +
          `Use uma destas: ${DENIABLE_OPERATIONS.join(', ')}.`,
      );
    }
  }
  return new Set(operations);
}

function parseQuota(value) {
  const mode = typeof value === 'string' ? value.trim().toLowerCase() : 'off';
  if (mode === '' || mode === 'off') return { mode: 'off', limit: null, period: null };
  if (!(mode in QUOTA_MODES)) {
    throw new Error(`Cota inválida: "${value}". Use off, second ou day.`);
  }
  return { ...QUOTA_MODES[mode] };
}

export function loadConfig(env = process.env) {
  return {
    port: parsePort(env.BLING_MOCK_PORT ?? DEFAULT_PORT),
    host: normalizeHost(env.BLING_MOCK_HOST),
    dbPath: resolve(env.BLING_MOCK_DB_PATH ?? DEFAULT_DB_PATH),
    token: normalizeToken(env.BLING_MOCK_TOKEN ?? DEFAULT_TOKEN),
    deniedOperations: parseDeniedOperations(env.BLING_MOCK_DENIED_OPERATIONS),
    quota: parseQuota(env.BLING_MOCK_QUOTA),
    packageRoot: PACKAGE_ROOT,
  };
}
