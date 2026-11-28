// Ponto de entrada: carrega configuração, abre a base e sobe o servidor HTTP.
// Loga uma linha JSON `listening` com a porta efetiva, útil para testes.

import { createApp } from './app.mjs';
import { loadConfig } from './config.mjs';
import { loadSeed } from './db/seed.mjs';
import { openJsonStore } from './db/json-store.mjs';

async function main() {
  const config = loadConfig();
  const store = await openJsonStore({
    dbPath: config.dbPath,
    initialData: await loadSeed(),
  });
  const app = createApp({ store, config });

  const server = app.listen(config.port, config.host, () => {
    const address = server.address();
    const port = typeof address === 'object' && address !== null ? address.port : config.port;
    console.log(
      JSON.stringify({
        event: 'listening',
        host: config.host,
        port,
        dbPath: store.path,
        dbCreated: store.created,
      }),
    );
  });

  server.on('error', (error) => {
    console.error(`Erro ao iniciar o mock: ${error.message}`);
    process.exitCode = 1;
  });

  const shutdown = (signal) => {
    console.log(JSON.stringify({ event: 'shutdown', signal }));
    server.close(() => process.exit(0));
    setTimeout(() => process.exit(1), 5_000).unref();
  };
  process.on('SIGINT', shutdown);
  process.on('SIGTERM', shutdown);
}

main().catch((error) => {
  console.error(`Erro ao iniciar o mock: ${error.message}`);
  process.exitCode = 1;
});
