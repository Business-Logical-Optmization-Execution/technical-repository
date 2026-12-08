import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { obterMensagemErro } from '@/shared/api'
import { ROTAS } from '@/shared/config'
import { Botao, Modal, useToast } from '@/shared/ui'
import { useInativarProduto } from '../model/useInativarProduto'

export function BotaoInativarProduto({ produto, ehAdmin }) {
    const [aberto, setAberto] = useState(false)
    const [erro, setErro] = useState(null)
    const { inativar, enviando } = useInativarProduto()
    const navegar = useNavigate()
    const toast = useToast()

    if (!ehAdmin) return null

    function fechar() {
        if (!enviando) {
            setErro(null)
            setAberto(false)
        }
    }

    async function confirmar() {
        setErro(null)

        try {
            await inativar(produto.id)
            toast.sucesso('Produto inativado. O histórico foi mantido.')
            navegar(ROTAS.inicio)
        } catch (erroInativacao) {
            setErro(obterMensagemErro(erroInativacao))
        }
    }

    return (
        <>
            <Botao variante="destrutivo" onClick={() => setAberto(true)}>
                Inativar produto
            </Botao>
            <Modal
                aberto={aberto}
                aoFechar={fechar}
                titulo={`Inativar ${produto.nome}?`}
                acoes={
                    <>
                        <Botao variante="secundario" disabled={enviando} onClick={fechar}>
                            Cancelar
                        </Botao>
                        <Botao carregando={enviando} textoCarregando="Inativando..." onClick={confirmar}>
                            Confirmar
                        </Botao>
                    </>
                }
            >
                <p>O produto sai da busca. O histórico de movimentações é mantido.</p>
                {erro && <p role="alert">{erro}</p>}
            </Modal>
        </>
    )
}
