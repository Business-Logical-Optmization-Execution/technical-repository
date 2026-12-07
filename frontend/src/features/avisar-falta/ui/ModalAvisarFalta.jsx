import { useState } from 'react'
import { TriangleAlert } from 'lucide-react'
import { obterMensagemErro } from '@/shared/api'
import { nomeProduto } from '@/shared/lib'
import { Botao, CampoAreaTexto, Modal, useToast } from '@/shared/ui'
import { useAvisarFalta } from '../model/useAvisarFalta'
import estilos from './ModalAvisarFalta.module.css'

const AVISO_ENVIADO = 'Aviso enviado ao responsável.';
const AVISO_SOMADO = 'Já existe um aviso aberto para este produto. Seu aviso foi somado.';

export function ModalAvisarFalta({ aberto, produto, aoFechar }) {

    const toast = useToast();
    const { avisar, enviando, erro, limparErro } = useAvisarFalta();
    const [observacao, setObservacao] = useState('');

    function fechar() {
        if (!enviando) {
            limparErro();
            aoFechar();
        }
    }

    async function enviar() {
        try {
            const resposta = await avisar({ produtoId: produto.id, observacao: observacao.trim() });
            toast.sucesso(resposta.somado ? AVISO_SOMADO : AVISO_ENVIADO);
            setObservacao('');
            aoFechar();
        } catch {
            // O erro fica visível no modal com a mensagem do back (ex.: produto inativo).
        }
    }

    return (
        <Modal
            aberto={aberto}
            aoFechar={fechar}
            titulo="Avisar que está em falta"
            acoes={
                <>
                    <Botao variante="secundario" disabled={enviando} onClick={fechar}>Cancelar</Botao>
                    <Botao carregando={enviando} textoCarregando="Enviando..." onClick={enviar}>Enviar aviso</Botao>
                </>
            }
        >
            <div className={estilos.corpo}>
                <p className={estilos.produto}>{produto && nomeProduto(produto)}</p>

                <CampoAreaTexto
                    rotulo="Observação (opcional)"
                    placeholder="Ex.: acabou na prateleira, cliente pediu 3"
                    value={observacao}
                    onChange={(evento) => setObservacao(evento.target.value)}
                />

                {erro && (
                    <p className={estilos.erro} role="alert">
                        <TriangleAlert size={16} aria-hidden="true" />
                        {obterMensagemErro(erro)}
                    </p>
                )}
            </div>
        </Modal>
    )
}
