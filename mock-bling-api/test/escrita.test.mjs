import assert from 'node:assert/strict';
import test from 'node:test';

import { api, produtoValido, readDb } from '../test-support/api.mjs';
import { startMockServer } from '../test-support/server.mjs';

async function criar(server, body) {
  const response = await api(server, 'POST', '/produtos', { body });
  assert.equal(response.status, 201);
  return response.body.data.id;
}

test('POST cria produto simples e permite consultar por detalhe e lista', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const body = produtoValido({
    nome: 'Broca de V�dea 10 mm',
    codigo: '000910',
    preco: 45.9,
    marca: 'Ferragens �ttimos',
    unidade: 'UN',
    dimensoes: { largura: 1, altura: 1, profundidade: 8, unidadeMedida: '1' },
  });

  const created = await api(server, 'POST', '/produtos', { body });
  assert.equal(created.status, 201);
  const id = created.body.data.id;
  assert.equal(Number.isSafeInteger(id), true);

  const detalhe = await api(server, 'GET', `/produtos/${id}`);
  assert.equal(detalhe.status, 200);
  assert.equal(detalhe.body.data.nome, body.nome);
  assert.equal(detalhe.body.data.codigo, body.codigo);
  assert.equal(detalhe.body.data.preco, body.preco);
  assert.equal(detalhe.body.data.marca, body.marca);
  assert.deepEqual(detalhe.body.data.duns, []);

  const lista = await api(server, 'GET', `/produtos?tipo=PS&filtroSaldoEstoque=0&codigos[]=${body.codigo}`);
  assert.equal(lista.status, 200);
  assert.deepEqual(lista.body.data.map((p) => p.id), [id]);
  assert.equal(lista.body.data[0].duns, undefined);
});

test('POST inv�lido devolve 400 e n�o grava', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const antes = await readDb(server);

  const semNome = await api(server, 'POST', '/produtos', {
    body: { tipo: 'P', formato: 'S', situacao: 'A' },
  });
  assert.equal(semNome.status, 400);
  assert.equal(semNome.body.error.type, 'MISSING_REQUIRED_FIELD_ERROR');

  const formatoInvalido = await api(server, 'POST', '/produtos', {
    body: produtoValido({ formato: 'PS' }),
  });
  assert.equal(formatoInvalido.status, 400);
  assert.equal(formatoInvalido.body.error.type, 'VALIDATION_ERROR');

  assert.deepEqual(await readDb(server), antes);
});

test('PATCH preserva marca e atualiza subcampo aninhado', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const id = await criar(
    server,
    produtoValido({
      nome: 'Produto PATCH',
      codigo: '000911',
      preco: 10,
      marca: 'Marca Original',
      dimensoes: { largura: 1, altura: 2, profundidade: 3, unidadeMedida: '1' },
    }),
  );

  const patch = await api(server, 'PATCH', `/produtos/${id}`, {
    body: { preco: 12.5, dimensoes: { altura: 9 } },
  });
  assert.equal(patch.status, 200);
  assert.equal(patch.body.data.id, id);

  const detalhe = await api(server, 'GET', `/produtos/${id}`);
  assert.equal(detalhe.status, 200);
  assert.equal(detalhe.body.data.preco, 12.5);
  assert.equal(detalhe.body.data.marca, 'Marca Original');
  assert.equal(detalhe.body.data.dimensoes.altura, 9);
  assert.equal(detalhe.body.data.dimensoes.largura, 1);
  assert.equal(detalhe.body.data.dimensoes.profundidade, 3);
});

test('PUT substitui campos comuns e pode remover marca anterior', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const id = await criar(
    server,
    produtoValido({ nome: 'Produto PUT', codigo: '000912', marca: 'Marca Antiga', preco: 20 }),
  );

  const put = await api(server, 'PUT', `/produtos/${id}`, {
    body: { nome: 'Produto PUT v2', tipo: 'P', formato: 'S', situacao: 'A', preco: 30 },
  });
  assert.equal(put.status, 200);
  assert.equal(put.body.data.id, id);

  const detalhe = await api(server, 'GET', `/produtos/${id}`);
  assert.equal(detalhe.status, 200);
  assert.equal(detalhe.body.data.nome, 'Produto PUT v2');
  assert.equal(detalhe.body.data.preco, 30);
  assert.notEqual(detalhe.body.data.marca, 'Marca Antiga');
});

