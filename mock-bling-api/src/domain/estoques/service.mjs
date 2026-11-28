// Regras de Estoques (tag Estoques do Bling v3): saldos por depósito e
// lançamentos de entrada (E), saída (S) e balanço (B).

import { nowStamp } from '../dates.mjs';
import {
  ApiProblem,
  invalidField,
  requiredField,
  resourceNotFound,
  validationError,
} from '../errors.mjs';
import { depositoNaoEncontrado } from '../depositos/service.mjs';
import { parseInteger, readArrayQuery, readScalar } from '../produtos/filters.mjs';

const OPERACOES = ['B', 'E', 'S'];

function isPlainObject(value) {
  return value !== null && typeof value === 'object' && !Array.isArray(value);
}

function parseIdsProdutos(query) {
  const values = readArrayQuery(query, 'idsProdutos');
  if (values.length === 0) {
    throw validationError('IDs ausentes', 'Envie idsProdutos[] repetido na query.');
  }
  const ids = values.map((value) => {
    const text = String(value ?? '').trim();
    const id = Number(text);
    if (!/^\d+$/.test(text) || !Number.isSafeInteger(id) || id < 1) {
      throw invalidField('idsProdutos[]', 'Todos os IDs devem ser inteiros positivos.');
    }
    return id;
  });
  return [...new Set(ids)];
}

// O filtro de saldo tem padrão 1 (positivo) na especificação, como na listagem de produtos.
function matchesSaldo(saldo, filtro) {
  if (filtro === 0) return saldo === 0;
  if (filtro === 1) return saldo > 0;
  return saldo < 0;
}

function numero(value, campo, { minimo, exclusivo = false }) {
  if (typeof value !== 'number' || !Number.isFinite(value)) {
    throw invalidField(campo, 'Deve ser um número.');
  }
  if (exclusivo ? value <= minimo : value < minimo) {
    throw invalidField(campo, exclusivo ? `Deve ser maior que ${minimo}.` : `Deve ser maior ou igual a ${minimo}.`);
  }
  return value;
}

function lerReferencia(body, campo) {
  if (body[campo] === undefined || body[campo] === null) {
    throw requiredField(campo, 'no registro de estoque');
  }
  if (!isPlainObject(body[campo]) || body[campo].id === undefined || body[campo].id === null) {
    throw requiredField(`${campo}.id`, 'no registro de estoque');
  }
  const id = body[campo].id;
  if (!Number.isSafeInteger(id) || id < 1) {
    throw invalidField(campo, `O ID do ${campo} deve ser um inteiro positivo.`);
  }
  return id;
}

function normalizeLancamento(body) {
  if (!isPlainObject(body)) {
    throw validationError('Corpo inválido', 'Envie um objeto JSON com os dados do registro de estoque.');
  }
  const produtoId = lerReferencia(body, 'produto');
  const depositoId = lerReferencia(body, 'deposito');

  if (body.operacao === undefined || body.operacao === null) {
    throw requiredField('operacao', 'no registro de estoque');
  }
  if (!OPERACOES.includes(body.operacao)) {
    throw invalidField('operacao', 'Valores aceitos: "B" (balanço), "E" (entrada) ou "S" (saída).');
  }
  if (body.quantidade === undefined || body.quantidade === null) {
    throw requiredField('quantidade', 'no registro de estoque');
  }
  const quantidade = numero(body.quantidade, 'quantidade', {
    minimo: 0,
    exclusivo: body.operacao !== 'B',
  });

  const lancamento = { produtoId, depositoId, operacao: body.operacao, quantidade };
  if (body.preco !== undefined && body.preco !== null) {
    lancamento.preco = numero(body.preco, 'preco', { minimo: 0 });
  }
  if (body.custo !== undefined && body.custo !== null) {
    lancamento.custo = numero(body.custo, 'custo', { minimo: 0 });
  }
  if (body.observacoes !== undefined && body.observacoes !== null) {
    if (typeof body.observacoes !== 'string') throw invalidField('observacoes', 'Deve ser texto.');
    lancamento.observacoes = body.observacoes;
  }
  return lancamento;
}

function aplicarOperacao(atual, operacao, quantidade) {
  if (operacao === 'E') return atual + quantidade;
  if (operacao === 'S') return atual - quantidade;
  return quantidade;
}

