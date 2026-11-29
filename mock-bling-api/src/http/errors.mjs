// Envelope de erro público do Bling. Mantém `type`, `message` e
// `description` dentro de `error`; `fields` só aparece quando aplicável.
// A cota acrescenta `limit` e `period`.

export function apiError({ type, message, description, fields, limit, period }) {
  const error = { type, message, description };
  if (fields !== undefined) error.fields = fields;
  if (limit !== undefined) error.limit = limit;
  if (period !== undefined) error.period = period;
  return { error };
}

export function sendError(response, status, details) {
  return response.status(status).json(apiError(details));
}
