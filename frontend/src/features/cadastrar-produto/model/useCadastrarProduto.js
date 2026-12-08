import { useState } from 'react';
import { criarProduto } from '@/entities/produto';

// Padrão de hook de ação das outras features: guarda envio e erro, e relança
// o erro para a tela decidir o que mostrar.
export function useCadastrarProduto() {

    const [enviando, setEnviando] = useState(false);
    const [erro, setErro] = useState(null);

    async function cadastrar(dados) {

        setEnviando(true);
        setErro(null);

        try {
            return await criarProduto(dados);
        } catch (e) {
            setErro(e);
            throw e;
        } finally {
            setEnviando(false);
        }
    }

    return { cadastrar, enviando, erro };
}
