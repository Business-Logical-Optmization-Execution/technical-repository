// Estoques: saldos por depósito e totais, filtro de saldo e lançamentos E, S e B.

import assert from 'node:assert/strict';
import test from 'node:test';

import { api, readDb } from '../test-support/api.mjs';
import { startMockServer } from '../test-support/server.mjs';

const BROCA_3 = 6423817751;
const BROCA_4 = 6423817752;
const BROCA_5 = 6423817753;
const BROCA_6 = 6423817754;
const MARTELO = 6423817759;
const NIVEL = 6423817762;

function saldos(...ids) {
  return ids.map((id) => `idsProdutos[]=${id}`).join('&');
}

function lancamento(overrides = {}) {
  return { produto: { id: NIVEL }, deposito: { id: 1 }, operacao: 'E', quantidade: 5, ...overrides };
}

test('saldo por depósito devolve físico e virtual iguais, sem saldoMultiempresa', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const resposta = await api(server, 'GET', `/estoques/saldos/1?${saldos(NIVEL)}`);
  assert.equal(resposta.status, 200);
  assert.deepEqual(resposta.body, {
    data: [{ produto: { id: NIVEL, codigo: '000402' }, saldoFisicoTotal: 2, saldoVirtualTotal: 2 }],
  });
});

test('filtro de saldo tem padrão 1 (positivo) e aceita 0 e 2', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const ids = saldos(BROCA_3, BROCA_4, BROCA_5, BROCA_6, NIVEL);
  const padrao = await api(server, 'GET', `/estoques/saldos/1?${ids}`);
  assert.deepEqual(padrao.body.data.map((item) => item.produto.id), [BROCA_3, NIVEL]);

  const zerados = await api(server, 'GET', `/estoques/saldos/1?${ids}&filtroSaldoEstoque=0`);
  assert.deepEqual(zerados.body.data.map((item) => item.produto.id), [BROCA_4, BROCA_6]);

  const negativos = await api(server, 'GET', `/estoques/saldos/1?${ids}&filtroSaldoEstoque=2`);
  assert.deepEqual(negativos.body.data, [
    { produto: { id: BROCA_5, codigo: '000103' }, saldoFisicoTotal: -1, saldoVirtualTotal: -1 },
  ]);

  const invalido = await api(server, 'GET', `/estoques/saldos/1?${ids}&filtroSaldoEstoque=3`);
  assert.equal(invalido.status, 400);
});

test('saldos de todos os depósitos trazem a lista por depósito e o total', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const resposta = await api(server, 'GET', `/estoques/saldos?${saldos(BROCA_4)}`);
  assert.equal(resposta.status, 200);
  assert.deepEqual(resposta.body.data, [
    {
      produto: { id: BROCA_4, codigo: '000102' },
      saldoFisicoTotal: 3,
      saldoVirtualTotal: 3,
      depositos: [
        { id: 1, saldoFisico: 0, saldoVirtual: 0 },
        { id: 2, saldoFisico: 3, saldoVirtual: 3 },
      ],
    },
  ]);
});

test('saldos exigem idsProdutos[], ignoram excluídos e respeitam codigos[]', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const semIds = await api(server, 'GET', '/estoques/saldos/1');
  assert.equal(semIds.status, 400);
  assert.equal(semIds.body.error.type, 'VALIDATION_ERROR');

  const excluido = await api(server, 'GET', `/estoques/saldos/1?${saldos(MARTELO)}`);
  assert.deepEqual(excluido.body.data, [], 'produto excluído não aparece');

  const porCodigo = await api(server, 'GET', `/estoques/saldos/1?${saldos(BROCA_3, NIVEL)}&codigos[]=000402`);
  assert.deepEqual(porCodigo.body.data.map((item) => item.produto.id), [NIVEL]);

  const depositoAusente = await api(server, 'GET', `/estoques/saldos/999?${saldos(NIVEL)}`);
  assert.equal(depositoAusente.status, 404);
  assert.equal(depositoAusente.body.error.type, 'RESOURCE_NOT_FOUND');
});

test('entrada soma, saída subtrai até negativo e balanço define o saldo', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const entrada = await api(server, 'POST', '/estoques', { body: lancamento({ observacoes: 'Portal Óttimos · Ronaldo' }) });
  assert.equal(entrada.status, 201);
  assert.deepEqual(entrada.body, { data: { id: 1 } });

  const depoisEntrada = await api(server, 'GET', `/estoques/saldos/1?${saldos(NIVEL)}`);
  assert.equal(depoisEntrada.body.data[0].saldoFisicoTotal, 7);

  const saida = await api(server, 'POST', '/estoques', { body: lancamento({ operacao: 'S', quantidade: 10 }) });
  assert.equal(saida.status, 201);
  const negativo = await api(server, 'GET', `/estoques/saldos/1?${saldos(NIVEL)}&filtroSaldoEstoque=2`);
  assert.equal(negativo.body.data[0].saldoFisicoTotal, -3);

  const balanco = await api(server, 'POST', '/estoques', { body: lancamento({ operacao: 'B', quantidade: 0 }) });
  assert.equal(balanco.status, 201);
  const zerado = await api(server, 'GET', `/estoques/saldos/1?${saldos(NIVEL)}&filtroSaldoEstoque=0`);
  assert.equal(zerado.body.data[0].saldoFisicoTotal, 0);

  const outroDeposito = await api(server, 'GET', `/estoques/saldos?${saldos(NIVEL)}&filtroSaldoEstoque=0`);
  assert.deepEqual(outroDeposito.body.data[0].depositos, [
    { id: 1, saldoFisico: 0, saldoVirtual: 0 },
    { id: 2, saldoFisico: 0, saldoVirtual: 0 },
  ]);

  const db = await readDb(server);
  assert.deepEqual(db.estoques.map((item) => [item.id, item.operacao, item.quantidade]), [
    [1, 'E', 5],
    [2, 'S', 10],
    [3, 'B', 0],
  ]);
  assert.equal(db.estoques[0].observacoes, 'Portal Óttimos · Ronaldo');
  assert.deepEqual(db.estoques[0]._local, { saldoAnterior: 2, saldoPosterior: 7 });
});

