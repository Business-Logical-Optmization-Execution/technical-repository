// Verificação operacional fora de /Api/v3; não faz parte do contrato do Bling.

import { Router } from 'express';

export function createHealthRouter() {
  const router = Router();
  router.get('/', (request, response) => {
    response.status(200).json({ status: 'ok' });
  });
  return router;
}
