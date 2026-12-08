import { Pencil } from 'lucide-react'
import { useSessao } from '@/entities/sessao'
import { FotoProduto, SeloSituacao, formatarLocalizacao } from '@/entities/produto'
import { FormEdicaoProduto } from '@/features/editar-produto'
import { BotaoInativarProduto } from '@/features/inativar-produto'
import { Botao, Card } from '@/shared/ui'
import { formatarMoeda, formatarQuantidade } from '@/shared/lib'
import { CampoLeitura } from './CampoLeitura'
import estilos from './CartaoProduto.module.css'

function textoEstoqueMinimo(produto) {
    if (produto.estoqueMinimo === null || produto.estoqueMinimo === undefined) {
        return 'Padrão: ' + formatarQuantidade(produto.estoqueMinimoEfetivo)
    }

    return formatarQuantidade(produto.estoqueMinimo)
}

export function CartaoProduto({
    produto,
    editando,
    onEditar,
    onCancelarEdicao,
    onProdutoAtualizado,
}) {
    const { ehAdmin } = useSessao()
    const [numero, unidade] = formatarQuantidade(produto.quantidade).split(' ')

    if (editando) {
        return (
            <Card>
                <FormEdicaoProduto
                    produtoOriginal={produto}
                    ehAdmin={ehAdmin}
                    onSalvar={onProdutoAtualizado}
                    onCancelar={onCancelarEdicao}
                />
            </Card>
        )
    }

    return (
        <Card>
            <div className={estilos.corpo}>
                <FotoProduto produto={produto} className={estilos.foto} />
                <dl className={estilos.campos}>
                    <CampoLeitura rotulo="Nome" className={estilos.inteiro}>
                        {produto.nome}
                    </CampoLeitura>
                    <CampoLeitura rotulo="Código" className={estilos.terco}>
                        <span className={estilos.codigo}>{produto.sku}</span>
                    </CampoLeitura>
                    <CampoLeitura rotulo="Qtd" bloqueado className={estilos.terco}>
                        <span className={estilos.quantidade}>
                            <span><span className={estilos.saldo}>{numero}</span> {unidade}</span>
                            <span className="visualmente-oculto">(muda só por movimentação)</span>
                            <SeloSituacao produto={produto} mostrarNome />
                        </span>
                    </CampoLeitura>
                    <CampoLeitura rotulo="Valor base" className={estilos.terco}>
                        {formatarMoeda(produto.preco)}
                    </CampoLeitura>
                    <CampoLeitura rotulo="Descrição" className={estilos.inteiro}>
                        {produto.descricao || '—'}
                    </CampoLeitura>
                    <CampoLeitura rotulo="Marca" className={estilos.metade}>
                        {produto.marca || '—'}
                    </CampoLeitura>
                    <CampoLeitura rotulo="Localização" className={estilos.metade}>
                        {formatarLocalizacao(produto)}
                    </CampoLeitura>
                    <CampoLeitura rotulo="Estoque mínimo" className={estilos.metade}>
                        {textoEstoqueMinimo(produto)}
                    </CampoLeitura>
                </dl>
            </div>

            {ehAdmin && produto.ativo !== false && (
                <div className={estilos.rodape}>
                    <Botao
                        variante="secundario"
                        icone={Pencil}
                        onClick={onEditar}
                    >
                        Editar
                    </Botao>
                    <BotaoInativarProduto produto={produto} ehAdmin={ehAdmin} />
                </div>
            )}
        </Card>
    )
}
