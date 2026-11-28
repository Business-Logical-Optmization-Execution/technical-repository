// Adaptador de persistência sobre o JSON Server 0.17.4.
// Não monta o roteador CRUD genérico (nem /db): expõe somente leitura,
// substituição do estado e contagem de gravações para as camadas de serviço.

import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { dirname } from 'node:path';
import jsonServer from 'json-server';

export async function openJsonStore({ dbPath, initialData = {} }) {
  await mkdir(dirname(dbPath), { recursive: true });

  let created = false;
  try {
    await readFile(dbPath);
  } catch (error) {
    if (error.code !== 'ENOENT') throw error;
    await writeFile(dbPath, `${JSON.stringify(initialData, null, 2)}\n`, 'utf8');
    created = true;
  }

  const database = jsonServer.router(dbPath).db;
  let writeCount = 0;

  return {
    path: dbPath,
    created,

    // Cópia isolada do estado completo; quem lê não altera a base por engano.
    state() {
      return structuredClone(database.getState());
    },

    collection(name) {
      const value = database.get(name).value();
      return value === undefined ? undefined : structuredClone(value);
    },

    // Substitui o estado inteiro e grava uma única vez.
    replaceState(nextState) {
      database.setState(nextState).write();
      writeCount += 1;
    },

    writeCount() {
      return writeCount;
    },
  };
}
