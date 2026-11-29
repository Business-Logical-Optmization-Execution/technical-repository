// Aceitação do mock contra o recorte oficial de Depósitos e Estoques: cada
// resposta precisa ter um status declarado na operação e um corpo que siga o
// schema daquele status, sem campos a mais.

import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import test from 'node:test';

import { schemaDaResposta, validar } from '../src/schema.mjs';
import { SLICE_PATH } from '../scripts/shared.mjs';
import { api } from '../../../../mock-bling-api/test-support/api.mjs';
import { startMockServer } from '../../../../mock-bling-api/test-support/server.mjs';

const recorte = JSON.parse(await readFile(SLICE_PATH, 'utf8'));
const NIVEL = 6423817762;
const BROCA_5 = 6423817753;

function conferir(operacao, resposta) {
  const [method, path] = operacao.split(' ');
  const { declarado, schema } = schemaDaResposta(recorte, path, method, resposta.status);
  assert.ok(declarado, `${operacao} respondeu ${resposta.status}, que a especificação não declara`);
  if (schema === null) {
    assert.equal(resposta.text, '', `${operacao} ${resposta.status} não deveria ter corpo`);
    return;
  }
  const erros = validar(recorte, schema, resposta.body);
  assert.deepEqual(erros, [], `${operacao} ${resposta.status}: ${erros.join('; ')}`);
}

test('Depósitos: as quatro operações seguem o contrato nos caminhos de sucesso e de erro', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  conferir('GET /depositos', await api(server, 'GET', '/depositos'));
  conferir('GET /depositos/{idDeposito}', await api(server, 'GET', '/depositos/1'));
  conferir('GET /depositos/{idDeposito}', await api(server, 'GET', '/depositos/999'));

  const novo = { descricao: 'Depósito Fundos', situacao: 1, padrao: false, desconsiderarSaldo: false };
  conferir('POST /depositos', await api(server, 'POST', '/depositos', { body: novo }));
  conferir('POST /depositos', await api(server, 'POST', '/depositos', { body: { descricao: 'X' } }));

  conferir('PUT /depositos/{idDeposito}', await api(server, 'PUT', '/depositos/3', { body: { ...novo, situacao: 0 } }));
  conferir('PUT /depositos/{idDeposito}', await api(server, 'PUT', '/depositos/999', { body: novo }));
  conferir('PUT /depositos/{idDeposito}', await api(server, 'PUT', '/depositos/3', { body: {} }));
});

test('Estoques: saldos, lançamento e alteração seguem o contrato nos caminhos de sucesso e de erro', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const ids = `idsProdutos[]=${NIVEL}&idsProdutos[]=${BROCA_5}`;
  conferir('GET /estoques/saldos', await api(server, 'GET', `/estoques/saldos?${ids}`));
  conferir('GET /estoques/saldos', await api(server, 'GET', `/estoques/saldos?${ids}&filtroSaldoEstoque=2`));
  conferir('GET /estoques/saldos', await api(server, 'GET', '/estoques/saldos'));
  conferir('GET /estoques/saldos/{idDeposito}', await api(server, 'GET', `/estoques/saldos/1?${ids}`));
  conferir('GET /estoques/saldos/{idDeposito}', await api(server, 'GET', `/estoques/saldos/999?${ids}`));
  conferir('GET /estoques/saldos/{idDeposito}', await api(server, 'GET', '/estoques/saldos/1'));

  const lancamento = { produto: { id: NIVEL }, deposito: { id: 1 }, operacao: 'E', quantidade: 5, observacoes: 'Portal Óttimos' };
  conferir('POST /estoques', await api(server, 'POST', '/estoques', { body: lancamento }));
  conferir('POST /estoques', await api(server, 'POST', '/estoques', { body: { ...lancamento, operacao: 'X' } }));
  conferir('POST /estoques', await api(server, 'POST', '/estoques', { body: { operacao: 'E' } }));

  conferir('PUT /estoques/{idEstoque}', await api(server, 'PUT', '/estoques/1', { body: { observacoes: 'Conferido' } }));
  conferir('PUT /estoques/{idEstoque}', await api(server, 'PUT', '/estoques/999', { body: { observacoes: 'x' } }));
  conferir('PUT /estoques/{idEstoque}', await api(server, 'PUT', '/estoques/1', { body: { preco: 'caro' } }));
});

test('o validador recusa campo não declarado e tipo errado', () => {
  const { schema } = schemaDaResposta(recorte, '/depositos/{idDeposito}', 'GET', 200);
  const erros = validar(recorte, schema, {
    data: { id: 1, descricao: 'Geral', situacao: '1', padrao: true, desconsiderarSaldo: false, _local: {} },
  });
  assert.equal(erros.length, 2, erros.join('; '));
  assert.ok(erros.some((erro) => erro.includes('situacao')));
  assert.ok(erros.some((erro) => erro.includes('_local')));
});
