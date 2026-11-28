// Carrega e valida o seed de ferragens usado quando a base ainda não existe.

import { readFile } from 'node:fs/promises';
import { join } from 'node:path';
import { PACKAGE_ROOT } from '../config.mjs';

export const SEED_PATH = join(PACKAGE_ROOT, 'db.seed.json');

export async function loadSeed() {
  const raw = await readFile(SEED_PATH, 'utf8');
  const data = JSON.parse(raw);
  if (data === null || typeof data !== 'object' || !Array.isArray(data.produtos)) {
    throw new Error('Seed inválido: esperado um objeto com a lista "produtos".');
  }
  const ids = new Set();
  for (const produto of data.produtos) {
    if (!Number.isSafeInteger(produto.id) || produto.id < 1) {
      throw new Error(`Seed com ID inválido: ${produto.id}`);
    }
    if (ids.has(produto.id)) {
      throw new Error(`Seed com ID duplicado: ${produto.id}`);
    }
    ids.add(produto.id);
  }
  return data;
}
