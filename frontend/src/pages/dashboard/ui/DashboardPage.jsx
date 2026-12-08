import { TriangleAlert } from 'lucide-react'
import { ROTAS } from '@/shared/config'
import { obterMensagemErro } from '@/shared/api'
import { formatarHora, useRequisicao } from '@/shared/lib'
import { Botao, Card, Skeleton, TituloPagina } from '@/shared/ui'
import { listarMovimentacoes } from '@/entities/movimentacao'
import { listarAnaliseEstoque } from '@/entities/produto'
import { buscarResumo } from '../api/dashboardApi'
import { calcularReposicao, calcularUltimaMovimentacao } from '../lib/indicadoresEstoque'
import { CardIndicador } from './CardIndicador'
import { GraficoEntradasSaidas } from './GraficoEntradasSaidas'
import { ListaMaisMovimentados } from './ListaMaisMovimentados'
import { ListaReposicao } from './ListaReposicao'
import { ListaTempoZerado } from './ListaTempoZerado'
import estilos from './DashboardPage.module.css'

// Uma chamada por fonte: a análise é buscada uma vez e repartida entre as duas listas,
// para que reposição e última movimentação nunca mostrem classificações diferentes.
function buscarComHorario() {
  return Promise.all([buscarResumo(), listarAnaliseEstoque(), listarMovimentacoes()])
    .then(([resumo, analise, movimentacoes]) => ({
      resumo,
      ultimaMovimentacao: calcularUltimaMovimentacao(analise, movimentacoes),
      reposicao: calcularReposicao(analise),
      atualizadoEm: new Date(),
    }))
}

export function DashboardPage() {

  const { dados, carregando, erro, recarregar } = useRequisicao(buscarComHorario)

  // O espaço inicial mantém o texto do card como "2 zerados · 1 negativo".
  function complementoZerados({ produtosNegativos }) {
    if (produtosNegativos > 0) {
      return ` zerados · ${produtosNegativos} negativo${produtosNegativos > 1 ? 's' : ''}`
    }
    return ' zerados'
  }

  function conteudo() {

    if (erro) {
      return (
        <div className={estilos.erro}>
          <p>{obterMensagemErro(erro)}</p>
          <Botao variante="secundario" onClick={recarregar}>Tentar de novo</Botao>
        </div>
      )
    }

    if (!dados) {
      return (
        <div className={estilos.esqueleto} aria-busy="true">
          <p className="visualmente-oculto">Carregando indicadores...</p>
          <div className={estilos.indicadores}>
            {Array.from({ length: 4 }, (_, indice) => <Skeleton key={indice} altura="112px" />)}
          </div>
          <Skeleton altura="400px" />
        </div>
      )
    }

    const { resumo } = dados

    return (
      <>
        <div className={estilos.indicadores}>
          <CardIndicador rotulo="Produtos ativos" valor={resumo.totalProdutosAtivos} />
          <CardIndicador rotulo="Com estoque baixo" valor={resumo.produtosBaixoEstoque} icone={TriangleAlert} tom="alerta" />
          <CardIndicador rotulo="Zerados" valor={resumo.produtosZerados} complemento={complementoZerados(resumo)} tom="erro" />
          <CardIndicador rotulo="Movimentações hoje" valor={resumo.movimentacoesHoje} />
        </div>
        <div className={estilos.paineis}>
          <Card>
            <h2 className={estilos.tituloPainel}>Entradas e saídas — últimos 7 dias</h2>
            <GraficoEntradasSaidas dias={resumo.entradasSaidas7Dias} />
          </Card>
          <Card>
            <h2 className={estilos.tituloPainel}>Mais movimentados</h2>
            <p className={estilos.explicacao}>Total de unidades movimentadas em todo o histórico.</p>
            <ListaMaisMovimentados itens={resumo.maisMovimentados} />
          </Card>
        </div>
        <div className={estilos.paineisIguais}>
          <Card>
            <h2 className={estilos.tituloPainel}>Reposição</h2>
            <p className={estilos.explicacao}>Unidades que faltam, pelo saldo registrado, para cada produto atingir o estoque mínimo.</p>
            <ListaReposicao itens={dados.reposicao} />
          </Card>
          <Card>
            <h2 className={estilos.tituloPainel}>Sem saldo</h2>
            <p className={estilos.explicacao}>Produtos zerados ou negativos e a última movimentação feita pelo Portal. Vendas no Bling não aparecem aqui.</p>
            <ListaTempoZerado itens={dados.ultimaMovimentacao} />
          </Card>
        </div>
      </>
    )
  }

  return (
    <div className={estilos.pagina}>
      <TituloPagina
        titulo="Dashboard"
        admin
        voltarPara={ROTAS.inicio}
        acoes={
          <div className={estilos.acoes}>
            {dados && <span className={estilos.horario}>Atualizado às {formatarHora(dados.atualizadoEm)}</span>}
            <Botao variante="secundario" carregando={carregando} textoCarregando="Atualizando..." onClick={recarregar}>Atualizar</Botao>
          </div>
        }
      />
      {conteudo()}
    </div>
  )
}
