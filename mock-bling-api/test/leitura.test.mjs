// Leitura: projeções, filtros combinados, períodos e saldo.

import assert from 'node:assert/strict';
import test from 'node:test';

import { api } from '../test-support/api.mjs';
import { startMockServer } from '../test-support/server.mjs';

const BROCA_3 = 6423817751;
const BROCA_4 = 6423817752;
const BROCA_5 = 6423817753;
const BROCA_6 = 6423817754;
const BROCA_8 = 6423817763;
const PARAFUSO = 6423817755;
const PORCA = 6423817756;
const ARRUELA = 6423817757;
const CHAVE = 6423817758;
const MARTELO = 6423817759;
const SERROTE = 6423817760;
const FITA = 6423817761;
const NIVEL = 6423817762;

function ids(response) {
  return response.body.data.map((produto) => produto.id);
}

function dataHora(value) {
  return encodeURIComponent(value);
}

test('lista usa o DTO de resumo e detalhe usa o DTO completo', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const lista = await api(server, 'GET', '/produtos');
  assert.equal(lista.status, 200);
  assert.ok(Array.isArray(lista.body.data));
  assert.ok(lista.body.data.length > 0);

  for (const produto of lista.body.data) {
    for (const campo of ['marca', 'gtin', 'duns', '_local', 'descricaoComplementar', 'dimensoes']) {
      assert.equal(campo in produto, false, `lista não deve expor ${campo}`);
    }
    assert.deepEqual(Object.keys(produto.estoque), ['saldoVirtualTotal']);
  }

  const detalhe = await api(server, 'GET', `/produtos/${BROCA_3}`);
  assert.equal(detalhe.status, 200);
  const produto = detalhe.body.data;
  assert.equal(produto.id, BROCA_3);
  assert.equal(produto.marca, 'Ferragens Óttimos');
  assert.equal(produto.gtin, '00000000000101');
  assert.deepEqual(produto.duns, []);
  assert.deepEqual(produto.variacoes, []);
  assert.equal(produto._local, undefined);
  assert.equal(produto.estoque.minimo, 10);
  assert.equal(produto.estoque.maximo, 100);
  assert.equal(produto.estoque.saldoVirtualTotal, 5);
});

test('detalhe ausente responde 404 e detalhe negado responde 403', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const ausente = await api(server, 'GET', '/produtos/999');
  assert.equal(ausente.status, 404);
  assert.equal(ausente.body.error.type, 'RESOURCE_NOT_FOUND');

  const negado = await startMockServer({
    env: { BLING_MOCK_DENIED_OPERATIONS: 'GET /produtos/{idProduto}' },
  });
  t.after(() => negado.stop());
  const resposta = await api(negado, 'GET', `/produtos/${BROCA_3}`);
  assert.equal(resposta.status, 403);
  assert.equal(resposta.body.error.type, 'insufficient_scope');
});

test('padrão criterio=1 e limite=100 ordena por inclusão decrescente', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const padrao = await api(server, 'GET', '/produtos');
  assert.equal(padrao.status, 200);
  assert.deepEqual(ids(padrao), [
    BROCA_3,
    BROCA_4,
    PARAFUSO,
    PORCA,
    ARRUELA,
    NIVEL,
    FITA,
    BROCA_8,
  ]);
});

test('paginação respeita a fronteira entre páginas e página vazia', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const paginas = [];
  for (const pagina of [1, 2, 3, 4]) {
    const response = await api(server, 'GET', `/produtos?pagina=${pagina}&limite=3`);
    assert.equal(response.status, 200);
    paginas.push(ids(response));
  }

  assert.deepEqual(paginas, [
    [BROCA_3, BROCA_4, PARAFUSO],
    [PORCA, ARRUELA, NIVEL],
    [FITA, BROCA_8],
    [],
  ]);

  for (const query of ['pagina=0', 'limite=0', 'pagina=abc', 'limite=1.5']) {
    const response = await api(server, 'GET', `/produtos?${query}`);
    assert.equal(response.status, 400, query);
    assert.equal(response.body.error.type, 'VALIDATION_ERROR', query);
  }
});

test('tipo=PS seleciona produtos simples e tipo=S não retorna serviços', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  for (const tipo of ['PS', 'P', 'T']) {
    const response = await api(server, 'GET', `/produtos?tipo=${tipo}`);
    assert.equal(response.status, 200, tipo);
    assert.equal(response.body.data.length, 8, tipo);
  }

  for (const tipo of ['S', 'E', 'C', 'V']) {
    const response = await api(server, 'GET', `/produtos?tipo=${tipo}`);
    assert.equal(response.status, 200, tipo);
    assert.deepEqual(ids(response), [], tipo);
  }

  const invalido = await api(server, 'GET', '/produtos?tipo=X');
  assert.equal(invalido.status, 400);
  assert.equal(invalido.body.error.type, 'VALIDATION_ERROR');
});

