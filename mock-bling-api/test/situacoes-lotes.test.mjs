import assert from 'node:assert/strict';
import { mkdtemp, readFile, rm, writeFile } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';

import { loadSeed } from '../src/db/seed.mjs';
import { openJsonStore } from '../src/db/json-store.mjs';
import { createProdutoService } from '../src/domain/produtos/service.mjs';
import { api, readDb } from '../test-support/api.mjs';
import { startMockServer } from '../test-support/server.mjs';

const PRODUTO_ATIVO = 6423817751;
const PRODUTO_ATIVO_2 = 6423817752;
const PRODUTO_EXCLUIDO = 6423817759;

function ids(response) {
  return response.body.data.map((produto) => produto.id);
}

test('situação individual A/I/E e remoção por ID seguem os códigos esperados', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const inativar = await api(server, 'PATCH', `/produtos/${PRODUTO_ATIVO}/situacoes`, {
    body: { situacao: 'I' },
  });
  assert.equal(inativar.status, 204);
  assert.equal(inativar.text, '');

  const ativos = await api(server, 'GET', '/produtos?criterio=2');
  assert.equal(ids(ativos).includes(PRODUTO_ATIVO), false);

  const inativos = await api(server, 'GET', '/produtos?criterio=3');
  assert.equal(ids(inativos).includes(PRODUTO_ATIVO), true);

  const reativar = await api(server, 'PATCH', `/produtos/${PRODUTO_ATIVO}/situacoes`, {
    body: { situacao: 'A' },
  });
  assert.equal(reativar.status, 204);

  const excluirPorSituacao = await api(server, 'PATCH', `/produtos/${PRODUTO_ATIVO}/situacoes`, {
    body: { situacao: 'E' },
  });
  assert.equal(excluirPorSituacao.status, 204);

  const excluidos = await api(server, 'GET', `/produtos?criterio=4&idsProdutos[]=${PRODUTO_ATIVO}&filtroSaldoEstoque=1`);
  assert.deepEqual(ids(excluidos), [PRODUTO_ATIVO]);
  assert.equal(excluidos.body.data[0].situacao, 'A');

  const todos = await api(server, 'GET', `/produtos?criterio=5&idsProdutos[]=${PRODUTO_ATIVO}&filtroSaldoEstoque=1`);
  assert.deepEqual(ids(todos), [PRODUTO_ATIVO]);

  const detalheExcluido = await api(server, 'GET', `/produtos/${PRODUTO_ATIVO}`);
  assert.equal(detalheExcluido.status, 404);

  const situacaoInvalida = await api(server, 'PATCH', `/produtos/${PRODUTO_ATIVO_2}/situacoes`, {
    body: { situacao: 'X' },
  });
  assert.equal(situacaoInvalida.status, 400);

  const ausenteSituacao = await api(server, 'PATCH', '/produtos/999999/situacoes', { body: { situacao: 'A' } });
  assert.equal(ausenteSituacao.status, 404);

  const ausenteDelete = await api(server, 'DELETE', '/produtos/999999');
  assert.equal(ausenteDelete.status, 404);

  const deleteIndividual = await api(server, 'DELETE', `/produtos/${PRODUTO_ATIVO_2}`);
  assert.equal(deleteIndividual.status, 204);
  assert.equal(deleteIndividual.text, '');
});

