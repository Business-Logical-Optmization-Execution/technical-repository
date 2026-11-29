// Sobe o mock em um processo separado, com base descartável e porta efêmera.
// Usado pelos testes de integração; não faz parte do runtime do serviço.

import { spawn } from 'node:child_process';
import { mkdtemp, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

export const PACKAGE_ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
export const TEST_TOKEN = 'bling-test-token';

export async function startMockServer({
  env = {},
  dbSubdir = '',
  dbFileName = 'db.json',
  dbPath: explicitDbPath,
  dataDir: explicitDataDir,
  cleanup = true,
} = {}) {
  const dataDir = explicitDataDir ?? (await mkdtemp(join(tmpdir(), 'bling-mock-teste-')));
  const dbPath = explicitDbPath ?? join(dataDir, dbSubdir, dbFileName);
  const child = spawn(process.execPath, [join(PACKAGE_ROOT, 'src', 'server.mjs')], {
    cwd: PACKAGE_ROOT,
    env: {
      ...process.env,
      BLING_MOCK_PORT: '0',
      BLING_MOCK_HOST: '127.0.0.1',
      BLING_MOCK_DB_PATH: dbPath,
      ...env,
    },
    stdio: ['ignore', 'pipe', 'pipe'],
  });

  let stdout = '';
  let stderr = '';
  const logs = [];

  const listening = new Promise((resolveListening, rejectListening) => {
    const timer = setTimeout(() => {
      rejectListening(
        new Error(`Timeout aguardando o servidor.\nstdout:\n${stdout}\nstderr:\n${stderr}`),
      );
    }, 10_000);

    child.stdout.setEncoding('utf8');
    child.stderr.setEncoding('utf8');
    child.stdout.on('data', (chunk) => {
      stdout += chunk;
      let newline = stdout.indexOf('\n');
      while (newline >= 0) {
        const line = stdout.slice(0, newline).trim();
        stdout = stdout.slice(newline + 1);
        newline = stdout.indexOf('\n');
        if (line === '') continue;
        logs.push(line);
        try {
          const event = JSON.parse(line);
          if (event.event === 'listening') {
            clearTimeout(timer);
            resolveListening(event);
          }
        } catch {
          // Linha de log que não é JSON: ignorada.
        }
      }
    });
    child.stderr.on('data', (chunk) => {
      stderr += chunk;
    });
    child.on('exit', (code) => {
      clearTimeout(timer);
      rejectListening(new Error(`Servidor encerrou com código ${code}.\nstderr:\n${stderr}`));
    });
  });

  const info = await listening;

  return {
    child,
    info,
    dbPath,
    dataDir,
    baseUrl: `http://127.0.0.1:${info.port}`,
    logs: () => [...logs],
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
