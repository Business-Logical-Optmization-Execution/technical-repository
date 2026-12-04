export function formatarLocalizacao(produto) {

    const localizacao = produto.localizacao ?? '';

    if (!localizacao) {
        return 'Sem localização';
    }

    return localizacao;
}