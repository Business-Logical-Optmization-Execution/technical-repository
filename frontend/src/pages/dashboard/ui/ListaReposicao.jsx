import { Link } from 'react-router-dom'
import { ROTAS } from '@/shared/config'
import { formatarQuantidade, nomeProduto } from '@/shared/lib'
import { SeloSituacao } from '@/entities/produto'
import estilos from './ListaIndicador.module.css'

function textoFalta({ produto, falta }) {
    const texto = (falta === 1 ? 'Falta ' : 'Faltam ') + formatarQuantidade(falta)
    return produto.situacao === 'NEGATIVO' ? texto + ' para atingir o mínimo' : texto
}

export function ListaReposicao({ itens }) {

    if (itens.length === 0) {
        return <p className={estilos.vazio}>Nenhum produto precisa de reposição agora.</p>
    }

    return (
        <ul className={estilos.lista}>
            {itens.map((item) => (
                <li key={item.produto.id} className={estilos.item}>
                    <Link to={ROTAS.produto(item.produto.id)} state={{ de: ROTAS.dashboard }} className={estilos.link}>
                        {nomeProduto(item.produto)}
                    </Link>
                    {item.produto.situacao === 'NEGATIVO' && <SeloSituacao produto={item.produto} mostrarNome />}
                    <span className={estilos.valor}>{textoFalta(item)}</span>
                </li>
            ))}
        </ul>
    )
}
