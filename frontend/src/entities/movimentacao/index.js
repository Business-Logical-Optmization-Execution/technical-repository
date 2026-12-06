// API pública do slice movimentacao
export { listarMovimentacoes, criarMovimentacao, listarProdutosMovimentados } from './api/movimentacaoApi'
export { MOTIVOS_SAIDA, ROTULOS_TIPO, ROTULOS_ORIGEM } from './config/motivos'
export { calcularQuantidadeDepois } from './lib/calcular'
export { fraseConfirmacao, fraseHistorico, fraseSucesso, textoJustificativa } from './lib/frases'
export { SeloOrigem } from './ui/SeloOrigem'
