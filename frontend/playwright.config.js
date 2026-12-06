import { defineConfig, devices } from '@playwright/test'

// Testes de ponta a ponta do Portal (F0, etapa 6).
//
// Sem PW_BASE_URL: o Playwright zera o mock (mock:reset), sobe o json-server
// (3001) e o Vite (5173) e os encerra no fim.
// Com PW_BASE_URL (ex.: http://localhost:8081, stack do Docker no I2): nada
// sobe aqui; o ambiente já precisa estar no ar.
const baseURL = process.env.PW_BASE_URL ?? 'http://localhost:5173'
const sobeAmbienteLocal = !process.env.PW_BASE_URL

export default defineConfig({
  testDir: 'e2e',
  // Um worker só: o mock guarda estado e os testes não podem disputar dados.
  workers: 1,
  fullyParallel: false,
  forbidOnly: !!process.env.CI,
  reporter: 'list',
  use: {
    baseURL,
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: sobeAmbienteLocal
    ? [
        {
          // O reset roda com o mock parado, antes de ele subir.
          command: 'npm run mock:reset && npm run mock',
          url: 'http://localhost:3001/configuracoes',
          reuseExistingServer: false,
          timeout: 60_000,
        },
        {
          command: 'npm run dev',
          url: 'http://localhost:5173',
          reuseExistingServer: false,
          timeout: 60_000,
          // Contra o mock, nenhuma rota vai ao Spring, mesmo que o .env.local
          // liste rotas. A variável do processo tem prioridade sobre o
          // .env.local no loadEnv do Vite. O espaço (e não '') evita que o
          // Windows descarte a variável vazia; o vite.config.js faz trim.
          env: { ROTAS_NO_SPRING: ' ' },
        },
      ]
    : undefined,
})
