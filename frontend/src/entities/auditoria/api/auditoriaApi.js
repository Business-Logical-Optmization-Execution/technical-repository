import { http } from '@/shared/api';

export function listarAuditoria(filtros) {

    return http.get('/auditoria', { params: filtros }).then((r) => r.data);

}
