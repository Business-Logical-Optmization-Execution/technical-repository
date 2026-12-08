const verbos = {
    PRODUTO_CRIADO: 'cadastrou',
    PRODUTO_EDITADO: 'editou',
    PRODUTO_INATIVADO: 'inativou',
    USUARIO_CRIADO: 'cadastrou',
    USUARIO_EDITADO: 'editou',
    USUARIO_DESATIVADO: 'desativou',
    SENHA_ALTERADA: 'alterou a senha de',
    CONFIGURACAO_ALTERADA: 'atualizou',
}

export function fraseAuditoria(evento) {
    const verbo = verbos[evento.acao]
    if (!verbo) {
        throw new Error(`Ação de auditoria desconhecida: ${evento.acao}`)
    }

    const detalhe = evento.detalhe ? `: ${evento.detalhe}` : ''
    const alvo = evento.acao === 'CONFIGURACAO_ALTERADA'
        ? 'as configurações'
        : evento.alvo.descricao
    return `${evento.usuario.nome} ${verbo} ${alvo}${detalhe}`
}
