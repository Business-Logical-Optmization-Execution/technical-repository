import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio'

test('F4 - Início mostra os seis primeiros itens da análise na ordem correta', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
  await page.goto('/')

  const painel = page.getByRole('region', { name: 'Produtos com baixo estoque' })
  await expect(painel).toBeVisible()
  await expect(page.getByText('Igual ou abaixo da qtd. mínima')).toBeVisible()

  const titulos = painel.getByRole('heading', { level: 3 })
  await expect(titulos).toHaveText([
    'Broca Aço Rápido 5 mm',
    'Broca Aço Rápido 4 mm',
    'Broca Aço Rápido 6 mm',
    'Broca Aço Rápido 8 mm',
    'Porca Sextavada 1/4',
    'Broca Aço Rápido 3 mm',
  ])
})