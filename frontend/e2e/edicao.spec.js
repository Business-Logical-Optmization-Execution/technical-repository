import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

const NIVEL_ID = 6423817762
const CABECALHO_ADMIN = { 'X-Usuario-Id': '1' }

test.beforeEach(async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
})

test('editar só o mínimo do Nível atualiza o cartão com a resposta da API', async ({ page, request }) => {
  try {
    await page.goto(`/produtos/${NIVEL_ID}`)
    await expect(page.getByText('Baixo', { exact: true })).toBeVisible()

    await page.getByRole('button', { name: 'Editar' }).click()
    await page.getByLabel('Estoque mínimo', { exact: true }).fill('1')

    const pedidoPatch = page.waitForRequest((req) =>
      req.method() === 'PATCH' && new URL(req.url()).pathname === `/api/produtos/${NIVEL_ID}`)
    await page.getByRole('button', { name: 'Salvar alterações' }).click()

    expect((await pedidoPatch).postDataJSON()).toEqual({ estoqueMinimo: 1 })
    await expect(page.getByRole('status')).toContainText('Alterações salvas.')
    await expect(page.getByText('Baixo', { exact: true })).toHaveCount(0)
  } finally {
    const restauracao = await request.patch(`/api/produtos/${NIVEL_ID}`, {
      headers: CABECALHO_ADMIN,
      data: { estoqueMinimo: 3 },
    })
    expect(restauracao.ok()).toBe(true)
  }
})

test('alterar URL da foto persiste após recarregar o Detalhe', async ({ page, request }) => {
  const produtoAntes = await request.get(`/api/produtos/${NIVEL_ID}`)
  expect(produtoAntes.ok()).toBe(true)
  const dadosAntes = await produtoAntes.json()
  const fotoUrl = `https://exemplo.local/f7-${Date.now()}.jpg`

  try {
    await page.goto(`/produtos/${NIVEL_ID}`)
    await page.getByRole('button', { name: 'Editar' }).click()
    await page.getByLabel('URL da foto', { exact: true }).fill(fotoUrl)
    await page.getByRole('button', { name: 'Salvar alterações' }).click()

    await expect(page.getByRole('status')).toContainText('Alterações salvas.')
    await page.reload()
    await expect(page.getByRole('img', { name: dadosAntes.nome })).toHaveAttribute('src', fotoUrl)
  } finally {
    const restauracao = await request.patch(`/api/produtos/${NIVEL_ID}`, {
      headers: CABECALHO_ADMIN,
      data: { fotoUrl: dadosAntes.fotoUrl },
    })
    expect(restauracao.ok()).toBe(true)
  }
})

test('código duplicado mostra erro no campo e mantém os valores', async ({ page }) => {
  await page.goto(`/produtos/${NIVEL_ID}`)
  await page.getByRole('button', { name: 'Editar' }).click()

  const codigo = page.getByLabel('Código (obrigatório)', { exact: true })
  await codigo.fill('000103')
  await page.getByRole('button', { name: 'Salvar alterações' }).click()

  await expect(page.getByText('Já existe um produto com o código 000103.')).toBeVisible()
  await expect(codigo).toHaveValue('000103')
})

for (const [status, mensagem] of [
  [422, 'Este produto está inativo.'],
  [429, 'Limite de requisições atingido.'],
  [503, 'Não foi possível falar com o Bling. Tente de novo.'],
]) {
  test(`erro ${status} mantém o formulário e mostra a mensagem`, async ({ page }) => {
    await page.goto(`/produtos/${NIVEL_ID}`)
    await page.getByRole('button', { name: 'Editar' }).click()
    await page.getByLabel('Estoque mínimo', { exact: true }).fill('1')

    await page.route((url) => url.pathname === `/api/produtos/${NIVEL_ID}`, (route) => {
      if (route.request().method() !== 'PATCH') return route.continue()
      return route.fulfill({
        status,
        contentType: 'application/json',
        body: JSON.stringify({ mensagem, erros: [] }),
      })
    })

    await page.getByRole('button', { name: 'Salvar alterações' }).click()
    await expect(page.locator('p[role="alert"]')).toContainText(mensagem)
    await expect(page.getByLabel('Estoque mínimo', { exact: true })).toHaveValue('1')
  })
}

test('inativar produto criado no teste mantém histórico e remove da busca', async ({ page, request }) => {
  const codigo = `F7-${Date.now()}`
  const cadastro = await request.post('/api/produtos', {
    headers: CABECALHO_ADMIN,
    data: { sku: codigo, nome: `Produto de teste ${codigo}`, quantidadeInicial: 1 },
  })
  expect(cadastro.status()).toBe(201)
  const produto = await cadastro.json()

  try {
    await page.goto(`/produtos/${produto.id}`)
    await page.getByRole('button', { name: 'Inativar produto' }).click()

    const modal = page.getByRole('dialog', { name: `Inativar ${produto.nome}?` })
    await expect(modal).toBeVisible()
    await expect(modal).toContainText('O produto sai da busca. O histórico de movimentações é mantido.')
    await modal.getByRole('button', { name: 'Confirmar' }).click()

    await expect(page).toHaveURL('/')
    await expect(page.getByRole('status')).toContainText('Produto inativado. O histórico foi mantido.')

    const historico = await request.get(`/api/movimentacoes?produtoId=${produto.id}`)
    expect(historico.ok()).toBe(true)
    expect(await historico.json()).toEqual(expect.arrayContaining([
      expect.objectContaining({
        tipo: 'SALDO_INICIAL',
        produto: expect.objectContaining({ id: produto.id, nome: produto.nome }),
      }),
    ]))

    await page.goto('/busca')
    const busca = page.getByRole('searchbox', { name: 'Pesquisar produto' })
    await busca.fill(produto.nome)
    await busca.press('Enter')
    await expect(page.getByText(`Nenhum produto encontrado para "${produto.nome}".`)).toBeVisible()
  } finally {
    const limpeza = await request.post(`/api/produtos/${produto.id}/inativar`, {
      headers: CABECALHO_ADMIN,
    })
    expect([204, 422]).toContain(limpeza.status())
  }
})
