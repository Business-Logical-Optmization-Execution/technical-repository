// API pública do slice produto
export {
  listarProdutos,
  buscarProduto,
  criarProduto,
  editarProduto,
  inativarProduto,
  listarAnaliseEstoque,
} from './api/produtoApi'
export { calcularSituacao, ordenarPorCriticidade } from './model/situacao'
export { filtrarProdutos } from './lib/buscarPorTermo'
export { formatarLocalizacoes } from './lib/formatarLocalizacoes'
export { FotoProduto } from './ui/FotoProduto'
export { SeloSituacao } from './ui/SeloSituacao'
export { CardProdutoBaixo } from './ui/CardProdutoBaixo'
export { CardProdutoResultado } from './ui/CardProdutoResultado'