test('arrays de IDs, códigos e GTINs preservam zeros iniciais', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const porIds = await api(server, 'GET', `/produtos?idsProdutos[]=${BROCA_3}&idsProdutos[]=${BROCA_4}`);
  assert.equal(porIds.status, 200);
  assert.deepEqual(ids(porIds), [BROCA_3, BROCA_4]);

  const porCodigo = await api(server, 'GET', '/produtos?codigos[]=000101');
  assert.equal(porCodigo.status, 200);
  assert.deepEqual(ids(porCodigo), [BROCA_3]);

  const porCodigos = await api(server, 'GET', '/produtos?codigos[]=000101&codigos[]=000102');
  assert.equal(porCodigos.status, 200);
  assert.deepEqual(ids(porCodigos), [BROCA_3, BROCA_4]);

  const porGtin = await api(server, 'GET', '/produtos?gtins[]=00000000000101');
  assert.equal(porGtin.status, 200);
  assert.deepEqual(ids(porGtin), [BROCA_3]);

  const semResultado = await api(server, 'GET', '/produtos?codigos[]=999999');
  assert.equal(semResultado.status, 200);
  assert.deepEqual(ids(semResultado), []);

  const idInvalido = await api(server, 'GET', '/produtos?idsProdutos[]=abc');
  assert.equal(idInvalido.status, 400);
});

test('nome ignora caixa e idComponente não encontra composições na V1', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const porNome = await api(server, 'GET', '/produtos?nome=broca');
  assert.equal(porNome.status, 200);
  assert.deepEqual(ids(porNome), [BROCA_3, BROCA_4, BROCA_8]);

  const vazio = await api(server, 'GET', '/produtos?nome=inexistente');
  assert.equal(vazio.status, 200);
  assert.deepEqual(ids(vazio), []);

  const componente = await api(server, 'GET', `/produtos?idComponente=${BROCA_3}`);
  assert.equal(componente.status, 200);
  assert.deepEqual(ids(componente), []);
});

test('categoria e loja filtram em conjunto com o saldo', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const categoria = await api(server, 'GET', '/produtos?idCategoria=101');
  assert.equal(categoria.status, 200);
  assert.deepEqual(ids(categoria), [BROCA_3, BROCA_4, BROCA_8]);

  const loja = await api(server, 'GET', '/produtos?idLoja=2');
  assert.equal(loja.status, 200);
  assert.deepEqual(ids(loja), [BROCA_4, PORCA, FITA]);
});

test('criterios 2 a 5 separam ativos, inativos, excluídos e todos', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const ativos = await api(server, 'GET', '/produtos?criterio=2');
  assert.deepEqual(ids(ativos), [BROCA_3, BROCA_4, PARAFUSO, PORCA, FITA, NIVEL, BROCA_8]);

  const inativos = await api(server, 'GET', '/produtos?criterio=3');
  assert.deepEqual(ids(inativos), [ARRUELA]);

  const excluidos = await api(server, 'GET', '/produtos?criterio=4');
  assert.deepEqual(ids(excluidos), [MARTELO]);

  const todos = await api(server, 'GET', '/produtos?criterio=5');
  assert.deepEqual(ids(todos), [
    BROCA_3,
    BROCA_4,
    PARAFUSO,
    PORCA,
    ARRUELA,
    MARTELO,
    FITA,
    NIVEL,
    BROCA_8,
  ]);

  const invalido = await api(server, 'GET', '/produtos?criterio=6');
  assert.equal(invalido.status, 400);
});

test('janela de inclusão aceita exatamente um ano e rejeita um dia a mais', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const exato = await api(
    server,
    'GET',
    `/produtos?dataInclusaoInicial=${dataHora('2024-01-15 10:00:00')}` +
      `&dataInclusaoFinal=${dataHora('2025-01-15 10:00:00')}`,
  );
  assert.equal(exato.status, 200);
  assert.ok(ids(exato).includes(BROCA_3));

  const excedido = await api(
    server,
    'GET',
    `/produtos?dataInclusaoInicial=${dataHora('2024-01-15 10:00:00')}` +
      `&dataInclusaoFinal=${dataHora('2025-01-16 10:00:00')}`,
  );
  assert.equal(excedido.status, 400);
  assert.equal(excedido.body.error.type, 'VALIDATION_ERROR');

  const vazio = await api(
    server,
    'GET',
    `/produtos?nome=inexistente&dataInclusaoInicial=${dataHora('2024-01-01 00:00:00')}` +
      `&dataInclusaoFinal=${dataHora('2025-01-02 00:00:00')}`,
  );
  assert.equal(vazio.status, 400);

  const invertido = await api(
    server,
    'GET',
    `/produtos?dataInclusaoInicial=${dataHora('2024-02-02 00:00:00')}` +
      `&dataInclusaoFinal=${dataHora('2024-02-01 00:00:00')}`,
  );
  assert.equal(invertido.status, 400);
});

