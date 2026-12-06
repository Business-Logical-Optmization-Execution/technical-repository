import { normalizarTexto } from '@/shared/lib';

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

        // Mesmo nível de criticidade:
        // - Para BAIXO: aplicar proporção (razaoDoMinimo)
        // - Para outros níveis: pular para desempate por nome/ID
        if (pa === 3) { // BAIXO
            const razaoA = razaoDoMinimo(a);
            const razaoB = razaoDoMinimo(b);

            if (razaoA !== razaoB) {
                // Infinity sempre vem por último
                if (razaoA === Infinity && razaoB !== Infinity) return 1;
                if (razaoB === Infinity && razaoA !== Infinity) return -1;
                return razaoA < razaoB ? -1 : 1;
            }
            // Se proporção empatada, continuar para desempate por nome
        }

        // Desempate por nome normalizado
        const nomeA = a.nome ? normalizarTexto(a.nome) : '';
        const nomeB = b.nome ? normalizarTexto(b.nome) : '';
        const nomeComparacao = nomeA.localeCompare(nomeB);
        if (nomeComparacao !== 0) {
            return nomeComparacao;
        }

        // Empate no nome: comparar por ID (ascendente)
        if (a.id && b.id) {
            return a.id - b.id;
        }

        return 0;
    });
}