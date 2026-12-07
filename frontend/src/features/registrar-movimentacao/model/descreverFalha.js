import { obterMensagemErro } from '@/shared/api'

// O status HTTP sozinho não informa se é seguro repetir (A.1). Quem decide é o
// campo `resultado` e a ausência de resposta: um 503 pode ser NAO_APLICADO
// (conexão recusada) ou INCERTO (tempo esgotado depois do envio).
const SEM_CONFIRMACAO = 'Não foi possível confirmar se a movimentação foi registrada. Seus dados foram mantidos; confira a quantidade no Detalhe.';

export function descreverFalha(erro) {

    const resultado = erro.response?.data?.resultado;

    // Sem resposta depois do POST: a escrita pode ter sido aplicada. Tratar como INCERTO.
    // A mensagem genérica de rede ("Tente de novo") não serve aqui, porque convida a repetir.
    if (!erro.response) {
        return { mensagem: SEM_CONFIRMACAO, podeReenviar: false };
    }

    // O back confirmou que não sabe se o Bling aplicou: conferir o saldo, sem reenvio.
    if (resultado === 'INCERTO') {
        return { mensagem: obterMensagemErro(erro), podeReenviar: false };
    }

    // Só oferece "Tentar de novo" quando o back confirma NAO_APLICADO: nada foi lançado.
    return { mensagem: obterMensagemErro(erro), podeReenviar: resultado === 'NAO_APLICADO' };
}
