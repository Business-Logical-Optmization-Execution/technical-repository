// Dados alterados: nenhum (só navegação e leitura do menu).
import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

test('o menu da administradora não tem as telas removidas', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)

  // O menu fica na gaveta, aberta pelo botão do cabeçalho.
  await page.getByRole('button', { name: 'Abrir menu' }).click()
  const menu = page.getByRole('navigation', { name: 'Menu principal' })

  // O selo ADMIN faz parte do nome acessível do link, por isso a busca por trecho.
  await expect(menu.getByRole('link', { name: 'Divergências' })).toHaveCount(0)
  await expect(menu.getByRole('link', { name: 'Integração com o Bling' })).toHaveCount(0)
  await expect(menu.getByRole('link', { name: 'Importar produtos' })).toHaveCount(0)

  // Confere que a gaveta abriu e o restante do menu continua lá.
  await expect(menu.getByRole('link', { name: 'Dashboard' })).toBeVisible()
})

test('/divergencias cai na página não encontrada', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
  await page.goto('/divergencias')

  await expect(page.getByRole('heading', { name: 'Página não encontrada' })).toBeVisible()
})
