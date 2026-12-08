import { http } from '@/shared/api'

export function listarAvisos(filtros) {

    return http.get('/avisos-falta', { params: filtros }).then((r) => r.data);

}

export function criarAviso(dados) {

    return http.post('/avisos-falta', dados).then((r) => r.data);

}

export function resolverAviso(id) {

    return http.patch('/avisos-falta/' + id + '/resolver').then((r) => r.data);

}
