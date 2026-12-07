import { useRequisicao } from '@/shared/lib'
import { Botao } from '@/shared/ui'
import { listarUsuarios } from '@/entities/usuario'
import { ACOES_AUDITORIA } from '@/entities/auditoria'
import estilos from './FiltrosAuditoria.module.css'

export function FiltrosAuditoria({ valores, aoMudar }) {
    const { dados: usuarios, carregando, erro, recarregar } = useRequisicao(
        () => listarUsuarios({ incluirInativos: true }),
    )

    const opcoesUsuario = [
        { valor: '', rotulo: 'Todos os usuários' },
        ...(usuarios ?? []).map((usuario) => ({
            valor: String(usuario.id),
            rotulo: usuario.nome,
        })),
    ]
    const opcoesAcao = [
        { valor: '', rotulo: 'Todas as ações' },
        ...ACOES_AUDITORIA,
    ]

    function select(rotulo, chave, opcoes, desabilitado = false) {
        return (
            <select
                aria-label={rotulo}
                className={estilos.filtro + (valores[chave] ? ` ${estilos.ativo}` : '')}
                disabled={desabilitado}
                value={valores[chave]}
                onChange={(evento) => aoMudar(chave, evento.target.value)}
            >
                {opcoes.map((opcao) => (
                    <option key={opcao.valor} value={opcao.valor}>{opcao.rotulo}</option>
                ))}
            </select>
        )
    }

    return (
        <section className={estilos.filtros} aria-label="Filtros de auditoria">
            <div className={estilos.campos}>
                {select('Usuário', 'usuarioId', opcoesUsuario, carregando || Boolean(erro))}
                {select('Ação', 'acao', opcoesAcao)}
                <label className={estilos.campo}>
                    <span>De</span>
                    <input
                        aria-label="De"
                        className={estilos.filtro}
                        type="date"
                        value={valores.de}
                        onChange={(evento) => aoMudar('de', evento.target.value)}
                    />
                </label>
                <label className={estilos.campo}>
                    <span>Até</span>
                    <input
                        aria-label="Até"
                        className={estilos.filtro}
                        type="date"
                        value={valores.ate}
                        onChange={(evento) => aoMudar('ate', evento.target.value)}
                    />
                </label>
            </div>
            {erro && (
                <div className={estilos.erro} role="alert">
                    <p>Não foi possível carregar os usuários dos filtros.</p>
                    <Botao variante="secundario" onClick={recarregar}>Tentar de novo</Botao>
                </div>
            )}
        </section>
    )
}
