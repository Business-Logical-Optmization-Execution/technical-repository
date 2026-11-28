// Instância Axios usada pelos cenários de contrato. O destino é sempre
// loopback; o token vem do ambiente. Status HTTP não viram exceção: cada
// cenário afirma o status e o corpo que espera.

import axios from 'axios';
import { loadConfig, normalizeBaseUrl, normalizeToken } from './config.mjs';

export function createClient(options = {}) {
  const config = options.config ?? loadConfig();
  const baseURL = normalizeBaseUrl(options.baseUrl ?? config.baseUrl);
  const token = normalizeToken(options.token ?? config.token);

  return axios.create({
    baseURL,
    timeout: options.timeout ?? 10_000,
    headers: {
      Accept: 'application/json',
      Authorization: `Bearer ${token}`,
    },
    validateStatus: () => true,
  });
}
