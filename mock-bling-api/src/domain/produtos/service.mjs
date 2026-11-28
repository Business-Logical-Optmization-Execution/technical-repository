// Regras de negócio dos produtos. Cada operação lê o estado, calcula o
// resultado em memória e grava uma única vez quando há mudança.

import { nowStamp } from '../dates.mjs';
import { invalidField, notFound, validationError } from '../errors.mjs';
import { parseListQuery, selectProdutos } from './filters.mjs';
import { toDetalhe, toResumo } from './projections.mjs';
import { mergeProduto, normalizeProduto } from './validation.mjs';

const SITUACOES = ['A', 'I', 'E'];

function alertaNaoEncontrado(id, acao) {
  return {
    id,
    error: {
      type: 'RESOURCE_NOT_FOUND',
      message: 'Produto não encontrado',
      description: `O produto ${id} não existe ou já foi excluído para ${acao}.`,
    },
  };
}

export function createProdutoService({ store }) {
  const readProdutos = () => store.collection('produtos') ?? [];
  const saveProdutos = (produtos) => store.replaceState({ ...store.state(), produtos });

  function nextId(produtos) {
    const max = produtos.reduce((current, produto) => Math.max(current, produto.id), 0);
    const id = max + 1;
    if (!Number.isSafeInteger(id)) {
      throw new Error('Não foi possível gerar um ID numérico seguro.');
    }
    return id;
  }

  function requireProduto(produtos, id, { permitirExcluido = false } = {}) {
    const index = produtos.findIndex((produto) => produto.id === id);
    if (index < 0) return null;
    if (!permitirExcluido && produtos[index]._local?.excluido) return null;
    return index;
  }

  function validateSituacao(situacao) {
    if (!SITUACOES.includes(situacao)) {
      throw invalidField('situacao', 'Valores aceitos: "A", "I" ou "E".');
    }
    return situacao;
  }

  function validateIds(ids) {
    if (!Array.isArray(ids) || ids.length === 0) {
      throw validationError('IDs ausentes', 'Informe ao menos um ID de produto.');
    }
    for (const id of ids) {
      if (!Number.isSafeInteger(id) || id < 1) {
        throw invalidField('idsProdutos', 'Todos os IDs devem ser inteiros positivos.');
      }
    }
  }

  return {
    list(query) {
      const options = parseListQuery(query);
      return selectProdutos(readProdutos(), options).map(toResumo);
    },

    get(id) {
      const produtos = readProdutos();
      const index = requireProduto(produtos, id);
      if (index === null) throw notFound();
      return toDetalhe(produtos[index]);
    },

    create(body) {
      const input = normalizeProduto(body);
      const produtos = readProdutos();
      const now = nowStamp();
      const produto = {
        id: nextId(produtos),
        ...input,
        dataInclusao: now,
        dataAlteracao: now,
        _local: { excluido: false, lojas: [], saldos: {} },
      };
      produtos.push(produto);
      saveProdutos(produtos);
      return { id: produto.id };
    },

    replace(id, body) {
      const produtos = readProdutos();
      const index = produtos.findIndex((produto) => produto.id === id);
      if (index < 0) {
        // Hipótese local da V1: o snapshot lista 400 em PUT, sem associar a
        // causa a ID inexistente. Não criar registro implicitamente.
        throw validationError(
          'Produto não encontrado',
          'O PUT não cria produto; confira o ID antes de reenviar.',
        );
      }
      if (produtos[index]._local?.excluido) throw notFound();

      const input = normalizeProduto(body);
      produtos[index] = {
        id,
        ...input,
        dataInclusao: produtos[index].dataInclusao,
        dataAlteracao: nowStamp(),
        _local: produtos[index]._local,
      };
      saveProdutos(produtos);
      return { id };
    },

    patch(id, body) {
      const produtos = readProdutos();
      const index = produtos.findIndex((produto) => produto.id === id);
      if (index < 0) {
        throw validationError(
          'Produto não encontrado',
          'O PATCH não cria produto; confira o ID antes de reenviar.',
        );
      }
      if (produtos[index]._local?.excluido) throw notFound();

      const input = normalizeProduto(body, { partial: true });
      produtos[index] = {
        ...mergeProduto(produtos[index], input),
        id,
        dataInclusao: produtos[index].dataInclusao,
        dataAlteracao: nowStamp(),
        _local: produtos[index]._local,
      };
      saveProdutos(produtos);
      return { id };
    },

    remove(id) {
      const produtos = readProdutos();
      const index = requireProduto(produtos, id);
      if (index === null) throw notFound();

      produtos[index] = {
        ...produtos[index],
        dataAlteracao: nowStamp(),
        _local: { ...produtos[index]._local, excluido: true },
      };
      saveProdutos(produtos);
    },

    changeSituacao(id, situacao) {
      validateSituacao(situacao);
      const produtos = readProdutos();
      const index = requireProduto(produtos, id);
      if (index === null) throw notFound();

      const produto = produtos[index];
      const local = { ...produto._local };
      if (situacao === 'E') {
        local.excluido = true;
      } else {
        local.excluido = false;
        produto.situacao = situacao;
      }
      produtos[index] = { ...produto, dataAlteracao: nowStamp(), _local: local };
      saveProdutos(produtos);
    },

    removeMany(ids) {
      validateIds(ids);
      const produtos = readProdutos();
      const alertas = [];
      let changed = false;
      const now = nowStamp();

      for (const id of ids) {
        const index = requireProduto(produtos, id);
        if (index === null) {
          alertas.push(alertaNaoEncontrado(id, 'exclusão'));
          continue;
        }
        produtos[index] = {
          ...produtos[index],
          dataAlteracao: now,
          _local: { ...produtos[index]._local, excluido: true },
        };
        changed = true;
      }

      if (changed) saveProdutos(produtos);
      return alertas;
    },

    changeSituacaoMany(ids, situacao) {
      validateIds(ids);
      validateSituacao(situacao);
      const produtos = readProdutos();
      const alertas = [];
      let changed = false;
      const now = nowStamp();

      for (const id of ids) {
        const index = produtos.findIndex((produto) => produto.id === id);
        if (index < 0) {
          alertas.push(alertaNaoEncontrado(id, 'alteração de situação'));
          continue;
        }
        const atual = produtos[index];
        const local = { ...atual._local };
        let alterou = false;
        let proximaSituacao = atual.situacao;

        if (situacao === 'E') {
          if (!local.excluido) {
            local.excluido = true;
            alterou = true;
          }
        } else {
          if (local.excluido) {
            local.excluido = false;
            alterou = true;
          }
          if (atual.situacao !== situacao) {
            proximaSituacao = situacao;
            alterou = true;
          }
        }

        if (!alterou) continue;

        produtos[index] = {
          ...atual,
          situacao: proximaSituacao,
          dataAlteracao: now,
          _local: local,
        };
        changed = true;
      }

      if (changed) saveProdutos(produtos);
      return alertas;
    },

    writeCount() {
      return store.writeCount();
    },
  };
}

