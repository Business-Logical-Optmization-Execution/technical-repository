import { useState } from 'react';
import { useSessao } from '@/entities/sessao';
import { criarMovimentacao } from '@/entities/movimentacao';
import { descreverFalha } from './descreverFalha';

export function useRegistrarMovimentacao() {

    const { usuario } = useSessao();
    const [enviando, setEnviando] = useState(false);
    const [falha, setFalha] = useState(null);

    async function registrar(dados) {

        // Não limpa `falha` aqui: num "Tentar de novo" o botão continua com o
        // mesmo rótulo enquanto envia. `limparErro` cuida de zerar ao fechar.
        setEnviando(true);

        try {
            return await criarMovimentacao({ ...dados, usuarioId: usuario.id });
        } catch (e) {
            // Guarda só o que a tela precisa saber: a mensagem e se pode reenviar.
            setFalha(descreverFalha(e));
            throw e;
        } finally {
            setEnviando(false);
        }
    }

    function limparErro() {
        setFalha(null);
    }

    return { registrar, enviando, falha, limparErro };
}
