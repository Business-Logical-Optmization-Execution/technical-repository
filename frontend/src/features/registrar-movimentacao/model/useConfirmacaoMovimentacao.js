import { useState } from 'react';
import { obterErrosDeCampo } from '@/shared/api';
import { useToast } from '@/shared/ui';
import { fraseAviso, fraseSucesso } from '@/entities/movimentacao';
import { useRegistrarMovimentacao } from './useRegistrarMovimentacao';

// Fluxo comum dos três formulários: abre o modal, grava e conclui.
// Erro que pertence a um campo fecha o modal; os demais ficam no modal, com a
// mensagem e a ação que o `resultado` do back permitir (A.1).
export function useConfirmacaoMovimentacao({ produto, aoConcluir, aoErrarCampos, errosDeCampo = obterErrosDeCampo }) {

    const toast = useToast();
    const { registrar, enviando, falha, limparErro } = useRegistrarMovimentacao();
    const [aberto, setAberto] = useState(false);

    function voltar() {
        limparErro();
        setAberto(false);
    }

    async function confirmar(dados) {

        try {
            const movimentacao = await registrar({ ...dados, produtoId: produto.id });

            // 201 com aviso (PARCIAL): o Bling lançou, mas o histórico do Portal não foi
            // gravado. Fecha como sucesso, mostra o aviso e não oferece reenvio.
            if (movimentacao.aviso) {
                toast.erro(fraseAviso(movimentacao));
            } else {
                toast.sucesso(fraseSucesso(movimentacao));
            }

            aoConcluir();
        } catch (e) {
            const campos = errosDeCampo(e);
            if (Object.keys(campos).length > 0) {
                aoErrarCampos(campos);
                voltar();
            }
        }
    }

    return {
        abrir: () => setAberto(true),
        confirmar,
        modal: { aberto, enviando, falha, aoVoltar: voltar },
    };
}
