// Dados alterados: cada teste que precisa de produto cria o seu e o inativa no fim.
// As movimentações criadas ficam no histórico; nenhum dado do seed muda.
import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

const MARCIA_ID = 1
const headers = { 'X-Usuario-Id': String(MARCIA_ID) }

async function buscar(request, rota) {
  const resposta = await request.get('/api' + rota)
  expect(resposta.ok()).toBe(true)
  return resposta.json()
}

async function enviar(request, rota, data = {}) {
  const resposta = await request.post('/api' + rota, { headers, data })
  expect(resposta.ok(), await resposta.text()).toBe(true)
  return resposta
}

async function criarProduto(request, quantidadeInicial) {
  const codigo = 'F11-' + Date.now()
  const resposta = await enviar(request, '/produtos', { sku: codigo, nome: 'Produto ' + codigo, quantidadeInicial })
  return resposta.json()
}

async function inativar(request, id) {
  await enviar(request, '/produtos/' + id + '/inativar')
}

function opcoesDeProduto(page) {
  return page.getByLabel('Produto', { exact: true }).locator('option')
}

test.beforeEach(async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
})

test('o filtro lista só os produtos com movimentação', async ({ page, request }) => {
  const movimentacoes = await buscar(request, '/movimentacoes')
  const esperados = [...new Set(movimentacoes.map((mov) => String(mov.produto.id)))].sort()

  await page.goto('/historico')
  await expect(page.getByLabel('Produto', { exact: true })).toBeEnabled()

  const valores = await opcoesDeProduto(page).evaluateAll((opcoes) => opcoes.map((opcao) => opcao.value))
  expect(valores[0]).toBe('')
  expect(valores.slice(1).sort()).toEqual(esperados)
})

test('filtrar por um produto mostra só as frases dele', async ({ page, request }) => {
  const [produto] = await buscar(request, '/movimentacoes/produtos')
  const movimentacoes = await buscar(request, '/movimentacoes?limite=25&produtoId=' + produto.id)

  await page.goto('/historico')
  await page.getByLabel('Produto', { exact: true }).selectOption(String(produto.id))
  await expect(page).toHaveURL('/historico?produtoId=' + produto.id)

  const links = page.getByRole('main').getByRole('listitem').getByRole('link')
  await expect(links).toHaveText(movimentacoes.map((mov) => mov.produto.nome))
  for (const link of await links.all()) {
    await expect(link).toHaveAttribute('href', '/produtos/' + produto.id)
  }
})

test('produto inativado continua nas frases e no filtro, e o link abre o Detalhe', async ({ page, request }) => {
  const produto = await criarProduto(request, 1)
  try {
    await enviar(request, '/movimentacoes', {
      produtoId: produto.id, usuarioId: MARCIA_ID, tipo: 'SAIDA', quantidade: 1, motivo: 'AVARIA',
    })
  } finally {
    await inativar(request, produto.id)
  }

  const detalhesPedidos = []
  page.on('request', (pedido) => {
    const caminho = new URL(pedido.url()).pathname
    if (/^\/api\/produtos\/\d+$/.test(caminho)) detalhesPedidos.push(caminho)
  })

  await page.goto('/historico')
  const frase = page.getByRole('listitem').filter({ hasText: 'removeu −1 un. de ' + produto.nome + ' (avaria)' })
  await expect(frase).toBeVisible()
  await expect(opcoesDeProduto(page).filter({ hasText: produto.nome })).toHaveCount(1)
  expect(detalhesPedidos).toEqual([])

  await frase.getByRole('link', { name: produto.nome }).click()
  await expect(page).toHaveURL('/produtos/' + produto.id)
  await expect(page.getByRole('definition').filter({ hasText: produto.nome })).toBeVisible()
})

test('abrir o histórico de um produto sem movimentação deixa isso claro no filtro', async ({ page, request }) => {
  const produto = await criarProduto(request, 0)
  try {
    await page.goto('/historico?produtoId=' + produto.id)

    const filtro = page.getByLabel('Produto', { exact: true })
    await expect(filtro.locator('option:checked')).toHaveText('Produto sem movimentação')
    await expect(page.getByText('Nenhuma movimentação encontrada.')).toBeVisible()

    await filtro.selectOption('')
    await expect(page).toHaveURL('/historico')
    await expect(page.getByRole('main').getByRole('listitem').first()).toBeVisible()
    await expect(opcoesDeProduto(page).filter({ hasText: 'Produto sem movimentação' })).toHaveCount(0)
  } finally {
    await inativar(request, produto.id)
  }
})
