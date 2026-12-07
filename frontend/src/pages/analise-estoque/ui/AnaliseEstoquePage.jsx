import { Link, useLocation, useSearchParams } from 'react-router-dom'
import { PackageCheck } from 'lucide-react'
import { ROTAS } from '@/shared/config'
import { obterMensagemErro } from '@/shared/api'
import { formatarQuantidade, nomeProduto, useRequisicao } from '@/shared/lib'
import { Botao, EstadoVazio, Skeleton, Tabela, TituloPagina } from '@/shared/ui'
import { SeloSituacao, formatarLocalizacao, listarAnaliseEstoque } from '@/entities/produto'
import estilos from './AnaliseEstoquePage.module.css'

const FILTROS = [
  { valor: undefined, rotulo: 'Todos' },
  { valor: 'NEGATIVO', rotulo: 'Negativos' },
  { valor: 'ZERADO', rotulo: 'Zerados' },
  { valor: 'BAIXO', rotulo: 'Baixo estoque' },
]

export function AnaliseEstoquePage() {

  const location = useLocation()
  const [parametros, setParametros] = useSearchParams()
  const situacao = FILTROS.find((filtro) => filtro.valor === parametros.get('situacao'))?.valor

  const { dados: produtos, carregando, erro, recarregar } = useRequisicao(
    () => listarAnaliseEstoque({ situacao }),
    [situacao],
  )

  const colunas = [
    {
      titulo: 'Produto',
      valor: (produto) => (
        <Link to={ROTAS.produto(produto.id)} state={{ de: location.pathname + location.search }} className={estilos.link}>
          {nomeProduto(produto)}
        </Link>
      ),
    },
    { titulo: 'Localização', valor: formatarLocalizacao },
    { titulo: 'Quantidade', valor: (produto) => formatarQuantidade(produto.quantidade) },
    { titulo: 'Mínimo', valor: (produto) => formatarQuantidade(produto.estoqueMinimoEfetivo) },
    { titulo: 'Situação', valor: (produto) => <SeloSituacao produto={produto} mostrarNome /> },
  ]

  function filtrar(valor) {
    setParametros(valor ? { situacao: valor } : {}, { replace: true })
  }

  function conteudo() {

    if (carregando) {
      return (
        <div aria-busy="true">
          <p className="visualmente-oculto">Carregando produtos...</p>
          <Skeleton altura="320px" />
        </div>
      )
    }

    if (erro) {
      return (
        <div className={estilos.erro}>
          <p>{obterMensagemErro(erro)}</p>
          <Botao variante="secundario" onClick={recarregar}>Tentar de novo</Botao>
        </div>
      )
    }

    if (produtos.length === 0) {
      return <EstadoVazio icone={PackageCheck} texto="Nenhum produto com número inválido agora." />
    }

    return <Tabela legenda="Produtos para resolver, do mais crítico para o menos crítico" colunas={colunas} linhas={produtos} />
  }

  return (
    <div className={estilos.pagina}>
      <TituloPagina titulo="Análise de estoque" admin voltarPara={ROTAS.inicio} />
      <p>Produtos do Bling com número inválido ou abaixo do mínimo. Resolva do mais crítico para o menos crítico.</p>
      <div className={estilos.filtros} role="group" aria-label="Filtrar por situação">
        {FILTROS.map((filtro) => (
          <button
            key={filtro.rotulo}
            type="button"
            className={estilos.filtro}
            aria-pressed={filtro.valor === situacao}
            onClick={() => filtrar(filtro.valor)}
          >
            {filtro.rotulo}
          </button>
        ))}
      </div>
      {conteudo()}
    </div>
  )
}
