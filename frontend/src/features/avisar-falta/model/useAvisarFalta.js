import { useState } from 'react';
import { useSessao } from '@/entities/sessao';
import { criarAviso } from '@/entities/aviso-falta';

export function useAvisarFalta() {

    const { usuario } = useSessao();
    const [enviando, setEnviando] = useState(false);
    const [erro, setErro] = useState(null);

    async function avisar({ produtoId, observacao }) {

        setEnviando(true);
        setErro(null);

        try {
            return await criarAviso({
                produtoId,
                usuarioId: usuario.id,
                observacao: observacao || null,
            });
        } catch (e) {
            setErro(e);
            throw e;
        } finally {
            setEnviando(false);
        }
    }

    function limparErro() {
        setErro(null);
    }

    return { avisar, enviando, erro, limparErro };
}
