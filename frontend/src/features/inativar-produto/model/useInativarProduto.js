import { useState } from 'react'
import { inativarProduto } from '@/entities/produto'

// Padrão de hook de ação das outras features: guarda envio e erro, e relança
// o erro para a tela decidir o que mostrar.
export function useInativarProduto() {

    const [enviando, setEnviando] = useState(false)
    const [erro, setErro] = useState(null)

    async function inativar(id) {

        setEnviando(true)
        setErro(null)

        try {
            return await inativarProduto(id)
        } catch (e) {
            setErro(e)
            throw e
        } finally {
            setEnviando(false)
        }
    }

    return { inativar, enviando, erro }
}