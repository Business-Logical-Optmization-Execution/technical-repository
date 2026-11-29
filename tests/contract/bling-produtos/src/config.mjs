// Configuração do cliente de verificação: baseURL de loopback, token de teste
// e diretório de dados isolado. Nada aqui depende do frontend ou do Portal.

import { mkdtemp } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { dirname, isAbsolute, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const CONTRACT_ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
export const REPOSITORY_ROOT = resolve(CONTRACT_ROOT, '../../..');

export const DEFAULT_BASE_URL = 'http://127.0.0.1:3002/Api/v3';
export const DEFAULT_TOKEN = 'bling-test-token';
export const API_PATH_SUFFIX = '/Api/v3';

const LOOPBACK_HOSTS = new Set(['127.0.0.1', 'localhost', '::1', '[::1]']);

function isInside(child, parent) {
  const rel = relative(parent, child);
  return rel === '' || (!rel.startsWith('..') && !isAbsolute(rel));
}

export function assertOutsideRepository(directory) {
  const target = resolve(directory);
  if (isInside(target, REPOSITORY_ROOT)) {
    throw new Error(
      `Base de dados dentro do repositório não é isolada: ${target}. ` +
        'Use um diretório temporário fora de technical-repository.',
    );
  }
  return target;
}

export async function createTempDataDir(prefix = 'bling-produtos-') {
  const directory = await mkdtemp(join(tmpdir(), prefix));
  assertOutsideRepository(directory);
  return directory;
}

// Aceita somente HTTP(S) em loopback, com caminho terminando em /Api/v3.
// Devolve a URL normalizada, sem barra final, query ou fragmento.
export function normalizeBaseUrl(value) {
  if (typeof value !== 'string' || value.trim() === '') {
    throw new Error('baseURL vazia: informe http://127.0.0.1:<porta>/Api/v3.');
  }
  let url;
  try {
    url = new URL(value.trim());
  } catch {
    throw new Error(`baseURL inválida: ${value}`);
  }
  if (url.protocol !== 'http:' && url.protocol !== 'https:') {
    throw new Error(`Protocolo não suportado em baseURL: ${url.protocol}. Use http ou https.`);
  }
  if (url.username || url.password) {
    throw new Error('baseURL não deve conter credenciais; use o token Bearer.');
  }
  if (!LOOPBACK_HOSTS.has(url.hostname.toLowerCase())) {
    throw new Error(
      `Destino fora de loopback recusado: ${url.hostname}. ` +
        'A suíte local só aceita 127.0.0.1, localhost ou ::1.',
    );
  }
  const pathname = url.pathname.replace(/\/+$/, '');
  if (!pathname.endsWith(API_PATH_SUFFIX)) {
    throw new Error(`baseURL deve terminar em ${API_PATH_SUFFIX}: ${value}`);
  }
  url.pathname = pathname;
  url.search = '';
  url.hash = '';
  return url.toString().replace(/\/$/, '');
}

export function normalizeToken(value) {
  const token = typeof value === 'string' ? value.trim() : '';
  if (token === '') {
    throw new Error('Token de teste vazio: defina BLING_MOCK_TOKEN.');
  }
  if (/[\r\n]/.test(token)) {
    throw new Error('Token de teste contém quebra de linha.');
  }
  return token;
}

// Lê o ambiente sem criar diretórios. `dataDir` só existe se configurado;
// use createTempDataDir() para obter uma base descartável.
export function loadConfig(env = process.env) {
  const baseUrl = normalizeBaseUrl(env.BLING_MOCK_BASE_URL ?? DEFAULT_BASE_URL);
  const token = normalizeToken(env.BLING_MOCK_TOKEN ?? DEFAULT_TOKEN);
  const dataDir = env.BLING_CONTRACT_DATA_DIR
    ? assertOutsideRepository(resolve(env.BLING_CONTRACT_DATA_DIR))
    : null;
  return { baseUrl, token, dataDir };
}