test('operações em lote cobrem 204, sucesso parcial e 400 sem mutação', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const loteSituacao = await api(server, 'POST', '/produtos/situacoes', {
    body: { idsProdutos: [PRODUTO_ATIVO, PRODUTO_ATIVO_2], situacao: 'I' },
  });
  assert.equal(loteSituacao.status, 204);

  const inativos = await api(server, 'GET', `/produtos?criterio=3&idsProdutos[]=${PRODUTO_ATIVO}&idsProdutos[]=${PRODUTO_ATIVO_2}&filtroSaldoEstoque=1`);
  assert.deepEqual(ids(inativos), [PRODUTO_ATIVO, PRODUTO_ATIVO_2]);

  const parcialSituacao = await api(server, 'POST', '/produtos/situacoes', {
    body: { idsProdutos: [PRODUTO_ATIVO, 999999], situacao: 'A' },
  });
  assert.equal(parcialSituacao.status, 200);
  assert.equal(parcialSituacao.body.data.alertas.length, 1);
  assert.equal(parcialSituacao.body.data.alertas[0].id, 999999);
  assert.equal(parcialSituacao.body.data.alertas[0].error.type, 'RESOURCE_NOT_FOUND');

  const parcialDelete = await api(
    server,
    'DELETE',
    `/produtos?idsProdutos[]=${PRODUTO_ATIVO_2}&idsProdutos[]=999999`,
  );
  assert.equal(parcialDelete.status, 200);
  assert.equal(parcialDelete.body.data.alertas.length, 1);
  assert.equal(parcialDelete.body.data.alertas[0].id, 999999);
  assert.equal(parcialDelete.body.data.alertas[0].error.type, 'RESOURCE_NOT_FOUND');

  const antes = await readDb(server);

  const deleteCorpo = await api(server, 'DELETE', '/produtos', {
    body: { idsProdutos: [PRODUTO_ATIVO] },
  });
  assert.equal(deleteCorpo.status, 400);

  const deleteSemIds = await api(server, 'DELETE', '/produtos');
  assert.equal(deleteSemIds.status, 400);

  const deleteIdInvalido = await api(server, 'DELETE', '/produtos?idsProdutos[]=abc');
  assert.equal(deleteIdInvalido.status, 400);

  const situacaoSemIds = await api(server, 'POST', '/produtos/situacoes', {
    body: { situacao: 'A' },
  });
  assert.equal(situacaoSemIds.status, 400);

  const situacaoInvalida = await api(server, 'POST', '/produtos/situacoes', {
    body: { idsProdutos: [PRODUTO_ATIVO], situacao: 'X' },
  });
  assert.equal(situacaoInvalida.status, 400);

  assert.deepEqual(await readDb(server), antes);
});

test('lote com 100 alterações grava uma vez; inválido e sem mudanças não gravam', async (t) => {
  const dir = await mkdtemp(join(tmpdir(), 'bling-writecount-'));
  t.after(() => rm(dir, { recursive: true, force: true }));
  const dbPath = join(dir, 'db.json');

  const base = await loadSeed();
  const produtos = [...base.produtos];
  const ids = [];
  for (let i = 0; i < 100; i += 1) {
    const id = 9100000000 + i;
    ids.push(id);
    produtos.push({
      id,
      nome: `Lote ${i}`,
      codigo: `L${String(i).padStart(3, '0')}`,
      tipo: 'P',
      formato: 'S',
      situacao: 'A',
      dataInclusao: '2025-01-01 00:00:00',
      dataAlteracao: '2025-01-01 00:00:00',
      _local: { excluido: false, lojas: [], saldos: { '1': 1, '2': 0 } },
    });
  }
  await writeFile(dbPath, `${JSON.stringify({ produtos }, null, 2)}\n`, 'utf8');

  const store = await openJsonStore({ dbPath, initialData: {} });
  const service = createProdutoService({ store });

  const alertas = service.changeSituacaoMany(ids, 'I');
  assert.deepEqual(alertas, []);
  assert.equal(service.writeCount(), 1);

  assert.throws(() => service.changeSituacaoMany([], 'I'));
  assert.equal(service.writeCount(), 1);

  const semMudanca = service.changeSituacaoMany(ids, 'I');
  assert.deepEqual(semMudanca, []);
  assert.equal(service.writeCount(), 1);
});

test('lote misto persiste sucessos após reinício e mantém alertas', async (t) => {
  const server1 = await startMockServer({ cleanup: false });
  const dbPath = server1.dbPath;
  const dataDir = server1.dataDir;
  t.after(() => rm(dataDir, { recursive: true, force: true }));

  const resposta = await api(
    server1,
    'DELETE',
    `/produtos?idsProdutos[]=${PRODUTO_ATIVO}&idsProdutos[]=999999`,
  );
  assert.equal(resposta.status, 200);
  assert.equal(resposta.body.data.alertas.length, 1);
  assert.equal(resposta.body.data.alertas[0].id, 999999);

  await server1.stop();

  const server2 = await startMockServer({ dbPath, dataDir, cleanup: false });
  t.after(() => server2.stop());

  const excluido = await api(server2, 'GET', `/produtos?criterio=4&idsProdutos[]=${PRODUTO_ATIVO}&filtroSaldoEstoque=1`);
  assert.deepEqual(ids(excluido), [PRODUTO_ATIVO]);

  const detalhe = await api(server2, 'GET', `/produtos/${PRODUTO_ATIVO}`);
  assert.equal(detalhe.status, 404);

  const banco = JSON.parse(await readFile(dbPath, 'utf8'));
  assert.equal(
    banco.produtos.some((produto) => produto.id === PRODUTO_EXCLUIDO),
    true,
    'seed original preservado para itens não envolvidos no lote',
  );
});
