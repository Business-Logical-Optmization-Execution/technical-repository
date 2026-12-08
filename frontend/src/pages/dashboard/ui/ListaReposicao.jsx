import { Link } from 'react-router-dom'
import { ROTAS } from '@/shared/config'
import { formatarQuantidade, nomeProduto } from '@/shared/lib'
import { SeloSituacao } from '@/entities/produto'
import estilos from './ListaIndicador.module.css'

function textoFalta(falta) {
    return (falta === 1 ? 'Falta ' : 'Faltam ') + formatarQuantidade(falta)
}

export function ListaReposicao({ itens }) {

    if (itens.length === 0) {
        return <p className={estilos.vazio}>Nenhum produto precisa de reposição agora.</p>
    }

    return (
        <ul className={estilos.lista}>
            {itens.map(({ produto, falta }) => {
                const negativo = produto.situacao === 'NEGATIVO'
                return (
                    <li key={produto.id} className={estilos.item}>
                        <span className={estilos.grupo}>
                            <Link to={ROTAS.produto(produto.id)} state={{ de: ROTAS.dashboard }} className={estilos.link}>
                                {nomeProduto(produto)}
                            </Link>
                            {negativo && <SeloSituacao produto={produto} mostrarNome />}
                        </span>
                        <span className={estilos.valor}>
                            {textoFalta(falta)}
                            {negativo && <span className={estilos.complemento}> para atingir o mínimo</span>}
                        </span>
                    </li>
                )
            })}
        </ul>
    )
}
