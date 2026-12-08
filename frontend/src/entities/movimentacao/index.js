// API pública do slice movimentacao
export { listarMovimentacoes, criarMovimentacao, listarProdutosMovimentados } from './api/movimentacaoApi'
export { MOTIVOS_SAIDA, ROTULOS_TIPO } from './config/motivos'
export { calcularQuantidadeDepois } from './lib/calcular'
export { fraseAviso, fraseConfirmacao, fraseHistorico, fraseSucesso, textoJustificativa } from './lib/frases'
