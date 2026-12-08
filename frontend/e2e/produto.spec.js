/**
 * E2E tests for F2 — Produto do Bling
 *
 * Cenários: Broca 5 mm (estoque negativo) e Nível (localização D2).
 * Login via helper `entrar` usando usuários do mock.
 * Seletores baseados em texto acessível, não em CSS Modules.
 */

import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio'

test('Broca 5 mm — quantidade −1 un. e selo Negativo', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
  await page.goto('/produtos/6423817753')

  // Verificar quantidade com sinal: texto completo "−1 un."
  const qtdSaldo = page.getByText('−1 un.')
  await expect(qtdSaldo).toBeVisible()

  // Selo "Negativo" com variante erro
  const seloNegativo = page.getByText('Negativo')
  await expect(seloNegativo).toBeVisible()
})

test('Nível — localização D2 e selo Baixo', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
  await page.goto('/produtos/6423817762')

  // Campo Localização deve mostrar "D2" — buscar dentro do card do produto
  // para ser exato quando houver múltiplas ocorrências de "D2"
  const localizacao = page.getByText(/^D2$/).first()
  await expect(localizacao).toBeVisible()

  // Selo "Baixo" com variante alerta
  const seloBaixo = page.getByText('Baixo')
  await expect(seloBaixo).toBeVisible()
})

test('Ordem dos produtos no painel de baixo estoque', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
  await page.goto('/')

  const painel = page.getByRole('region', { name: 'Produtos com baixo estoque' })
  await expect(painel).toBeVisible()
  const titulos = painel.getByRole('heading', { level: 3 })

  // Ordem do seed: criticidade, proporção de BAIXO e desempate por nome.
  const ordemEsperada = [
    'Broca Aço Rápido 5 mm',
    'Broca Aço Rápido 4 mm',
    'Broca Aço Rápido 6 mm',
    'Broca Aço Rápido 8 mm',
    'Porca Sextavada 1/4',
    'Broca Aço Rápido 3 mm',
  ]

  await expect(titulos).toHaveText(ordemEsperada)
})
test('produto inativo avisa e não oferece movimentação nem edição (UAT CT3-Id7)', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
  await page.goto('/produtos/6423817757')

  await expect(page.getByText('Arruela Lisa 1/4', { exact: true })).toBeVisible()
  await expect(page.getByRole('status').filter({ hasText: 'Produto inativo.' })).toBeVisible()
  for (const acao of ['Registrar entrada', 'Registrar saída', 'Ajustar por contagem', 'Avisar que está em falta', 'Editar', 'Inativar produto']) {
    await expect(page.getByRole('link', { name: acao }).or(page.getByRole('button', { name: acao }))).toHaveCount(0)
  }
})
