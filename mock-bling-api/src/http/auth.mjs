// Autenticação do mock: Bearer fixo configurado no processo.
// Cabeçalho ausente/malformado usa invalid_request; token divergente usa
// invalid_token, conforme a convenção local documentada.

import { sendError } from './errors.mjs';

export function createAuthMiddleware({ token }) {
  return (request, response, next) => {
    const header = request.get('authorization');
    if (header === undefined) {
      return sendError(response, 401, {
        type: 'invalid_request',
        message: 'Cabeçalho Authorization ausente',
        description: 'Envie Authorization: Bearer <token-de-teste>.',
      });
    }

    const match = /^Bearer\s+(\S+)\s*$/i.exec(header.trim());
    if (match === null) {
      return sendError(response, 401, {
        type: 'invalid_request',
        message: 'Cabeçalho Authorization malformado',
        description: 'Use o formato Authorization: Bearer <token-de-teste>.',
      });
    }

    if (match[1] !== token) {
      return sendError(response, 401, {
        type: 'invalid_token',
        message: 'Token inválido',
        description: 'O token informado não corresponde ao token de teste configurado.',
      });
    }

    return next();
  };
}
