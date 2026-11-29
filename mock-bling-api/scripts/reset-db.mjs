#!/usr/bin/env node
// Restaura a base a partir do seed. Execute com o servidor parado.

import { copyFile, mkdir } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { loadConfig } from '../src/config.mjs';
import { SEED_PATH } from '../src/db/seed.mjs';

async function main() {
  const config = loadConfig();
  if (resolve(config.dbPath) === resolve(SEED_PATH)) {
    throw new Error('O caminho da base não pode ser o próprio arquivo de seed.');
  }
  await mkdir(dirname(config.dbPath), { recursive: true });
  await copyFile(SEED_PATH, config.dbPath);
  console.log(`Base restaurada em ${config.dbPath}`);
}

main().catch((error) => {
  console.error(`Erro ao restaurar a base: ${error.message}`);
  process.exitCode = 1;
});
