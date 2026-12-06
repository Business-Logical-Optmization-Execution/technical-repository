/**
 * E2E tests for F2 — Produto do Bling
 * 
 * Cenários: Broca 5 mm (estoque negativo) e Nível (localização D2).
 * Login via helper `entrar` usando usuários do mock.
 * Seletores baseados em texto acessível, não em CSS Modules.
 * Playwright ainda não configurado — testes são referenciais.
 */

import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio'

test('Broca 5 mm — quantidade −1 un. e selo Negativo', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
  await page.goto('/produtos/6423817753')

  // Verificar quantidade com sinal: estrutura <span class="quantidade"><span class="saldo">−1</span> un.</p>
  const qtdSaldo = page.getByRole('spinbutton', { name: '−1 un.' }).or(page.getByText('−1 un.'))
  await expect(qtdSaldo).toBeVisible()

  // Selo "Negativo" com variante erro
  const seloNegativo = page.getByText('Negativo')
  await expect(seloNegativo).toBeVisible()
})

test('Nível — localização D2 e selo Baixo', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
  await page.goto('/produtos/6423817762')

  // Campo Localização deve mostrar "D2"
  const localizacao = page.getByText('D2', {exact: true})
  await expect(localizacao).toBeVisible()

  // Selo "Baixo" com variante alerta
  const seloBaixo = page.getByText('Baixo')
  await expect(seloBaixo).toBeVisible()
})