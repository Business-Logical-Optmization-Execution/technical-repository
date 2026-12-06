import { useState } from 'react'
import { SearchX } from 'lucide-react'
import { obterMensagemErro } from '@/shared/api'
import { useRequisicao } from '@/shared/lib'
import { Botao, EstadoVazio, Skeleton } from '@/shared/ui'
import { useExibirFotos } from '@/entities/configuracao'
import { CardProdutoResultado, listarProdutos } from '@/entities/produto'
import estilos from './BuscaPage.module.css'

const POR_PAGINA = 25;

function buscarPagina(termo, pagina) {
  return listarProdutos({ termo, pagina, limite: POR_PAGINA })
}

function textoContagem(total, temMais) {

  const texto = total === 1 ? '1 produto' : total + ' produtos'

  if (!temMais) {
    return texto
  }

  return texto + (total === 1 ? ' carregado' : ' carregados')
}

export function ResultadosBusca({ termo }) {

  const { dados: primeiraPagina, carregando, erro, recarregar } = useRequisicao(() => buscarPagina(termo, 1), [termo])
  const { exibirFotos, carregando: carregandoConfiguracao } = useExibirFotos()
  const [pagina, setPagina] = useState(1)
  const [outrasPaginas, setOutrasPaginas] = useState([])
  const [acabou, setAcabou] = useState(false)
  const [carregandoMais, setCarregandoMais] = useState(false)
  const [erroMais, setErroMais] = useState(null)

  async function carregarMais() {

    setCarregandoMais(true)
    setErroMais(null)

    try {
      const novos = await buscarPagina(termo, pagina + 1)
      setOutrasPaginas([...outrasPaginas, ...novos])
      setPagina(pagina + 1)
      setAcabou(novos.length < POR_PAGINA)
    } catch (falha) {
      setErroMais(falha)
    } finally {
      setCarregandoMais(false)
    }
  }

  if (carregando || carregandoConfiguracao) {
    return (
      <div className={estilos.grade} aria-busy="true">
        <p className="visualmente-oculto">Carregando resultados...</p>
        {Array.from({ length: 4 }, (_, indice) => <Skeleton key={indice} altura="244px" />)}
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

  if (primeiraPagina.length === 0) {
    return (
      <EstadoVazio
        icone={SearchX}
        texto={'Nenhum produto encontrado para "' + termo + '". Confira a escrita ou busque pelo código.'}
      />
    )
  }

  const produtos = [...primeiraPagina, ...outrasPaginas]
  const temMais = primeiraPagina.length === POR_PAGINA && !acabou

  return (
    <>
      <p className={estilos.contagem}>
        <span className={estilos.resultados}>Resultados</span>
        <span>{textoContagem(produtos.length, temMais)}</span>
      </p>
      <div className={estilos.grade}>
        {produtos.map((produto) => (
          <CardProdutoResultado key={produto.id} produto={produto} exibirFoto={exibirFotos} />
        ))}
      </div>
      {temMais && (
        <div className={estilos.mais}>
          {erroMais && <p role="alert">{obterMensagemErro(erroMais)}</p>}
          <Botao
            variante="secundario"
            carregando={carregandoMais}
            textoCarregando="Carregando..."
            onClick={carregarMais}
          >
            {erroMais ? 'Tentar de novo' : 'Carregar mais'}
          </Botao>
        </div>
      )}
    </>
  )
}