test('limites de data são inclusivos e um limite sozinho é aceito', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const noLimite = await api(
    server,
    'GET',
    `/produtos?dataInclusaoInicial=${dataHora('2024-12-01 08:00:00')}` +
      `&dataInclusaoFinal=${dataHora('2024-12-01 08:00:00')}&filtroSaldoEstoque=0`,
  );
  assert.equal(noLimite.status, 200);
  assert.deepEqual(ids(noLimite), [BROCA_6]);

  const somenteInicial = await api(
    server,
    'GET',
    `/produtos?dataInclusaoInicial=${dataHora('2024-12-01 08:00:00')}&filtroSaldoEstoque=0`,
  );
  assert.equal(somenteInicial.status, 200);
  assert.deepEqual(ids(somenteInicial), [BROCA_6]);
});

test('janela de alteração segue a mesma regra de um ano', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const exato = await api(
    server,
    'GET',
    `/produtos?dataAlteracaoInicial=${dataHora('2024-02-01 09:00:00')}` +
      `&dataAlteracaoFinal=${dataHora('2025-02-01 09:00:00')}`,
  );
  assert.equal(exato.status, 200);
  assert.ok(ids(exato).includes(BROCA_3));

  const excedido = await api(
    server,
    'GET',
    `/produtos?dataAlteracaoInicial=${dataHora('2024-02-01 09:00:00')}` +
      `&dataAlteracaoFinal=${dataHora('2025-02-02 09:00:00')}`,
  );
  assert.equal(excedido.status, 400);
});

test('período intersecta categoria e loja', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const response = await api(
    server,
    'GET',
    `/produtos?dataInclusaoInicial=${dataHora('2024-02-01 00:00:00')}` +
      `&dataInclusaoFinal=${dataHora('2025-02-01 00:00:00')}` +
      '&idCategoria=101&idLoja=1',
  );
  assert.equal(response.status, 200);
  assert.deepEqual(ids(response), [BROCA_3, BROCA_4, BROCA_8]);
});

test('data em formato inválido responde 400', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  for (const value of ['2024-01-01', '01/01/2024', '2024-13-01 00:00:00']) {
    const response = await api(server, 'GET', `/produtos?dataInclusaoInicial=${dataHora(value)}`);
    assert.equal(response.status, 400, value);
    assert.equal(response.body.error.type, 'VALIDATION_ERROR', value);
  }
});

test('filtro de saldo compara positivo, zero e negativo e a omissão vale 1', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const base = `/produtos?idsProdutos[]=${BROCA_3}&idsProdutos[]=${BROCA_6}&idsProdutos[]=${BROCA_5}`;

  const omitido = await api(server, 'GET', base);
  assert.equal(omitido.status, 200);
  assert.deepEqual(ids(omitido), [BROCA_3]);

  const positivo = await api(server, 'GET', `${base}&filtroSaldoEstoque=1`);
  assert.deepEqual(ids(positivo), [BROCA_3]);

  const zerado = await api(server, 'GET', `${base}&filtroSaldoEstoque=0`);
  assert.deepEqual(ids(zerado), [BROCA_6]);

  const negativo = await api(server, 'GET', `${base}&filtroSaldoEstoque=2`);
  assert.deepEqual(ids(negativo), [BROCA_5]);

  const invalido = await api(server, 'GET', `${base}&filtroSaldoEstoque=3`);
  assert.equal(invalido.status, 400);
});

test('o depósito escolhido muda o resultado do filtro de saldo', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const base = `/produtos?idsProdutos[]=${BROCA_4}`;

  const totalZerado = await api(server, 'GET', `${base}&filtroSaldoEstoque=0&filtroSaldoEstoqueDeposito=1`);
  assert.equal(totalZerado.status, 200);
  assert.deepEqual(ids(totalZerado), [BROCA_4]);

  const totalPositivo = await api(server, 'GET', `${base}&filtroSaldoEstoque=1&filtroSaldoEstoqueDeposito=2`);
  assert.equal(totalPositivo.status, 200);
  assert.deepEqual(ids(totalPositivo), [BROCA_4]);

  const outroDeposito = await api(server, 'GET', `${base}&filtroSaldoEstoque=1&filtroSaldoEstoqueDeposito=1`);
  assert.deepEqual(ids(outroDeposito), []);

  const depositoInvalido = await api(server, 'GET', `${base}&filtroSaldoEstoqueDeposito=0`);
  assert.equal(depositoInvalido.status, 400);
});
