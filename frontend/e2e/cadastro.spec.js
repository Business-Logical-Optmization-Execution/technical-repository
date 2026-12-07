// Dados alterados: o produto criado no primeiro cenário é inativado no fim.
// Os outros cenários não gravam nada (409 e page.route).
import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

const AVISO_PARCIAL = 'Produto cadastrado; saldo inicial não lançado.'

async function inativarProduto(page, id) {
  const resposta = await page.request.post('/api/produtos/' + id + '/inativar', {
    headers: { 'X-Usuario-Id': '1' },
  })

  expect(resposta.ok()).toBeTruthy()
}

test('Márcia cadastra a Trena 3 m e chega ao Detalhe com 4 un.', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
  await page.getByRole('link', { name: 'Cadastrar produto' }).click()

  await expect(page).toHaveURL(/\/produtos\/novo$/)

  const codigo = 'T' + Date.now()

  await page.getByLabel('Código (obrigatório)').fill(codigo)
  await page.getByLabel('Nome (obrigatório)').fill('Trena 3 m')
  await page.getByLabel('Quantidade inicial').fill('4')
  await page.getByRole('button', { name: 'Cadastrar produto' }).click()

  await expect(page.getByText('Produto cadastrado.')).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Detalhe do produto' })).toBeVisible()
  await expect(page.getByText('4 un.').first()).toBeVisible()

  const id = new URL(page.url()).pathname.split('/').pop()

  await inativarProduto(page, id)
})

test('repetir o código mostra o erro no campo Código', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
  await page.goto('/produtos/novo')

  await page.getByLabel('Código (obrigatório)').fill('000402')
  await page.getByLabel('Nome (obrigatório)').fill('Produto repetido')
  await page.getByRole('button', { name: 'Cadastrar produto' }).click()

  await expect(page.getByText('Já existe um produto com o código 000402.')).toBeVisible()
  await expect(page).toHaveURL(/\/produtos\/novo$/)
})

test('para o Ronaldo a aba não aparece e a rota mostra Acesso negado', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)

  await expect(page.getByRole('link', { name: 'Cadastrar produto' })).toHaveCount(0)

  await page.goto('/produtos/novo')
  await expect(page.getByRole('heading', { name: 'Acesso negado' })).toBeVisible()
})

test('201 com aviso abre o Detalhe com a mensagem e sem novo cadastro', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)

  let posts = 0

  await page.route(
    (url) => url.pathname === '/api/produtos',
    async (rota) => {
      if (rota.request().method() !== 'POST') return rota.continue()

      posts += 1

      await rota.fulfill({
        status: 201,
        json: {
          id: 6423817762,
          sku: 'T000001',
          nome: 'Trena 3 m',
          quantidade: 0,
          aviso: { resultado: 'PARCIAL', mensagem: AVISO_PARCIAL },
        },
      })
    },
  )

  await page.goto('/produtos/novo')
  await page.getByLabel('Código (obrigatório)').fill('T000001')
  await page.getByLabel('Nome (obrigatório)').fill('Trena 3 m')
  await page.getByRole('button', { name: 'Cadastrar produto' }).click()

  await expect(page.getByText(AVISO_PARCIAL)).toBeVisible()
  await expect(page).toHaveURL(/\/produtos\/6423817762$/)

  await page.waitForLoadState('networkidle')
  expect(posts).toBe(1)
})
