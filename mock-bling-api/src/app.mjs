// Montagem do app Express: parser JSON, autenticação, rotas de Produtos,
// Depósitos e Estoques,
// 404 e conversão central de ApiProblem no envelope público.

import express from 'express';
import { ApiProblem } from './domain/errors.mjs';
import { createDepositoService } from './domain/depositos/service.mjs';
import { createEstoqueService } from './domain/estoques/service.mjs';
import { createProdutoService } from './domain/produtos/service.mjs';
import { createAuthMiddleware } from './http/auth.mjs';
import { apiError } from './http/errors.mjs';
import { createDepositosRouter } from './routes/depositos.mjs';
import { createEstoquesRouter } from './routes/estoques.mjs';
import { createProdutosRouter } from './routes/produtos.mjs';
import { createHealthRouter } from './routes/health.mjs';

export function createApp({ store, config }) {
  const app = express();
  app.disable('x-powered-by');
  app.use(express.json({ limit: '1mb' }));
  app.use('/health', createHealthRouter());

  const service = createProdutoService({ store });
  app.use('/Api/v3', createAuthMiddleware(config));
  app.use('/Api/v3', createProdutosRouter({ service, config }));
  app.use('/Api/v3', createDepositosRouter({ service: createDepositoService({ store }), config }));
  app.use('/Api/v3', createEstoquesRouter({ service: createEstoqueService({ store }), config }));

  app.use((request, response) => {
    response.status(404).json(
      apiError({
        type: 'RESOURCE_NOT_FOUND',
        message: 'Recurso não encontrado',
        description: `${request.method} ${request.originalUrl} não existe neste mock.`,
      }),
    );
  });

  app.use((error, request, response, next) => {
    void request;
    void next;
    if (error instanceof ApiProblem) {
      return response.status(error.status).json(apiError(error.details));
    }
    if (error.type === 'entity.parse.failed') {
      return response.status(400).json(
        apiError({
          type: 'VALIDATION_ERROR',
          message: 'Corpo JSON inválido',
          description: 'Não foi possível interpretar o corpo da requisição como JSON.',
        }),
      );
    }
    console.error(error);
    return response.status(500).json(
      apiError({
        type: 'SERVER_ERROR',
        message: 'Erro interno do mock',
        description: 'A operação falhou antes de produzir uma resposta.',
      }),
    );
  });

  return app;
}
