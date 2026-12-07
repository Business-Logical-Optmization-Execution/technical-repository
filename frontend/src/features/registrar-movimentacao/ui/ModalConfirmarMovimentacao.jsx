import { TriangleAlert } from 'lucide-react'
import { Botao, Modal } from '@/shared/ui'
import { fraseConfirmacao } from '@/entities/movimentacao'
import estilos from './ModalConfirmarMovimentacao.module.css'

const TITULOS = {
    ENTRADA: 'Confirmar entrada?',
    SAIDA: 'Confirmar saída?',
    AJUSTE: 'Confirmar ajuste?',
};

export function ModalConfirmarMovimentacao({ aberto, tipo, quantidade, produto, enviando, falha, aoVoltar, aoConfirmar }) {

    function fechar() {
        if (!enviando) {
            aoVoltar();
        }
    }

    return (
        <Modal
            aberto={aberto}
            aoFechar={fechar}
            titulo={TITULOS[tipo]}
            acoes={
                <>
                    <Botao variante="secundario" disabled={enviando} onClick={fechar}>Voltar</Botao>
                    {/* Sem confirmação do back (INCERTO) ou sem resposta, o lançamento pode
                        já ter sido aplicado: nenhum botão de reenvio. */}
                    {(!falha || falha.podeReenviar) && (
                        <Botao carregando={enviando} textoCarregando="Salvando..." onClick={aoConfirmar}>
                            {falha ? 'Tentar de novo' : 'Confirmar alteração'}
                        </Botao>
                    )}
                </>
            }
        >
            <div className={estilos.corpo}>
                <p>{fraseConfirmacao({ tipo, quantidade, produto, atual: produto.quantidade })}</p>
                {falha && (
                    <p className={estilos.erro} role="alert">
                        <TriangleAlert size={16} aria-hidden="true" />
                        {falha.mensagem}
                    </p>
                )}
            </div>
        </Modal>
    )
}