test('PUT inv�lido preserva estado e ID inexistente em PUT/PATCH retorna 400 sem criar', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const id = await criar(server, produtoValido({ nome: 'Produto Erro PUT', codigo: '000913', marca: 'M1' }));
  const antes = await api(server, 'GET', `/produtos/${id}`);

  const putInvalido = await api(server, 'PUT', `/produtos/${id}`, {
    body: { nome: 'Sem formato', tipo: 'P', situacao: 'A' },
  });
  assert.equal(putInvalido.status, 400);
  assert.equal(putInvalido.body.error.type, 'MISSING_REQUIRED_FIELD_ERROR');

  const depois = await api(server, 'GET', `/produtos/${id}`);
  assert.deepEqual(depois.body.data, antes.body.data);

  const inexistentePut = await api(server, 'PUT', '/produtos/999999999', {
    body: { nome: 'Novo', tipo: 'P', formato: 'S', situacao: 'A' },
  });
  assert.equal(inexistentePut.status, 400);

  const inexistentePatch = await api(server, 'PATCH', '/produtos/999999999', {
    body: { preco: 1 },
  });
  assert.equal(inexistentePatch.status, 400);

  const lista = await api(server, 'GET', '/produtos?codigos[]=000913&filtroSaldoEstoque=0');
  assert.deepEqual(lista.body.data.map((p) => p.id), [id]);
});

test('duns � ignorado em POST, PUT e PATCH e detalhe sempre retorna []', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const idOmitido = await criar(server, produtoValido({ nome: 'DUNS omitido', codigo: '000920' }));
  const idNull = await criar(server, produtoValido({ nome: 'DUNS null', codigo: '000921', duns: null }));
  const idArray = await criar(server, produtoValido({ nome: 'DUNS []', codigo: '000922', duns: [] }));
  const idLista = await criar(
    server,
    produtoValido({
      nome: 'DUNS lista',
      codigo: '000923',
      duns: [{ codigo: '7891234500001' }],
    }),
  );

  const putNull = await api(server, 'PUT', `/produtos/${idLista}`, {
    body: { nome: 'DUNS lista v2', tipo: 'P', formato: 'S', situacao: 'A', duns: null },
  });
  assert.equal(putNull.status, 200);

  const patchArray = await api(server, 'PATCH', `/produtos/${idLista}`, {
    body: { preco: 99.9, duns: [] },
  });
  assert.equal(patchArray.status, 200);

  const patchLista = await api(server, 'PATCH', `/produtos/${idLista}`, {
    body: { descricaoCurta: 'alterado', duns: [{ codigo: '7899999999999' }] },
  });
  assert.equal(patchLista.status, 200);

  for (const id of [idOmitido, idNull, idArray, idLista]) {
    const detalhe = await api(server, 'GET', `/produtos/${id}`);
    assert.equal(detalhe.status, 200);
    assert.deepEqual(detalhe.body.data.duns, []);
  }

  const lista = await api(
    server,
    'GET',
    '/produtos?filtroSaldoEstoque=0&codigos[]=000920&codigos[]=000921&codigos[]=000922&codigos[]=000923',
  );
  assert.equal(lista.status, 200);
  for (const item of lista.body.data) assert.equal(item.duns, undefined);
});

test('mídia gravada em POST e PATCH aparece como imagemURL na releitura', async (t) => {
  const server = await startMockServer();
  t.after(() => server.stop());

  const primeira = 'https://exemplo.local/imagens/trena.jpg';
  const criado = await api(server, 'POST', '/produtos', {
    body: produtoValido({
      nome: 'Trena 3 m',
      codigo: '000930',
      midia: { imagens: { imagensURL: [{ link: primeira }] } },
    }),
  });
  assert.equal(criado.status, 201);
  const id = criado.body.data.id;

  const detalhe = await api(server, 'GET', `/produtos/${id}`);
  assert.equal(detalhe.status, 200);
  assert.equal(detalhe.body.data.imagemURL, primeira);

  const lista = await api(server, 'GET', '/produtos?codigos[]=000930&filtroSaldoEstoque=0');
  assert.equal(lista.status, 200);
  assert.equal(lista.body.data[0].imagemURL, primeira);

  const segunda = 'https://exemplo.local/imagens/trena-2.jpg';
  const patch = await api(server, 'PATCH', `/produtos/${id}`, {
    body: { midia: { imagens: { imagensURL: [{ link: segunda }] } } },
  });
  assert.equal(patch.status, 200);

  const relido = await api(server, 'GET', `/produtos/${id}`);
  assert.equal(relido.status, 200);
  assert.equal(relido.body.data.imagemURL, segunda);
});
