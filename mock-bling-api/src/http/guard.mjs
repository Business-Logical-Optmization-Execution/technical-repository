// Guarda por operação: nega escopo antes da cota e da execução.
// Só as quatro operações que declaram 403 no snapshot podem ser negadas.

import { sendError } from './errors.mjs';

export function createGuard(config, operation) {
  return (request, response, next) => {
    if (config.deniedOperations.has(operation)) {
      return sendError(response, 403, {
        type: 'insufficient_scope',
        message: 'Permissão insuficiente',
        description: `A conta simulada não tem permissão para ${operation}.`,
      });
    }

    if (config.quota.mode !== 'off') {
      return sendError(response, 429, {
        type: 'TOO_MANY_REQUESTS',
        message: 'Limite de requisições excedido',
        description:
          `A conta simulada atingiu o limite de ${config.quota.limit} ` +
          `requisições por ${config.quota.period}.`,
        limit: config.quota.limit,
        period: config.quota.period,
      });
    }

    return next();
  };
}
