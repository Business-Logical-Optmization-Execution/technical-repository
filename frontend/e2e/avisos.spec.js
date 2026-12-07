// Dados alterados: cria e resolve um aviso da Fita Métrica (000401), deixando o estado limpo.
// Depende de Valdir (4) e da Fita Métrica ativos no seed; nenhum outro teste os altera.
import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

const FITA_METRICA = { id: 6423817761, nome: 'Fita Métrica 5 m' }

test('Valdir avisa falta da Fita Métrica, o aviso soma e Márcia resolve no Início', async ({ page }) => {
  await entrar(page, USUARIOS.valdir)

  await page.goto('/produtos/' + FITA_METRICA.id)
  await page.getByRole('button', { name: 'Avisar que está em falta' }).click()

  const modal = page.getByRole('dialog', { name: 'Avisar que está em falta' })
  await expect(modal).toBeVisible()
  await expect(modal.getByText('000401 – Fita Métrica 5 m')).toBeVisible()

  await modal.getByLabel('Observação (opcional)').fill('acabou na prateleira')
  await modal.getByRole('button', { name: 'Enviar aviso' }).click()
  await expect(page.getByText('Aviso enviado ao responsável.', { exact: true })).toBeVisible()

  // Segundo aviso: o mock responde somado: true e soma a quantidade.
  await page.getByRole('button', { name: 'Avisar que está em falta' }).click()
  await modal.getByRole('button', { name: 'Enviar aviso' }).click()
  await expect(page.getByText('Já existe um aviso aberto para este produto. Seu aviso foi somado.', { exact: true })).toBeVisible()

  // Operador vê o aviso, mas não o botão de resolver.
  await page.goto('/')
  const linhaFita = page.getByRole('listitem').filter({ hasText: FITA_METRICA.nome })
  await expect(linhaFita).toContainText('avisado por Valdir')
  await expect(linhaFita).toContainText('+1 pessoa avisou')
  await expect(page.getByRole('button', { name: 'Marcar como resolvido' })).toHaveCount(0)

  // Márcia vê o aviso no Início e resolve.
  await page.getByRole('button', { name: 'Abrir menu' }).click()
  await page.getByRole('button', { name: 'Sair' }).click()
  await entrar(page, USUARIOS.marcia)

  const linhaDaFita = page.getByRole('listitem').filter({ hasText: FITA_METRICA.nome })
  await expect(linhaDaFita).toContainText('“acabou na prateleira”')
  await linhaDaFita.getByRole('button', { name: 'Marcar como resolvido' }).click()
  await expect(page.getByText('Aviso marcado como resolvido.', { exact: true })).toBeVisible()

  // Espera a lista recarregar (o aviso do seed continua) e confere que a linha sumiu.
  await expect(page.getByRole('listitem').filter({ hasText: 'Broca Aço Rápido 6 mm' })).toBeVisible()
  await expect(page.getByRole('listitem').filter({ hasText: FITA_METRICA.nome })).toHaveCount(0)
})
