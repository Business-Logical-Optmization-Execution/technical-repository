import { useState } from 'react'
import { obterMensagemErro } from '@/shared/api'
import { editarProduto } from '@/entities/produto'

// Padrão de hook de ação das outras features: guarda envio e erro, e relança
// o erro para a tela decidir o que mostrar.
export function useEditarProduto() {

    const [enviando, setEnviando] = useState(false)
    const [erro, setErro] = useState(null)

    async function editar(id, dados) {

        setEnviando(true)
        setErro(null)

        try {
            return await editarProduto(id, dados)
        } catch (e) {
            setErro(obterMensagemErro(e))
            throw e
        } finally {
            setEnviando(false)
        }
    }

    return { editar, enviando, erro }
}