import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

const ID_NIVEL = 6423817762
const CABECALHOS_ADMIN = { 'X-Usuario-Id': '1' }

test.describe('Auditoria', () => {
  test.beforeEach(async ({ page }) => {
    await entrar(page, USUARIOS.marcia)
  })

  test('mostra ações, filtra e restaura os dados usados pelo teste', async ({ page, request }) => {
    const produtoResponse = await request.get(`/api/produtos/${ID_NIVEL}`)
    expect(produtoResponse.ok()).toBeTruthy()
    const produtoOriginal = await produtoResponse.json()
    let usuarioCriadoId

    try {
      const edicao = await request.patch(`/api/produtos/${ID_NIVEL}`, {
        headers: CABECALHOS_ADMIN,
        data: { estoqueMinimo: 1 },
      })
      expect(edicao.ok()).toBeTruthy()

      const nome = `Usuário F10 ${Date.now()}`
      const criacao = await request.post('/api/usuarios', {
        headers: CABECALHOS_ADMIN,
        data: {
          nome,
          email: `f10-${Date.now()}@example.test`,
          senha: 'SenhaF10Teste123',
          perfilAcessoId: 2,
        },
      })
      expect(criacao.status()).toBe(201)
      usuarioCriadoId = (await criacao.json()).id

      const desativacao = await request.delete(`/api/usuarios/${usuarioCriadoId}`, {
        headers: CABECALHOS_ADMIN,
      })
      expect(desativacao.status()).toBe(204)

      const auditoriaResponse = await request.get(
        '/api/auditoria?acao=PRODUTO_EDITADO&usuarioId=1&limite=100',
      )
      expect(auditoriaResponse.ok()).toBeTruthy()
      const eventos = await auditoriaResponse.json()
      const eventoNivel = eventos.find((evento) =>
        evento.alvo.id === ID_NIVEL && evento.detalhe === 'Estoque mínimo: 3 → 1',
      )
      expect(eventoNivel).toBeTruthy()

      await page.getByRole('button', { name: 'Abrir menu' }).click()
      const menu = page.getByRole('navigation', { name: 'Menu principal' })
      await expect(menu.getByRole('link', { name: /Auditoria/ })).toBeVisible()
      await menu.getByRole('link', { name: /Auditoria/ }).click()
      await expect(page.getByRole('heading', { name: 'Auditoria', level: 1 })).toBeVisible()

      const registros = page.getByRole('listitem')
      await expect(registros.first()).toContainText(`Márcia desativou ${nome}`)
      await expect(
        registros.filter({ hasText: 'Márcia editou 000402 – Nível de Alumínio 60 cm' }).first(),
      ).toBeVisible()
      await expect(registros.first().locator('time'))
        .toHaveText(/^(hoje|ontem|\d{2}\/\d{2}\/\d{4})/)

      await page.getByLabel('Usuário').selectOption('1')
      await page.getByLabel('Ação').selectOption('PRODUTO_EDITADO')
      await page.getByRole('textbox', { name: 'De' }).fill(eventoNivel.dataHora.slice(0, 10))
      await page.getByRole('textbox', { name: 'Até' }).fill(eventoNivel.dataHora.slice(0, 10))

      await expect(registros).toHaveCount(1)
      await expect(registros.first()).toContainText(
        'Márcia editou 000402 – Nível de Alumínio 60 cm: Estoque mínimo: 3 → 1',
      )
      const parametros = new URL(page.url()).searchParams
      expect(parametros.get('usuarioId')).toBe('1')
      expect(parametros.get('acao')).toBe('PRODUTO_EDITADO')
      expect(parametros.get('de')).toBe(eventoNivel.dataHora.slice(0, 10))
      expect(parametros.get('ate')).toBe(eventoNivel.dataHora.slice(0, 10))
    } finally {
      if (usuarioCriadoId) {
        const limpezaUsuario = await request.delete(`/api/usuarios/${usuarioCriadoId}`, {
          headers: CABECALHOS_ADMIN,
        })
        expect([204, 422]).toContain(limpezaUsuario.status())
      }

      const restauracao = await request.patch(`/api/produtos/${ID_NIVEL}`, {
        headers: CABECALHOS_ADMIN,
        data: { estoqueMinimo: produtoOriginal.estoqueMinimo },
      })
      expect(restauracao.ok()).toBeTruthy()
    }
  })

  test('exibe estado vazio para um período sem eventos', async ({ page }) => {
    await page.goto('/auditoria?de=2999-12-31&ate=2999-12-31')
    await expect(page.getByText('Nenhum registro de auditoria encontrado.')).toBeVisible()
  })

  test('permite tentar novamente quando a consulta falha', async ({ page }) => {
    let falhar = true
    await page.route('**/*', async (route) => {
      const requisicao = route.request()
      const caminho = new URL(requisicao.url()).pathname
      if (requisicao.resourceType() === 'xhr' && caminho.endsWith('/auditoria') && falhar) {
        await route.fulfill({
          status: 503,
          contentType: 'application/json',
          body: JSON.stringify({ mensagem: 'Falha temporária de auditoria.' }),
        })
        return
      }
      await route.continue()
    })

    await page.goto('/auditoria')
    await expect(page.getByRole('button', { name: 'Tentar de novo' })).toBeVisible()
    falhar = false
    await page.getByRole('button', { name: 'Tentar de novo' }).click()
    await expect(page.getByRole('list')).toBeVisible()
  })

  test('carrega os próximos 25 registros ao solicitar mais', async ({ page }) => {
    const eventos = Array.from({ length: 26 }, (_, indice) => ({
      id: indice + 1,
      acao: 'USUARIO_DESATIVADO',
      dataHora: '2026-11-28T11:30:00',
      usuario: { id: 1, nome: 'Márcia' },
      alvo: { tipo: 'USUARIO', id: indice + 1, descricao: `Usuário ${indice + 1}` },
      detalhe: null,
    }))

    await page.route('**/*', async (route) => {
      const requisicao = route.request()
      const url = new URL(requisicao.url())
      if (requisicao.resourceType() === 'xhr' && url.pathname.endsWith('/auditoria')) {
        const limite = Number(url.searchParams.get('limite'))
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify(eventos.slice(0, limite === 25 ? 25 : 26)),
        })
        return
      }
      await route.continue()
    })

    await page.goto('/auditoria')
    const registros = page.getByRole('listitem')
    await expect(registros).toHaveCount(25)
    const requisicao50 = page.waitForRequest((requisicao) => {
      const url = new URL(requisicao.url())
      return url.pathname.endsWith('/auditoria') && url.searchParams.get('limite') === '50'
    })
    await page.getByRole('button', { name: 'Carregar mais' }).click()
    await requisicao50
    await expect(registros).toHaveCount(26)
    await expect(page.getByRole('button', { name: 'Carregar mais' })).toHaveCount(0)
  })
})

test('operador não vê a Auditoria e recebe acesso negado pela URL', async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
  await page.getByRole('button', { name: 'Abrir menu' }).click()
  await expect(
    page.getByRole('navigation', { name: 'Menu principal' }).getByRole('link', { name: /Auditoria/ }),
  ).toHaveCount(0)

  await page.goto('/auditoria')
  await expect(page.getByRole('heading', { name: 'Acesso negado', level: 1 })).toBeVisible()
})
