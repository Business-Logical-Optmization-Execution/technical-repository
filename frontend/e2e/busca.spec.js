// Dados alterados: nenhum (só leitura; as páginas com mais de 25 itens são simuladas com page.route).
import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

const NIVEL = 'Nível de Alumínio 60 cm'
const AVISO_LETRAS = 'Digite pelo menos 2 letras.'
const ERRO_BLING = 'Não foi possível falar com o Bling. Tente de novo.'

const ehBuscaDeProdutos = (url) => url.pathname === '/api/produtos' && url.searchParams.has('termo')

function produtosFicticios(quantidade, primeiro) {
  return Array.from({ length: quantidade }, (_, indice) => ({
    id: 900000 + primeiro + indice,
    sku: 'TESTE' + (primeiro + indice),
    nome: 'Produto de teste ' + (primeiro + indice),
    preco: 1,
    descricao: null,
    marca: null,
    unidade: 'UN',
    fotoUrl: null,
    localizacao: null,
    estoqueMinimo: 1,
    estoqueMinimoEfetivo: 1,
    quantidade: 10,
    ativo: true,
  }))
}

async function simularPaginas(page, responderSegunda) {
  await page.route(ehBuscaDeProdutos, (rota) => {
    const parametros = new URL(rota.request().url()).searchParams
    if (parametros.get('termo') !== 'teste') return rota.continue()
    if (parametros.get('pagina') === '1') return rota.fulfill({ json: produtosFicticios(25, 1) })
    return responderSegunda(rota)
  })
}

async function pesquisar(page, termo) {
  const campo = page.getByRole('searchbox', { name: 'Pesquisar produto' })
  await campo.fill(termo)
  await campo.press('Enter')
}

const cards = (page) => page.getByRole('heading', { level: 3 })

test.beforeEach(async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
})

for (const termo of ['nível', 'nivel', '000402', 'D2']) {
  test(`buscar "${termo}" no servidor acha o Nível de Alumínio`, async ({ page }) => {
    const pedido = page.waitForRequest((req) => ehBuscaDeProdutos(new URL(req.url())))
    await pesquisar(page, termo)

    const parametros = new URL((await pedido).url()).searchParams
    expect(parametros.get('termo')).toBe(termo)
    expect(parametros.get('pagina')).toBe('1')
    expect(parametros.get('limite')).toBe('25')
    await expect(page.getByRole('heading', { name: NIVEL })).toBeVisible()
  })
}

test('uma letra mostra o aviso, pelo campo e pela URL, sem buscar', async ({ page }) => {
  let buscas = 0
  page.on('request', (req) => {
    if (ehBuscaDeProdutos(new URL(req.url()))) buscas += 1
  })

  await pesquisar(page, 'a')
  await expect(page.getByText(AVISO_LETRAS)).toBeVisible()

  await page.goto('/busca?q=a')
  await expect(page.getByText(AVISO_LETRAS)).toBeVisible()
  await page.waitForLoadState('networkidle')
  expect(buscas).toBe(0)
})

test('termo sem resultado mostra a mensagem de lista vazia', async ({ page }) => {
  await pesquisar(page, 'xyzinexistente')

  await expect(page.getByText('Nenhum produto encontrado para "xyzinexistente".')).toBeVisible()
})

test('"Carregar mais" pede a página 2 e mantém os itens; termo novo recomeça', async ({ page }) => {
  await simularPaginas(page, (rota) => rota.fulfill({ json: produtosFicticios(3, 26) }))

  await pesquisar(page, 'teste')
  await expect(cards(page)).toHaveCount(25)
  await expect(page.getByText('25 produtos carregados')).toBeVisible()

  const pedido = page.waitForRequest((req) => ehBuscaDeProdutos(new URL(req.url())))
  await page.getByRole('button', { name: 'Carregar mais' }).click()
  expect(new URL((await pedido).url()).searchParams.get('pagina')).toBe('2')

  await expect(cards(page)).toHaveCount(28)
  await expect(cards(page).first()).toHaveText('Produto de teste 1')
  await expect(cards(page).last()).toHaveText('Produto de teste 28')
  await expect(page.getByText('28 produtos', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Carregar mais' })).toHaveCount(0)

  const novaBusca = page.waitForRequest((req) => ehBuscaDeProdutos(new URL(req.url())))
  await pesquisar(page, 'nivel')
  expect(new URL((await novaBusca).url()).searchParams.get('pagina')).toBe('1')
  await expect(cards(page)).toHaveText([NIVEL])
})

test('erro na página 2 mantém os itens e permite tentar de novo', async ({ page }) => {
  let falhar = true
  await simularPaginas(page, (rota) => (falhar
    ? rota.fulfill({ status: 503, json: { mensagem: ERRO_BLING } })
    : rota.fulfill({ json: produtosFicticios(3, 26) })))

  await pesquisar(page, 'teste')
  await page.getByRole('button', { name: 'Carregar mais' }).click()
  await expect(page.getByText(ERRO_BLING)).toBeVisible()
  await expect(cards(page)).toHaveCount(25)

  falhar = false
  await page.getByRole('button', { name: 'Tentar de novo' }).click()
  await expect(cards(page)).toHaveCount(28)
  await expect(page.getByText(ERRO_BLING)).toHaveCount(0)
})
