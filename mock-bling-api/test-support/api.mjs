// Chamadas HTTP de apoio aos testes de integração.

import { readFile } from 'node:fs/promises';

import { TEST_TOKEN } from './server.mjs';

export async function api(server, method, path, options = {}) {
  const { token = TEST_TOKEN, body, headers = {}, prefix = '/Api/v3' } = options;
  const finalHeaders = { ...headers };
  if (token !== null) finalHeaders.authorization = `Bearer ${token}`;
  if (body !== undefined) finalHeaders['content-type'] = 'application/json';

  const response = await fetch(`${server.baseUrl}${prefix}${path}`, {
    method,
    headers: finalHeaders,
    body: body === undefined ? undefined : JSON.stringify(body),
  });

  const text = await response.text();
  let parsed = null;
  if (text !== '') {
    try {
      parsed = JSON.parse(text);
    } catch {
      parsed = text;
    }
  }
  return { status: response.status, body: parsed, text, headers: response.headers };
}

export async function readDb(server) {
  return JSON.parse(await readFile(server.dbPath, 'utf8'));
}

export function produtoValido(overrides = {}) {
  return {
    nome: 'Produto de teste',
    tipo: 'P',
    formato: 'S',
    situacao: 'A',
    ...overrides,
  };
}
