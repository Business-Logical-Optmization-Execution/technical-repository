// Constantes e utilitários compartilhados pelos scripts e pelos testes do recorte.

import { createHash } from 'node:crypto';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

export const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
export const SLICE_PATH = resolve(ROOT, 'openapi/bling-estoques.openapi.json');
export const PROVENANCE_PATH = resolve(ROOT, 'openapi/source.json');
export const DEFAULT_URL = 'https://developer.bling.com.br/build/assets/openapi-Dfpp2fup.json';
export const TAGS = ['Depósitos', 'Estoques'];
export const HTTP_METHODS = ['get', 'put', 'post', 'delete', 'options', 'head', 'patch', 'trace'];

export const EXPECTED_OPERATIONS = [
  'GET /depositos',
  'POST /depositos',
  'GET /depositos/{idDeposito}',
  'PUT /depositos/{idDeposito}',
  'POST /estoques',
  'PUT /estoques/{idEstoque}',
  'GET /estoques/saldos',
  'GET /estoques/saldos/{idDeposito}',
];

export const sha256 = (buffer) => createHash('sha256').update(buffer).digest('hex');

export function resolvePointer(document, ref) {
  if (!ref.startsWith('#/')) throw new Error(`Referência externa não suportada: ${ref}`);
  return ref
    .slice(2)
    .split('/')
    .map((part) => part.replaceAll('~1', '/').replaceAll('~0', '~'))
    .reduce((node, part) => {
      if (node === null || typeof node !== 'object' || !(part in node)) {
        throw new Error(`Referência quebrada: ${ref}`);
      }
      return node[part];
    }, document);
}

export function collectRefs(node, found) {
  if (Array.isArray(node)) {
    for (const item of node) collectRefs(item, found);
  } else if (node && typeof node === 'object') {
    for (const [key, value] of Object.entries(node)) {
      if (key === '$ref') found.add(value);
      else collectRefs(value, found);
    }
  }
}
