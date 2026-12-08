// Erro de domínio com status HTTP e envelope público do Bling.
// O tratador central em app.mjs converte ApiProblem em resposta JSON.

export class ApiProblem extends Error {
  constructor(status, details) {
    super(details.message);
    this.name = 'ApiProblem';
    this.status = status;
    this.details = details;
  }
}

export function missingField(name) {
  return new ApiProblem(400, {
    type: 'MISSING_REQUIRED_FIELD_ERROR',
    message: `Campo obrigatório ausente: ${name}`,
    description: `O campo ${name} é obrigatório no cadastro de produto.`,
    fields: [{ code: 400, msg: 'Campo obrigatório', element: name }],
  });
}

export function invalidField(name, message) {
  return new ApiProblem(400, {
    type: 'VALIDATION_ERROR',
    message: `Valor inválido para ${name}`,
    description: message,
    fields: [{ code: 400, msg: message, element: name }],
  });
}

export function validationError(message, description) {
  return new ApiProblem(400, {
    type: 'VALIDATION_ERROR',
    message,
    description,
  });
}

export function notFound(description = 'O produto informado não existe ou foi excluído.') {
  return new ApiProblem(404, {
    type: 'RESOURCE_NOT_FOUND',
    message: 'Produto não encontrado',
    description,
  });
}

// Variantes genéricas para os recursos além de Produtos (depósitos, estoques).

export function resourceNotFound(message, description) {
  return new ApiProblem(404, { type: 'RESOURCE_NOT_FOUND', message, description });
}

export function requiredField(name, context) {
  return new ApiProblem(400, {
    type: 'MISSING_REQUIRED_FIELD_ERROR',
    message: `Campo obrigatório ausente: ${name}`,
    description: `O campo ${name} é obrigatório ${context}.`,
    fields: [{ code: 400, msg: 'Campo obrigatório', element: name }],
  });
}