test('o saldo lançado aparece também no saldo da listagem de produtos', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  await api(server, 'POST', '/estoques', { body: lancamento() });
  const detalhe = await api(server, 'GET', `/produtos/${NIVEL}`);
  assert.equal(detalhe.body.data.estoque.saldoVirtualTotal, 7);
});

test('lançamento valida campos obrigatórios, operação, quantidade, produto e depósito', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const casos = [
    [{ deposito: { id: 1 }, operacao: 'E', quantidade: 1 }, 'MISSING_REQUIRED_FIELD_ERROR', 'produto'],
    [lancamento({ deposito: {} }), 'MISSING_REQUIRED_FIELD_ERROR', 'deposito.id'],
    [lancamento({ operacao: undefined }), 'MISSING_REQUIRED_FIELD_ERROR', 'operacao'],
    [lancamento({ quantidade: undefined }), 'MISSING_REQUIRED_FIELD_ERROR', 'quantidade'],
    [lancamento({ operacao: 'X' }), 'VALIDATION_ERROR', 'operacao'],
    [lancamento({ quantidade: 0 }), 'VALIDATION_ERROR', 'quantidade'],
    [lancamento({ operacao: 'S', quantidade: -2 }), 'VALIDATION_ERROR', 'quantidade'],
    [lancamento({ operacao: 'B', quantidade: -1 }), 'VALIDATION_ERROR', 'quantidade'],
    [lancamento({ quantidade: '5' }), 'VALIDATION_ERROR', 'quantidade'],
    [lancamento({ produto: { id: 999 } }), 'VALIDATION_ERROR', 'produto'],
    [lancamento({ produto: { id: MARTELO } }), 'VALIDATION_ERROR', 'produto'],
    [lancamento({ deposito: { id: 999 } }), 'VALIDATION_ERROR', 'deposito'],
    [lancamento({ preco: -1 }), 'VALIDATION_ERROR', 'preco'],
  ];

  for (const [body, tipo, elemento] of casos) {
    const resposta = await api(server, 'POST', '/estoques', { body });
    assert.equal(resposta.status, 400, JSON.stringify(body));
    assert.equal(resposta.body.error.type, tipo, JSON.stringify(body));
    assert.equal(resposta.body.error.fields[0].element, elemento, JSON.stringify(body));
  }

  const db = await readDb(server);
  assert.deepEqual(db.estoques, [], 'nenhum lançamento inválido grava');
});

test('lançamento em depósito inativo é recusado', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  await api(server, 'PUT', '/depositos/2', {
    body: { descricao: 'Depósito Loja 2', situacao: 0, padrao: false, desconsiderarSaldo: false },
  });
  const resposta = await api(server, 'POST', '/estoques', { body: lancamento({ deposito: { id: 2 } }) });
  assert.equal(resposta.status, 400);
  assert.equal(resposta.body.error.fields[0].element, 'deposito');
});

test('alteração de lançamento muda preço, custo e observações e responde 204', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  await api(server, 'POST', '/estoques', { body: lancamento() });
  const alterado = await api(server, 'PUT', '/estoques/1', {
    body: { preco: 49.9, precoCusto: 20, observacoes: 'Conferido' },
  });
  assert.equal(alterado.status, 204);
  assert.equal(alterado.text, '');

  const db = await readDb(server);
  assert.equal(db.estoques[0].preco, 49.9);
  assert.equal(db.estoques[0].custo, 20);
  assert.equal(db.estoques[0].observacoes, 'Conferido');

  const vazio = await api(server, 'PUT', '/estoques/1', { body: {} });
  assert.equal(vazio.status, 400);
  assert.equal(vazio.body.error.type, 'EMPTY_REQUEST_BODY');

  const ausente = await api(server, 'PUT', '/estoques/999', { body: { observacoes: 'x' } });
  assert.equal(ausente.status, 404);
});

test('lançamentos persistem após reinício e a cota não grava nada', async (t) => {
  const primeiro = await startMockServer({ cleanup: false });
  await api(primeiro, 'POST', '/estoques', { body: lancamento() });
  await primeiro.stop();

  const segundo = await startMockServer({ dbPath: primeiro.dbPath, dataDir: primeiro.dataDir, env: { BLING_MOCK_QUOTA: 'second' } });
  t.after(() => segundo.stop());

  const cota = await api(segundo, 'POST', '/estoques', { body: lancamento() });
  assert.equal(cota.status, 429);

  const db = await readDb(segundo);
  assert.equal(db.estoques.length, 1);
  const nivel = db.produtos.find((produto) => produto.id === NIVEL);
  assert.equal(nivel._local.saldos['1'], 7);
});
