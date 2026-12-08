import { useLocation, useSearchParams } from 'react-router-dom'
import { ROTAS } from '@/shared/config'
import { TituloPagina } from '@/shared/ui'
import { FiltrosAuditoria } from './FiltrosAuditoria'
import { ListaAuditoria } from './ListaAuditoria'
import estilos from './AuditoriaPage.module.css'

const CHAVES_FILTRO = ['usuarioId', 'acao', 'de', 'ate']

export function AuditoriaPage() {
    const location = useLocation()
    const [searchParams, setSearchParams] = useSearchParams()

    const valores = Object.fromEntries(
        CHAVES_FILTRO.map((chave) => [chave, searchParams.get(chave) ?? '']),
    )
    const filtros = Object.fromEntries(
        CHAVES_FILTRO
            .filter((chave) => valores[chave])
            .map((chave) => [chave, valores[chave]]),
    )

    function aoMudar(chave, valor) {
        const proximosParametros = new URLSearchParams(searchParams)
        if (valor) {
            proximosParametros.set(chave, valor)
        } else {
            proximosParametros.delete(chave)
        }
        setSearchParams(proximosParametros, { replace: true })
    }

    return (
        <main className={estilos.pagina}>
            <TituloPagina
                titulo="Auditoria"
                admin
                voltarPara={location.state?.de ?? ROTAS.inicio}
            />
            <FiltrosAuditoria valores={valores} aoMudar={aoMudar} />
            <ListaAuditoria key={location.search} filtros={filtros} />
        </main>
    )
}
