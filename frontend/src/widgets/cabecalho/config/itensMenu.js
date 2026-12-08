import { ROTAS } from '@/shared/config';

export const itensMenu = [
    { rotulo: 'Perfil', rota: ROTAS.perfil, somenteAdmin: false },
    { rotulo: 'Dashboard', rota: ROTAS.dashboard, somenteAdmin: true },
    { rotulo: 'Configurações', rota: ROTAS.configuracoes, somenteAdmin: true },
    { rotulo: 'Histórico', rota: ROTAS.historico, somenteAdmin: true },
    { rotulo: 'Auditoria', rota: ROTAS.auditoria, somenteAdmin: true },
    { rotulo: 'Análise de estoque', rota: ROTAS.analise, somenteAdmin: true },
    { rotulo: 'Usuários', rota: ROTAS.usuarios, somenteAdmin: true },
    { rotulo: 'Buscar', rota: ROTAS.busca, somenteAdmin: false },
]