export function createEstoqueService({ store }) {
  const read = (name) => store.collection(name) ?? [];

  function saldoDe(produto, depositoId) {
    return Number(produto._local?.saldos?.[String(depositoId)] ?? 0);
  }

  function selecionarProdutos(query) {
    const ids = parseIdsProdutos(query);
    const codigos = readArrayQuery(query, 'codigos').map((value) => String(value));
    const filtro = parseInteger(readScalar(query, 'filtroSaldoEstoque') ?? 1, 'filtroSaldoEstoque', {
      min: 0,
      max: 2,
    });
    const produtos = read('produtos');
    const selecionados = ids
      .map((id) => produtos.find((produto) => produto.id === id && !produto._local?.excluido))
      .filter(Boolean)
      .filter((produto) => codigos.length === 0 || codigos.includes(produto.codigo));
    return { selecionados, filtro };
  }

  return {
    saldosPorDeposito(depositoId, query) {
      const deposito = read('depositos').find((item) => item.id === depositoId);
      if (!deposito) throw depositoNaoEncontrado(depositoId);
      const { selecionados, filtro } = selecionarProdutos(query);

      return selecionados
        .map((produto) => {
          const saldo = saldoDe(produto, depositoId);
          return {
            produto: { id: produto.id, codigo: produto.codigo },
            saldoFisicoTotal: saldo,
            saldoVirtualTotal: saldo,
          };
        })
        .filter((item) => matchesSaldo(item.saldoFisicoTotal, filtro));
    },

    // Hipótese local: depósitos com desconsiderarSaldo não entram no total.
    saldosTodos(query) {
      const depositos = read('depositos').slice().sort((a, b) => a.id - b.id);
      const { selecionados, filtro } = selecionarProdutos(query);

      return selecionados
        .map((produto) => {
          const porDeposito = depositos.map((deposito) => {
            const saldo = saldoDe(produto, deposito.id);
            return { id: deposito.id, saldoFisico: saldo, saldoVirtual: saldo, considerado: !deposito.desconsiderarSaldo };
          });
          const total = porDeposito
            .filter((item) => item.considerado)
            .reduce((soma, item) => soma + item.saldoFisico, 0);
          return {
            produto: { id: produto.id, codigo: produto.codigo },
            saldoFisicoTotal: total,
            saldoVirtualTotal: total,
            depositos: porDeposito.map(({ id, saldoFisico, saldoVirtual }) => ({ id, saldoFisico, saldoVirtual })),
          };
        })
        .filter((item) => matchesSaldo(item.saldoFisicoTotal, filtro));
    },

    lancar(body) {
      const input = normalizeLancamento(body);
      const state = store.state();
      const produtos = state.produtos ?? [];
      const depositos = state.depositos ?? [];
      const estoques = state.estoques ?? [];

      const index = produtos.findIndex((produto) => produto.id === input.produtoId && !produto._local?.excluido);
      if (index < 0) {
        throw invalidField('produto', `O produto ${input.produtoId} não existe ou foi excluído.`);
      }
      const deposito = depositos.find((item) => item.id === input.depositoId);
      if (!deposito) throw invalidField('deposito', `O depósito ${input.depositoId} não existe.`);
      if (deposito.situacao !== 1) {
        throw invalidField('deposito', `O depósito ${input.depositoId} está inativo.`);
      }

      const produto = produtos[index];
      const saldoAnterior = saldoDe(produto, input.depositoId);
      const saldoPosterior = aplicarOperacao(saldoAnterior, input.operacao, input.quantidade);
      produtos[index] = {
        ...produto,
        _local: {
          ...produto._local,
          saldos: { ...(produto._local?.saldos ?? {}), [String(input.depositoId)]: saldoPosterior },
        },
      };

      const id = estoques.reduce((maior, item) => Math.max(maior, item.id), 0) + 1;
      const registro = {
        id,
        produto: { id: input.produtoId },
        deposito: { id: input.depositoId },
        operacao: input.operacao,
        quantidade: input.quantidade,
        data: nowStamp(),
        _local: { saldoAnterior, saldoPosterior },
      };
      for (const campo of ['preco', 'custo', 'observacoes']) {
        if (input[campo] !== undefined) registro[campo] = input[campo];
      }
      estoques.push(registro);

      store.replaceState({ ...state, produtos, estoques });
      return { id };
    },

    alterar(id, body) {
      if (!isPlainObject(body)) {
        throw validationError('Corpo inválido', 'Envie um objeto JSON com os dados do registro de estoque.');
      }
      const campos = ['preco', 'precoCusto', 'observacoes'].filter((campo) => body[campo] !== undefined);
      if (campos.length === 0) {
        throw new ApiProblem(400, {
          type: 'EMPTY_REQUEST_BODY',
          message: 'Nada para alterar',
          description: 'Informe preco, precoCusto ou observacoes.',
        });
      }
      const state = store.state();
      const estoques = state.estoques ?? [];
      const index = estoques.findIndex((item) => item.id === id);
      if (index < 0) {
        throw resourceNotFound('Registro de estoque não encontrado', `O registro de estoque ${id} não existe.`);
      }

      const atualizado = { ...estoques[index] };
      if (body.preco !== undefined) atualizado.preco = numero(body.preco, 'preco', { minimo: 0 });
      if (body.precoCusto !== undefined) atualizado.custo = numero(body.precoCusto, 'precoCusto', { minimo: 0 });
      if (body.observacoes !== undefined) {
        if (typeof body.observacoes !== 'string') throw invalidField('observacoes', 'Deve ser texto.');
        atualizado.observacoes = body.observacoes;
      }
      estoques[index] = atualizado;
      store.replaceState({ ...state, estoques });
    },
  };
}
