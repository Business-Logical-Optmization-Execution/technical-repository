// Rotas HTTP das nove operações de Produtos. A validação de query e de corpo
// acontece antes de qualquer gravação; o serviço concentra as regras.

import { Router } from 'express';
import {
  invalidField,
  missingField,
  notFound,
  validationError,
} from '../domain/errors.mjs';
import { readArrayQuery } from '../domain/produtos/filters.mjs';
import { createGuard } from '../http/guard.mjs';

const SITUACOES = ['A', 'I', 'E'];

function handle(handler) {
  return (request, response, next) => {
    try {
      handler(request, response);
    } catch (error) {
      next(error);
    }
  };
}

function parseId(value) {
  const text = String(value ?? '').trim();
  if (!/^\d+$/.test(text)) throw notFound();
  const id = Number(text);
  if (!Number.isSafeInteger(id) || id < 1) throw notFound();
  return id;
}

function parseIdValue(value, field) {
  const text = String(value ?? '').trim();
  if (!/^\d+$/.test(text)) {
    throw invalidField(field, 'Todos os IDs devem ser inteiros positivos.');
  }
  const id = Number(text);
  if (!Number.isSafeInteger(id) || id < 1) {
    throw invalidField(field, 'Todos os IDs devem ser inteiros positivos.');
  }
  return id;
}

function readIdsFromQuery(query) {
  const values = readArrayQuery(query, 'idsProdutos');
  if (values.length === 0) {
    throw validationError(
      'IDs ausentes',
      'Envie idsProdutos[] repetido na query; IDs no corpo não são aceitos nesta operação.',
    );
  }
  return values.map((value) => parseIdValue(value, 'idsProdutos[]'));
}

function readBodyObject(body) {
  if (body === null || typeof body !== 'object' || Array.isArray(body)) {
    throw validationError('Corpo inválido', 'Envie um objeto JSON.');
  }
  return body;
}

function readSituacao(body) {
  const source = readBodyObject(body);
  if (source.situacao === undefined || source.situacao === null) throw missingField('situacao');
  if (!SITUACOES.includes(source.situacao)) {
    throw invalidField('situacao', 'Valores aceitos: "A", "I" ou "E".');
  }
  return source.situacao;
}

function readBatchSituacoes(body) {
  const source = readBodyObject(body);
  if (!Array.isArray(source.idsProdutos) || source.idsProdutos.length === 0) {
    throw validationError('IDs ausentes', 'Envie idsProdutos como uma lista não vazia.');
  }
  const ids = source.idsProdutos.map((value) => parseIdValue(value, 'idsProdutos'));
  const situacao = readSituacao(source);
  return { ids, situacao };
}

function sendBatchResult(response, alertas) {
  if (alertas.length === 0) return response.status(204).end();
  return response.status(200).json({ data: { alertas } });
}

export function createProdutosRouter({ service, config }) {
  const router = Router();
  const guard = (operation) => createGuard(config, operation);

  router.get('/produtos', guard('GET /produtos'), handle((request, response) => {
    response.status(200).json({ data: service.list(request.query) });
  }));

  router.post('/produtos', guard('POST /produtos'), handle((request, response) => {
    response.status(201).json({ data: service.create(request.body) });
  }));

  router.delete('/produtos', guard('DELETE /produtos'), handle((request, response) => {
    sendBatchResult(response, service.removeMany(readIdsFromQuery(request.query)));
  }));

  router.post('/produtos/situacoes', guard('POST /produtos/situacoes'), handle((request, response) => {
    const { ids, situacao } = readBatchSituacoes(request.body);
    sendBatchResult(response, service.changeSituacaoMany(ids, situacao));
  }));

  router.get('/produtos/:idProduto', guard('GET /produtos/{idProduto}'), handle((request, response) => {
    response.status(200).json({ data: service.get(parseId(request.params.idProduto)) });
  }));

  router.put('/produtos/:idProduto', guard('PUT /produtos/{idProduto}'), handle((request, response) => {
    const id = parseId(request.params.idProduto);
    response.status(200).json({ data: service.replace(id, request.body) });
  }));

  router.patch('/produtos/:idProduto', guard('PATCH /produtos/{idProduto}'), handle((request, response) => {
    const id = parseId(request.params.idProduto);
    response.status(200).json({ data: service.patch(id, request.body) });
  }));

  router.delete('/produtos/:idProduto', guard('DELETE /produtos/{idProduto}'), handle((request, response) => {
    service.remove(parseId(request.params.idProduto));
    response.status(204).end();
  }));

  router.patch(
    '/produtos/:idProduto/situacoes',
    guard('PATCH /produtos/{idProduto}/situacoes'),
    handle((request, response) => {
      const id = parseId(request.params.idProduto);
      service.changeSituacao(id, readSituacao(request.body));
      response.status(204).end();
    }),
  );

  return router;
}
