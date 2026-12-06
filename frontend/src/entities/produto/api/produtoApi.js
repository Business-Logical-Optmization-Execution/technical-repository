import { http } from '@/shared/api';

export function listarProdutos(filtros) {

    return http.get('/produtos', { params: filtros }).then((r) => r.data);

}

export function buscarProduto(id) {

    return http.get('/produtos/' + id).then((r) => r.data);

}

export function criarProduto(dados) {

    return http.post('/produtos', dados).then((r) => r.data);

}

export function editarProduto(id, campos) {

    return http.patch('/produtos/' + id, campos).then((r) => r.data);

}

export function inativarProduto(id) {

    return http.post('/produtos/' + id + '/inativar').then(() => undefined);

}

export function listarAnaliseEstoque(filtros) {

    return http.get('/analise-estoque', { params: filtros }).then((r) => r.data);

}
