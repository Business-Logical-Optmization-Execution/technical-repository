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

// Depende do interceptor X-Usuario-Id (F0, PR 3 de João). Troque fixme por test
// quando ele estiver na development.
test.fixme('a requisição depois do login leva X-Usuario-Id', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)

  const pedido = page.waitForRequest((req) => req.url().includes('/api/'))
  await page.reload()

  expect((await pedido).headers()['x-usuario-id']).toBe('3')
})
