import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

const BROCA_5 = /Broca Aço Rápido 5 mm/
const ERRO_BLING = 'Não foi possível falar com o Bling. Tente de novo.'
const VAZIO = 'Nenhum produto com número inválido agora.'

const ehAnalise = (url) => url.pathname === '/api/analise-estoque'
const linksDeProduto = (page) => page.getByRole('table').getByRole('link')
const filtro = (page, nome) => page.getByRole('button', { name: nome, exact: true })

test('o menu abre a análise, na ordem da API', async ({ page, request }) => {
  const resposta = await request.get('/api/analise-estoque')
  const produtos = await resposta.json()

  await entrar(page, USUARIOS.marcia)
  await page.getByRole('button', { name: 'Abrir menu' }).click()
  await page.getByRole('link', { name: 'Análise de estoque' }).click()

  await expect(page).toHaveURL('/analise')
  await expect(page.getByRole('heading', { name: 'Análise de estoque', level: 1 })).toBeVisible()
  await expect(linksDeProduto(page)).toHaveText(produtos.map((produto) => produto.sku + ' – ' + produto.nome))
})

test('o filtro Negativos mostra só a Broca 5 mm e continua depois de recarregar', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
  await page.goto('/analise')
  await filtro(page, 'Negativos').click()

  for (const recarregar of [false, true]) {
    if (recarregar) await page.reload()
    await expect(page).toHaveURL('/analise?situacao=NEGATIVO')
    await expect(filtro(page, 'Negativos')).toHaveAttribute('aria-pressed', 'true')
    await expect(linksDeProduto(page)).toHaveCount(1)
    await expect(linksDeProduto(page)).toHaveText(BROCA_5)
    await expect(page.getByRole('cell', { name: 'Negativo', exact: true })).toBeVisible()
  }

  await filtro(page, 'Todos').click()
  await expect(page).toHaveURL('/analise')
})

test('situação inválida na URL mostra todos', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
  await page.goto('/analise?situacao=XYZ')

  await expect(filtro(page, 'Todos')).toHaveAttribute('aria-pressed', 'true')
  await expect(linksDeProduto(page).first()).toHaveText(BROCA_5)
})

test('o nome abre o Detalhe, e Voltar mantém o filtro', async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
  await page.goto('/analise?situacao=NEGATIVO')
  await linksDeProduto(page).click()

  await expect(page).toHaveURL(/\/produtos\/\d+$/)
  await expect(page.getByRole('heading', { name: 'Detalhe do produto', level: 1 })).toBeVisible()

  await page.getByRole('button', { name: 'Voltar', exact: true }).click()
  await expect(page).toHaveURL('/analise?situacao=NEGATIVO')
})

test('o erro permite tentar de novo', async ({ page }) => {
  let falhar = true
  await page.route(ehAnalise, (rota) => (falhar
    ? rota.fulfill({ status: 503, json: { status: 503, mensagem: ERRO_BLING, erros: [] } })
    : rota.continue()))

  await entrar(page, USUARIOS.marcia)
  await page.goto('/analise')
  await expect(page.getByText(ERRO_BLING)).toBeVisible()

  falhar = false
  await page.getByRole('button', { name: 'Tentar de novo' }).click()
  await expect(linksDeProduto(page).first()).toHaveText(BROCA_5)
})

test('a lista vazia mostra o aviso', async ({ page }) => {
  await page.route(ehAnalise, (rota) => rota.fulfill({ json: [] }))

  await entrar(page, USUARIOS.marcia)
  await page.goto('/analise')
  await expect(page.getByText(VAZIO)).toBeVisible()
})

test('o operador não vê o item no menu nem acessa a página', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
  await page.getByRole('button', { name: 'Abrir menu' }).click()
  await expect(page.getByRole('link', { name: 'Buscar', exact: true })).toBeVisible()
  await expect(page.getByRole('link', { name: 'Análise de estoque' })).toHaveCount(0)

  await page.goto('/analise')
  await expect(page.getByRole('heading', { name: 'Acesso negado' })).toBeVisible()
})
