import { readFileSync } from 'node:fs'
import { expect } from '@playwright/test'

// As senhas vêm do seed do mock e não são escritas nos testes nem nos guias.
const seed = JSON.parse(readFileSync(new URL('../mock/db.seed.json', import.meta.url), 'utf8'))

function senhaDe(email) {
  const usuario = seed.usuarios.find((u) => u.email === email)
  if (!usuario) throw new Error(`Usuário ${email} não existe no mock/db.seed.json.`)
  return usuario.senha
}

/** Faz login pela tela e espera o Início. */
export async function entrar(page, email) {
  await page.goto('/login')
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha', { exact: true }).fill(senhaDe(email))
  await page.getByRole('button', { name: 'Entrar' }).click()
  await expect(page.getByRole('heading', { name: 'Início', level: 1 })).toBeAttached()
}

export const USUARIOS = {
  marcia: 'marcia@ottimos.com',
  carlos: 'carlos@ottimos.com',
  ronaldo: 'ronaldo@ottimos.com',
  valdir: 'valdir@ottimos.com',
}
