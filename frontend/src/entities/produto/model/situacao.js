export function calcularSituacao(produto) {

    if (produto.quantidade < 0) {
        return 'NEGATIVO';
    }

    if (produto.quantidade === 0) {
        return 'ZERADO';
    }

    if (produto.quantidade <= produto.estoqueMinimoEfetivo) {
        return 'BAIXO';
    }

    return 'OK';
}

function razaoDoMinimo(produto) {

    if (produto.estoqueMinimoEfetivo > 0) {
        return produto.quantidade / produto.estoqueMinimoEfetivo;
    }

    return Infinity;
}

export function ordenarPorCriticidade(lista) {

    const prioridade = (s) => {
        if (s === 'NEGATIVO') return 1;
        if (s === 'ZERADO') return 2;
        if (s === 'BAIXO') return 3;
        return 4; // OK
    };

    return [...lista].sort((a, b) => {

        const pa = prioridade(calcularSituacao(a));
        const pb = prioridade(calcularSituacao(b));

        if (pa !== pb) {
            return pa - pb;
        }

        // Mesmo nível de criticidade: comparar por proporção do mínimo (razaoDoMinimo)
        const razaoA = razaoDoMinimo(a);
        const razaoB = razaoDoMinimo(b);

        if (razaoA !== razaoB) {
            // Tratar Infinity vs números: Infinity sempre vem por último
            if (razaoA === Infinity && razaoB !== Infinity) return 1;
            if (razaoB === Infinity && razaoA !== Infinity) return -1;
            return razaoA < razaoB ? -1 : 1;
        }

        // Empate na proporção: comparar por nome (ascendente)
        if (a.nome && b.nome) {
            const nomeComparacao = a.nome.localeCompare(b.nome);
            if (nomeComparacao !== 0) {
                return nomeComparacao;
            }
        }

        // Empate no nome: comparar por ID (ascendente)
        if (a.id && b.id) {
            return a.id - b.id;
        }

        return 0;
    });
}
