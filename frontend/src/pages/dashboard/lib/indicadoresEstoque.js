// Os itens já vêm classificados pelo back (A.5); aqui não se classifica de novo.

// Última movimentação registrada no Portal. Vendas feitas no Bling não entram no histórico,
// por isso não se calcula há quanto tempo o produto está sem saldo.
export function calcularUltimaMovimentacao(itens, movimentacoes) {

    return itens
        .filter((item) => item.situacao === 'NEGATIVO' || item.situacao === 'ZERADO')
        .map((produto) => {
            // A lista vem da mais recente para a mais antiga.
            const ultima = movimentacoes.find((mov) => mov.produto.id === produto.id)
            return { produto, dataMov: ultima?.dataMov ?? null }
        })
        // Sem data por último; entre os com data, o mais antigo primeiro.
        .sort((a, b) => {
            if (!a.dataMov || !b.dataMov) {
                return a.dataMov ? -1 : b.dataMov ? 1 : 0
            }
            return a.dataMov.localeCompare(b.dataMov)
        })
}

export function calcularReposicao(itens) {

    return itens
        .map((produto) => ({ produto, falta: Math.max(0, produto.estoqueMinimoEfetivo - produto.quantidade) }))
        .filter(({ falta }) => falta > 0)
        .sort((a, b) => b.falta - a.falta)
}
