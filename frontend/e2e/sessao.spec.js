// Dados alterados: nenhum (só login e logout).
import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

test('Ronaldo entra, vê o Início e sai de volta ao login', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)

  // O "Sair" fica na gaveta do menu, aberta pelo botão do cabeçalho.
  await page.getByRole('button', { name: 'Abrir menu' }).click()
  await page.getByRole('button', { name: 'Sair' }).click()

  await expect(page.getByRole('heading', { name: 'Entrar', level: 1 })).toBeVisible()
})

test('a requisição depois do login leva X-Usuario-Id', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)

  // Filtra pelo caminho, e não por "contém /api/": depois do reload o Vite
  // também serve módulos como /src/shared/api/http.js, que não levam o cabeçalho.
  // O reload cobre a sessão restaurada do localStorage.
  const pedido = page.waitForRequest((req) => new URL(req.url()).pathname.startsWith('/api/'))
  await page.reload()

  expect((await pedido).headers()['x-usuario-id']).toBe('3')
})
