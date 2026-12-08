import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

// #81: totais do resumo, reposição pelo saldo com sinal e última movimentação sem duração.
// Os totais do catálogo são fixos no seed (9/5/2/1); movimentacoesHoje muda com os testes de escrita.

const ID_BROCA_5 = 6423817753

const card = (page, rotulo) => page.getByText(rotulo, { exact: true }).locator('..')
const painel = (page, titulo) => page.getByRole('heading', { name: titulo, level: 2 }).locator('..')
const linha = (lista, nome) => lista.getByRole('listitem').filter({ hasText: nome })

test.beforeEach(async ({ page }) => {
  await entrar(page, USUARIOS.marcia)
})

test('os cards mostram os totais do resumo, iguais aos da análise', async ({ page, request }) => {
  const analise = await (await request.get('/api/analise-estoque')).json()
  const contar = (situacao) => analise.filter((item) => item.situacao === situacao).length

  await page.goto('/dashboard')

  await expect(card(page, 'Produtos ativos')).toContainText('9')
  await expect(card(page, 'Com estoque baixo')).toContainText('5')
  await expect(card(page, 'Zerados')).toContainText('2 zerados · 1 negativo')
  expect([contar('BAIXO'), contar('ZERADO'), contar('NEGATIVO')]).toEqual([5, 2, 1])
})

test('a página não busca mais o catálogo inteiro', async ({ page }) => {
  const chamadas = []
  page.on('request', (requisicao) => chamadas.push(new URL(requisicao.url()).pathname))

  await page.goto('/dashboard')
  await expect(page.getByRole('heading', { name: 'Reposição', level: 2 })).toBeVisible()

  expect(chamadas).toContain('/api/analise-estoque')
  expect(chamadas).not.toContain('/api/produtos')
})

test('reposição: Broca 5 mm negativa pede 11 un. e a Fita Métrica não aparece', async ({ page }) => {
  await page.goto('/dashboard')
  const reposicao = painel(page, 'Reposição')

  const broca = linha(reposicao, 'Broca Aço Rápido 5 mm')
  await expect(broca).toContainText('Negativo')
  await expect(broca).toContainText('Faltam 11 un. para atingir o mínimo')
  await expect(linha(reposicao, 'Fita Métrica')).toHaveCount(0)
  // Lista única, da maior para a menor falta.
  await expect(reposicao.getByRole('listitem').first()).toContainText('Porca Sextavada 1/4')
})

test('sem saldo: zerados e negativos sem movimentação mostram "Sem data registrada"', async ({ page }) => {
  await page.goto('/dashboard')
  const semSaldo = painel(page, 'Sem saldo')

  await expect(semSaldo.getByRole('listitem')).toHaveCount(3)
  await expect(linha(semSaldo, 'Broca Aço Rápido 5 mm')).toContainText('Sem data registrada')
  await expect(linha(semSaldo, 'Broca Aço Rápido 4 mm')).toContainText('Sem data registrada')
  await expect(semSaldo).not.toContainText(/há \d+ dia|Zerou hoje/)
})

test('sem saldo: com movimentação no Portal, mostra a data local da última', async ({ page }) => {
  // Resposta simulada só para a lista: nenhum dado do mock é alterado.
  await page.route('**/api/movimentacoes', (route) => route.fulfill({
    json: [{ id: 1, tipo: 'SAIDA', quantidade: -3, dataMov: '2026-11-20T14:30:00',
      produto: { id: ID_BROCA_5, sku: '000301', nome: 'Broca Aço Rápido 5 mm' }, usuario: { id: 3, nome: 'Ronaldo' } }],
  }))

  await page.goto('/dashboard')
  const semSaldo = painel(page, 'Sem saldo')

  await expect(linha(semSaldo, 'Broca Aço Rápido 5 mm'))
    .toContainText('Última movimentação registrada no Portal: 20/11/2026 · 14:30')
  // Com data vem antes de sem data.
  await expect(semSaldo.getByRole('listitem').first()).toContainText('Broca Aço Rápido 5 mm')
})
