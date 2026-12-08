import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { CircleCheck, TriangleAlert, X } from 'lucide-react'
import { BotaoIcone } from '../botao'
import { ContextoToast } from './ContextoToast'
import estilos from './Toast.module.css'

const DURACAO = 5000;

// Espera antes de mostrar o toast (e, com ele, o anúncio do leitor de tela).
// Por que: depois de salvar, muitas telas navegam e o foco vai para o h1 da
// página nova (useFocoAoTrocarDePagina). Para o leitor de tela, mudar o foco
// cancela o que estava sendo falado, então o toast que entrava no mesmo
// instante era cortado e nunca lido. Com esta espera, o anúncio entra na fila
// DEPOIS de "Detalhe do produto, título, nível 1" e é lido inteiro.
// Testado no NVDA: 600 ms dão tempo para o foco mudar e quase não se percebe na tela.
const ATRASO_ANUNCIO = 600;

// Tempo entre o toast entrar na página e o texto entrar nele (imperceptível na tela).
// O leitor de tela só anuncia mudanças numa região aria-live que JÁ existia:
// se a região e o texto entram juntos, o anúncio pode não acontecer.
const ESPERA_REGIAO = 150;

function Toast({ id, tipo, texto, remover }) {

    // O texto entra um instante depois da região (veja ESPERA_REGIAO).
    const [textoAnunciado, setTextoAnunciado] = useState('');

    useEffect(() => {
        const espera = setTimeout(() => setTextoAnunciado(texto), ESPERA_REGIAO);
        return () => clearTimeout(espera);
    }, [texto]);

    useEffect(() => {
        const temporizador = setTimeout(() => remover(id), DURACAO);
        return () => clearTimeout(temporizador);
    }, [id, remover]);

    const Icone = tipo === 'erro' ? TriangleAlert : CircleCheck;

    return (
        <div className={estilos.toast + ' ' + estilos[tipo]}>
            <Icone size={20} aria-hidden="true" className={estilos.icone} />
            {/* Só a mensagem fica na região aria-live. Se a região envolvesse o toast inteiro,
                o leitor de tela leria também o botão: "Configuração salva. Fechar Fechar".
                Erro usa role="alert" (interrompe e avisa logo); sucesso usa role="status" (espera a vez). */}
            <p role={tipo === 'erro' ? 'alert' : 'status'} className={estilos.texto}>{textoAnunciado}</p>
            <BotaoIcone icone={X} rotulo="Fechar" onClick={() => remover(id)} />
        </div>
    )
}

export function ToastProvider({ children }) {

    const [toasts, setToasts] = useState([]);
    const refProximoId = useRef(1);
    // Temporizadores dos toasts que ainda vão aparecer, para cancelar se o app sair da tela.
    const refEsperas = useRef(new Set());

    useEffect(() => {
        const esperas = refEsperas.current;
        return () => esperas.forEach(clearTimeout);
    }, []);

    const remover = useCallback((id) => {
        setToasts((atuais) => atuais.filter((toast) => toast.id !== id));
    }, []);

    const mostrar = useCallback((tipo, texto) => {
        const id = refProximoId.current++;

        // O toast só entra na região aria-live depois do ATRASO_ANUNCIO.
        // É sempre um elemento só: na tela e para o leitor de tela é o mesmo texto.
        const espera = setTimeout(() => {
            refEsperas.current.delete(espera);
            setToasts((atuais) => [...atuais, { id, tipo, texto }]);
        }, ATRASO_ANUNCIO);

        refEsperas.current.add(espera);
    }, []);

    const valor = useMemo(() => ({
        sucesso: (texto) => mostrar('sucesso', texto),
        erro: (texto) => mostrar('erro', texto),
    }), [mostrar]);

    const sucessos = toasts.filter((toast) => toast.tipo === 'sucesso');
    const erros = toasts.filter((toast) => toast.tipo === 'erro');

    return (
        <ContextoToast value={valor}>
            {children}
            {/* Os contêineres só organizam a pilha na tela. As regiões aria-live ficam
                dentro de cada Toast, só em volta da mensagem. */}
            <div className={estilos.pilha}>
                <div className={estilos.regiao}>
                    {erros.map((toast) => <Toast key={toast.id} {...toast} remover={remover} />)}
                </div>
                <div className={estilos.regiao}>
                    {sucessos.map((toast) => <Toast key={toast.id} {...toast} remover={remover} />)}
                </div>
            </div>
        </ContextoToast>
    )
}
