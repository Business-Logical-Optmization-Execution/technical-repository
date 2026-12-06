import axios from 'axios'

// Toda chamada vai para /api/...; o proxy do Vite decide entre mock e Spring.
export const http = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

let usuarioAtualId = null;

export function definirUsuarioAtual(id) {
  usuarioAtualId = id ?? null;
}

http.interceptors.request.use((config) => {
  if (usuarioAtualId !== null) {
    config.headers['X-Usuario-Id'] = String(usuarioAtualId);
  }
  return config;
});

http.interceptors.response.use(
  (resposta) => resposta,
  (erro) => {
    return Promise.reject(erro);
  }
);