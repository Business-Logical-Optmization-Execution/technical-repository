// Rotas HTTP das quatro operações de Depósitos.

import { Router } from 'express';
import { depositoNaoEncontrado } from '../domain/depositos/service.mjs';
import { createGuard } from '../http/guard.mjs';
import { handle } from './handle.mjs';

export function parseIdDeposito(value) {
  const text = String(value ?? '').trim();
  const id = Number(text);
  if (!/^\d+$/.test(text) || !Number.isSafeInteger(id) || id < 1) throw depositoNaoEncontrado(text);
  return id;
}

export function createDepositosRouter({ service, config }) {
  const router = Router();
  const guard = (operation) => createGuard(config, operation);

  router.get('/depositos', guard('GET /depositos'), handle((request, response) => {
    response.status(200).json({ data: service.list(request.query) });
  }));

  router.post('/depositos', guard('POST /depositos'), handle((request, response) => {
    response.status(201).json({ data: service.create(request.body) });
  }));

  router.get('/depositos/:idDeposito', guard('GET /depositos/{idDeposito}'), handle((request, response) => {
    response.status(200).json({ data: service.get(parseIdDeposito(request.params.idDeposito)) });
  }));

  // A especificação declara o 200 desta operação sem o envelope `data`.
  router.put('/depositos/:idDeposito', guard('PUT /depositos/{idDeposito}'), handle((request, response) => {
    const id = parseIdDeposito(request.params.idDeposito);
    response.status(200).json(service.replace(id, request.body));
  }));

  return router;
}
