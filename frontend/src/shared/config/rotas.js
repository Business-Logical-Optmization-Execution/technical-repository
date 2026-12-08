// Rotas do front (seção 3.4 do plano). Rotas com parâmetro são funções.
export const ROTAS = {
  login: '/login',
  inicio: '/',
  busca: '/busca',
  buscaPor: (termo) => `/busca?q=${encodeURIComponent(termo)}`,
  novoProduto: '/produtos/novo',
  produto: (id) => `/produtos/${id}`,
  registrarEntrada: (id) => `/produtos/${id}/entrada`,
  registrarSaida: (id) => `/produtos/${id}/saida`,
  ajustarContagem: (id) => `/produtos/${id}/ajuste`,
  historico: '/historico',
  analise: '/analise',
  usuarios: '/usuarios',
  dashboard: '/dashboard',
  perfil: '/perfil',
  configuracoes: '/configuracoes',
  auditoria: '/auditoria',
}
