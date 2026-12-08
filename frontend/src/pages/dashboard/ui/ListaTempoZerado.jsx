import { Link } from 'react-router-dom'
import { ROTAS } from '@/shared/config'
import { formatarDataHora, nomeProduto } from '@/shared/lib'
import estilos from './ListaIndicador.module.css'

export function ListaTempoZerado({ itens }) {

    if (itens.length === 0) {
        return <p className={estilos.vazio}>Nenhum produto zerado ou negativo agora.</p>
    }

    return (
        <ul className={estilos.lista}>
            {itens.map(({ produto, dataMov }) => (
                <li key={produto.id} className={estilos.item}>
                    <Link to={ROTAS.produto(produto.id)} state={{ de: ROTAS.dashboard }} className={estilos.link}>
                        {nomeProduto(produto)}
                    </Link>
                    <span className={estilos.valor}>
                        {dataMov
                            ? <>Última movimentação registrada no Portal: <time dateTime={dataMov}>{formatarDataHora(dataMov)}</time></>
                            : 'Sem data registrada'}
                    </span>
                </li>
            ))}
        </ul>
    )
}
