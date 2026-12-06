import { useNavigate, useSearchParams } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'
import { ROTAS } from '@/shared/config'
import { useTituloDocumento } from '@/shared/lib'
import { BotaoIcone } from '@/shared/ui'
import { CampoBusca, MINIMO_LETRAS } from '@/features/buscar-produto'
import { ResultadosBusca } from './ResultadosBusca'
import estilos from './BuscaPage.module.css'

export function BuscaPage() {

  useTituloDocumento('Resultado da busca')

  const navegar = useNavigate()
  const [parametros] = useSearchParams()
  const termo = (parametros.get('q') ?? '').trim()

  return (
    <div className={estilos.pagina}>
      <h1 className="visualmente-oculto">Resultado da busca</h1>
      <div className={estilos.barra}>
        <div className={estilos.voltar}>
          <BotaoIcone icone={ArrowLeft} rotulo="Voltar" onClick={() => navegar(ROTAS.inicio)} />
        </div>
        <div className={estilos.campo}>
          <CampoBusca
            comBotao
            valorInicial={termo}
            focoAutomatico={!termo}
            placeholder="Pesquisar produto por nome ou ID"
          />
        </div>
      </div>
      {termo.length >= MINIMO_LETRAS && <ResultadosBusca key={termo} termo={termo} />}
    </div>
  )
}
