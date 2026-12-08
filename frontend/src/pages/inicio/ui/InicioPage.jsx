import { Link } from 'react-router-dom'
import { useTituloDocumento } from '@/shared/lib'
import { ROTAS } from '@/shared/config'
import { useSessao } from '@/entities/sessao'
import { CampoBusca } from '@/features/buscar-produto'
import { PainelBaixoEstoque } from '@/widgets/painel-baixo-estoque'
import { AvisosFalta } from '@/widgets/avisos-falta'
import estilos from './InicioPage.module.css'

export function InicioPage() {

  const { ehAdmin } = useSessao()

  useTituloDocumento('Início')

  return (
    <div className={estilos.pagina}>
      <h1 className="visualmente-oculto">Início</h1>
      <div className={estilos.topo}>
        <nav aria-label="Seções do Início" className={estilos.abas}>
          <span className={estilos.aba + ' ' + estilos.ativa} aria-current="page">Início</span>
          {ehAdmin && (
            <Link to={ROTAS.novoProduto} className={estilos.aba}>Cadastrar produto</Link>
          )}
        </nav>
        <CampoBusca focoAutomatico />
      </div>
      <PainelBaixoEstoque />
      <AvisosFalta />
    </div>
  )
}
