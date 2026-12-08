import { useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { PackageX } from 'lucide-react'
import { ROTAS } from '@/shared/config'
import { obterMensagemErro } from '@/shared/api'
import { useRequisicao } from '@/shared/lib'
import { Botao, EstadoVazio, Faixa, TituloPagina } from '@/shared/ui'
import { useSessao } from '@/entities/sessao'
import { buscarProduto } from '@/entities/produto'
import { CartaoProduto, CartaoProdutoEsqueleto } from '@/widgets/cartao-produto'
import { UltimasMovimentacoes } from '@/widgets/ultimas-movimentacoes'
import { ModalAvisarFalta } from '@/features/avisar-falta'
import estilos from './ProdutoDetalhePage.module.css'

export function ProdutoDetalhePage() {

  const { id } = useParams()
  const location = useLocation()
  const { ehAdmin } = useSessao()
  const { dados: produto, carregando, erro, recarregar } = useRequisicao(() => buscarProduto(id), [id])
  const [modalAvisoAberto, setModalAvisoAberto] = useState(false)
  const [produtoAtualizado, setProdutoAtualizado] = useState(null)
  const [editando, setEditando] = useState(false)

  const voltarPara = location.state?.de ?? ROTAS.busca
  const naoEncontrado = erro?.response?.status === 404
  const produtoExibido = produtoAtualizado?.id === produto?.id ? produtoAtualizado : produto

  return (
    <div className={estilos.pagina}>
      <TituloPagina titulo="Detalhe do produto" voltarPara={voltarPara} admin={ehAdmin} />

      {carregando && <CartaoProdutoEsqueleto />}

      {!carregando && naoEncontrado && (
        <EstadoVazio
          icone={PackageX}
          texto="Produto não encontrado."
          acao={<Link to={ROTAS.inicio} className={estilos.link}>Ir para o Início</Link>}
        />
      )}

      {!carregando && erro && !naoEncontrado && (
        <div className={estilos.erro}>
          <p>{obterMensagemErro(erro)}</p>
          <Botao variante="secundario" onClick={recarregar}>Tentar de novo</Botao>
        </div>
      )}

      {!carregando && !erro && produto && (
        <>
          <CartaoProduto
            produto={produtoExibido}
            editando={editando}
            onEditar={() => setEditando(true)}
            onCancelarEdicao={() => setEditando(false)}
            onProdutoAtualizado={(produtoAtualizado) => {
              setProdutoAtualizado(produtoAtualizado)
              setEditando(false)
            }}
          />
          {/* Produto inativo não aceita movimentação (A.6): a tela avisa em vez de oferecer ações que o back recusaria. */}
          {produtoExibido.ativo === false ? (
            <Faixa variante="alerta" role="status">
              Produto inativo. Ele não aceita movimentação de estoque; o histórico continua abaixo.
            </Faixa>
          ) : (
            <div className={estilos.movimentacoes}>
              <Botao como={Link} to={ROTAS.registrarEntrada(produto.id)} state={location.state}>Registrar entrada</Botao>
              <Botao variante="secundario" como={Link} to={ROTAS.registrarSaida(produto.id)} state={location.state}>Registrar saída</Botao>
              <Botao variante="secundario" como={Link} to={ROTAS.ajustarContagem(produto.id)} state={location.state}>Ajustar por contagem</Botao>
              <Botao variante="secundario" onClick={() => setModalAvisoAberto(true)}>Avisar que está em falta</Botao>
            </div>
          )}
          <UltimasMovimentacoes produtoId={produto.id} />
          <ModalAvisarFalta
            aberto={modalAvisoAberto}
            produto={produto}
            aoFechar={() => setModalAvisoAberto(false)}
          />
        </>
      )}
    </div>
  )
}
