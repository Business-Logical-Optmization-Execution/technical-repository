// F5 — Saída e erros do Bling.
//
// Dados alterados: o cenário de entrada muda o saldo do Nível de Alumínio
// (2 -> 7) e restaura para 2 com um AJUSTE no finally. Os demais cenários
// interceptam só o POST /api/movimentacoes e não tocam no seed.
import { test, expect } from '@playwright/test'
import { entrar, USUARIOS } from './apoio.js'

const NIVEIS = { produtoId: 6423817762, sku: '000402', nome: 'Nível de Alumínio 60 cm' }
const RONALDO_ID = 3
const ROTA_POST = '**/api/movimentacoes'

// O produto precisa carregar antes: a interceptação entra depois do goto e
// responde só ao POST. GETs e outras rotas seguem para o mock.
async function interceptarPost(page, responder) {
  await page.route(ROTA_POST, async (route) => {
    if (route.request().method() !== 'POST') {
      return route.continue()
    }
    await responder(route)
  })
}

function avisoJson(route, status, corpo) {
  return route.fulfill({
    status,
    contentType: 'application/json',
    body: JSON.stringify(corpo),
  })
}

async function abrirConfirmacao(page, rota, quantidade) {
  await page.goto('/produtos/' + NIVEIS.produtoId + '/' + rota)
  await page.getByLabel(rota === 'entrada' ? 'Quantidade recebida' : 'Quantidade').fill(String(quantidade))
  await page.getByRole('button', { name: rota === 'entrada' ? 'Registrar entrada' : 'Registrar saída' }).click()
  await expect(page.getByRole('dialog')).toBeVisible()
}

test.beforeEach(async ({ page }) => {
  await entrar(page, USUARIOS.ronaldo)
})

test('entrada de 5 no Nível mostra o toast com 7 un.', async ({ page, request }) => {
  await abrirConfirmacao(page, 'entrada', 5)

  try {
    await page.getByRole('button', { name: 'Confirmar alteração' }).click()
    await expect(page.getByText('Entrada registrada. Quantidade agora: 7 un.')).toBeVisible()
  } finally {
    // Isolamento (R4): devolve o saldo do seed antes de qualquer outro teste.
    await request.post('/api/movimentacoes', {
      headers: { 'X-Usuario-Id': String(RONALDO_ID) },
      data: {
        produtoId: NIVEIS.produtoId,
        usuarioId: RONALDO_ID,
        tipo: 'AJUSTE',
        quantidade: 2,
        observacao: 'Restauração do saldo feita pelo teste F5.',
      },
    })
  }
})

test('saída de 100 bloqueia o botão antes do modal', async ({ page }) => {
  await page.goto('/produtos/' + NIVEIS.produtoId + '/saida')
  await page.getByLabel('Quantidade').fill('100')

  await expect(page.getByText(/Não dá para tirar 100 un\./)).toBeVisible()
  await expect(page.getByRole('button', { name: 'Registrar saída' })).toBeDisabled()
})

test('o motivo da saída oferece só Avaria e Outro', async ({ page }) => {
  await page.goto('/produtos/' + NIVEIS.produtoId + '/saida')

  const motivos = page.getByRole('group', { name: /Motivo/ })
  await expect(motivos.getByRole('radio')).toHaveCount(2)
  await expect(motivos.getByRole('radio', { name: 'Avaria' })).toBeVisible()
  await expect(motivos.getByRole('radio', { name: 'Outro' })).toBeVisible()
})

test('NAO_APLICADO mostra a mensagem do back e permite tentar de novo', async ({ page }) => {
  await abrirConfirmacao(page, 'entrada', 5)
  await interceptarPost(page, (route) => avisoJson(route, 503, {
    status: 503,
    mensagem: 'Não foi possível falar com o Bling. Tente de novo.',
    erros: [],
    resultado: 'NAO_APLICADO',
  }))

  await page.getByRole('button', { name: 'Confirmar alteração' }).click()

  await expect(page.getByText('Não foi possível falar com o Bling. Tente de novo.')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Tentar de novo' })).toBeVisible()

  // R5: os dados continuam no formulário depois de voltar.
  await page.getByRole('dialog').getByRole('button', { name: 'Voltar' }).click()
  await expect(page.getByLabel('Quantidade recebida')).toHaveValue('5')
})

test('INCERTO orienta conferir o saldo e não oferece reenvio', async ({ page }) => {
  await abrirConfirmacao(page, 'entrada', 5)
  await interceptarPost(page, (route) => avisoJson(route, 503, {
    status: 503,
    mensagem: 'O Bling não confirmou o lançamento. Confira a quantidade antes de registrar de novo.',
    erros: [],
    resultado: 'INCERTO',
    produtoId: NIVEIS.produtoId,
  }))

  await page.getByRole('button', { name: 'Confirmar alteração' }).click()

  await expect(page.getByText('O Bling não confirmou o lançamento. Confira a quantidade antes de registrar de novo.')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Tentar de novo' })).toHaveCount(0)
})

test('POST sem resposta é tratado como INCERTO', async ({ page }) => {
  await abrirConfirmacao(page, 'entrada', 5)
  await interceptarPost(page, (route) => route.abort('failed'))

  await page.getByRole('button', { name: 'Confirmar alteração' }).click()

  await expect(page.getByText('Não foi possível confirmar se a movimentação foi registrada. Seus dados foram mantidos; confira a quantidade no Detalhe.')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Tentar de novo' })).toHaveCount(0)
})

test('201 com aviso (PARCIAL) fecha como sucesso e não pede reenvio', async ({ page }) => {
  await abrirConfirmacao(page, 'entrada', 5)
  await interceptarPost(page, (route) => avisoJson(route, 201, {
    id: null,
    tipo: 'ENTRADA',
    quantidade: 5,
    quantidadeAntes: 2,
    quantidadeDepois: 7,
    motivo: null,
    observacao: null,
    documento: null,
    blingLancamentoId: 9011,
    dataMov: '2026-12-06T10:00:00',
    produto: NIVEIS,
    usuario: { id: RONALDO_ID, nome: 'Ronaldo' },
    aviso: {
      resultado: 'PARCIAL',
      mensagem: 'Lançado no Bling, mas o histórico do Portal não foi gravado. Não registre de novo.',
    },
  }))

  await page.getByRole('button', { name: 'Confirmar alteração' }).click()

  await expect(page.getByText('Lançado no Bling, mas o histórico do Portal não foi gravado. Não registre de novo. Quantidade agora: 7 un.')).toBeVisible()
  await expect(page.getByRole('dialog')).toHaveCount(0)
  await expect(page.getByRole('button', { name: 'Tentar de novo' })).toHaveCount(0)
})
