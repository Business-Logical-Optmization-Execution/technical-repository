import { Link } from 'react-router-dom'
import { BellOff } from 'lucide-react'
import { obterMensagemErro } from '@/shared/api'
import { formatarDataRelativa, nomeProduto, useRequisicao } from '@/shared/lib'
import { Botao, EstadoVazio, Skeleton } from '@/shared/ui'
import { ROTAS } from '@/shared/config'
import { useSessao } from '@/entities/sessao'
import { listarAvisos } from '@/entities/aviso-falta'
import { BotaoResolverAviso } from '@/features/resolver-aviso'
import estilos from './AvisosFalta.module.css'

export function AvisosFalta() {

    const { ehAdmin } = useSessao();
    const { dados: avisos, carregando, erro, recarregar } = useRequisicao(() => listarAvisos({ status: 'ABERTO' }));

    function conteudo() {

        if (carregando) {
            return (
                <div className={estilos.lista} aria-busy="true">
                    <p className="visualmente-oculto">Carregando avisos de falta...</p>
                    <Skeleton altura="56px" />
                    <Skeleton altura="56px" />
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

        if (!avisos || avisos.length === 0) {
            return <EstadoVazio icone={BellOff} texto="Nenhum aviso de falta aberto." />
        }

        return (
            <ul className={estilos.lista}>
                {avisos.map((aviso) => (
                    <li className={estilos.linha} key={aviso.id}>
                        <div className={estilos.dados}>
                            <Link to={ROTAS.produto(aviso.produto.id)} className={estilos.produto}>
                                {nomeProduto(aviso.produto)}
                            </Link>
                            <p className={estilos.detalhe}>
                                avisado por {aviso.usuario.nome}, {formatarDataRelativa(aviso.criadoEm)}
                            </p>
                            {(aviso.observacao || aviso.quantidadeAvisos > 1) && (
                                <p className={estilos.extra}>
                                    {aviso.observacao && <span>“{aviso.observacao}”</span>}
                                    {aviso.observacao && aviso.quantidadeAvisos > 1 && ' · '}
                                    {aviso.quantidadeAvisos > 1 && <span>+{aviso.quantidadeAvisos - 1} pessoa avisou</span>}
                                </p>
                            )}
                        </div>

                        {ehAdmin && <BotaoResolverAviso avisoId={aviso.id} aoResolver={recarregar} />}
                    </li>
                ))}
            </ul>
        )
    }

    return (
        <section className={estilos.widget} aria-labelledby="titulo-avisos-falta">
            <div className={estilos.cabecalho}>
                <h2 id="titulo-avisos-falta" className={estilos.titulo}>Avisos de falta</h2>
            </div>
            {conteudo()}
        </section>
    )
}
