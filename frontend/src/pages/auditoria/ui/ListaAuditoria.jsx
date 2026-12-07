import { useState } from 'react'
import { ClipboardList } from 'lucide-react'
import { obterMensagemErro } from '@/shared/api'
import { formatarDataRelativa, useRequisicao } from '@/shared/lib'
import { fraseAuditoria, listarAuditoria } from '@/entities/auditoria'
import { Avatar, Botao, Card, EstadoVazio, Skeleton } from '@/shared/ui'
import estilos from './ListaAuditoria.module.css'

const POR_VEZ = 25
const LIMITE_MAXIMO = 100

export function ListaAuditoria({ filtros }) {
    const [limite, setLimite] = useState(POR_VEZ)
    const { dados: eventos, carregando, erro, recarregar } = useRequisicao(
        () => listarAuditoria({ ...filtros, limite }),
        [limite, filtros.usuarioId, filtros.acao, filtros.de, filtros.ate],
    )

    if (erro) {
        return (
            <div className={estilos.erro} role="alert">
                <p>{obterMensagemErro(erro)}</p>
                <Botao variante="secundario" onClick={recarregar}>Tentar de novo</Botao>
            </div>
        )
    }

    if (!eventos) {
        return (
            <div aria-busy="true">
                <p className="visualmente-oculto">Carregando registros de auditoria...</p>
                <Skeleton altura="320px" />
            </div>
        )
    }

    if (eventos.length === 0) {
        return <EstadoVazio icone={ClipboardList} texto="Nenhum registro de auditoria encontrado." />
    }

    return (
        <Card>
            <ul className={estilos.lista}>
                {eventos.map((evento) => (
                    <li key={evento.id} className={estilos.item}>
                        <Avatar />
                        <p className={estilos.frase}>
                            {fraseAuditoria(evento)} ·{' '}
                            <time className={estilos.quando} dateTime={evento.dataHora}>
                                {formatarDataRelativa(evento.dataHora)}
                            </time>
                        </p>
                    </li>
                ))}
            </ul>
            {eventos.length === limite && limite < LIMITE_MAXIMO && (
                <div className={estilos.rodape}>
                    <Botao
                        variante="secundario"
                        carregando={carregando}
                        textoCarregando="Carregando..."
                        onClick={() => setLimite((atual) => Math.min(atual + POR_VEZ, LIMITE_MAXIMO))}
                    >
                        Carregar mais
                    </Botao>
                </div>
            )}
        </Card>
    )
}
