import { useState } from 'react'
import { obterMensagemErro } from '@/shared/api'
import { Botao, useToast } from '@/shared/ui'
import { resolverAviso } from '@/entities/aviso-falta'

export function BotaoResolverAviso({ avisoId, aoResolver }) {

    const toast = useToast();
    const [enviando, setEnviando] = useState(false);

    async function resolver() {

        setEnviando(true);

        try {
            await resolverAviso(avisoId);
            toast.sucesso('Aviso marcado como resolvido.');
            aoResolver();
        } catch (e) {
            toast.erro(obterMensagemErro(e));
        } finally {
            setEnviando(false);
        }
    }

    return (
        <Botao variante="secundario" carregando={enviando} textoCarregando="Resolvendo..." onClick={resolver}>
            Marcar como resolvido
        </Botao>
    )
}
