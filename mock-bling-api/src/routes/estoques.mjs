// Rotas HTTP das quatro operações de Estoques.

import { Router } from 'express';
import { resourceNotFound } from '../domain/errors.mjs';
import { createGuard } from '../http/guard.mjs';
import { parseIdDeposito } from './depositos.mjs';
import { handle } from './handle.mjs';

function parseIdEstoque(value) {
  const text = String(value ?? '').trim();
  const id = Number(text);
  if (!/^\d+$/.test(text) || !Number.isSafeInteger(id) || id < 1) {
    throw resourceNotFound('Registro de estoque não encontrado', `O registro de estoque ${text} não existe.`);
  }
  return id;
}

export function createEstoquesRouter({ service, config }) {
  const router = Router();
  const guard = (operation) => createGuard(config, operation);

  router.get('/estoques/saldos', guard('GET /estoques/saldos'), handle((request, response) => {
    response.status(200).json({ data: service.saldosTodos(request.query) });
  }));

  router.get(
    '/estoques/saldos/:idDeposito',
    guard('GET /estoques/saldos/{idDeposito}'),
    handle((request, response) => {
      const id = parseIdDeposito(request.params.idDeposito);
      response.status(200).json({ data: service.saldosPorDeposito(id, request.query) });
    }),
  );

  router.post('/estoques', guard('POST /estoques'), handle((request, response) => {
    response.status(201).json({ data: service.lancar(request.body) });
  }));

  router.put('/estoques/:idEstoque', guard('PUT /estoques/{idEstoque}'), handle((request, response) => {
    service.alterar(parseIdEstoque(request.params.idEstoque), request.body);
    response.status(204).end();
  }));

  return router;
}
