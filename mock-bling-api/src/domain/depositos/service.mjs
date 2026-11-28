// Regras dos depósitos (tag Depósitos do Bling v3). O saldo de cada produto
// fica em produto._local.saldos, indexado pelo id do depósito.

import { invalidField, requiredField, resourceNotFound, validationError } from '../errors.mjs';
import { parseInteger, readScalar } from '../produtos/filters.mjs';

const CAMPOS = ['descricao', 'situacao', 'padrao', 'desconsiderarSaldo'];
const MAXIMO_DEPOSITOS = 100;
const MAXIMO_DESCRICAO = 120;

export function toDeposito(deposito) {
  return {
    id: deposito.id,
    descricao: deposito.descricao,
    situacao: deposito.situacao,
    padrao: deposito.padrao,
    desconsiderarSaldo: deposito.desconsiderarSaldo,
  };
}

export function depositoNaoEncontrado(id) {
  return resourceNotFound('Depósito não encontrado', `O depósito ${id} não existe.`);
}

function normalizeDeposito(body) {
  if (body === null || typeof body !== 'object' || Array.isArray(body)) {
    throw validationError('Corpo inválido', 'Envie um objeto JSON com os dados do depósito.');
  }
  for (const campo of CAMPOS) {
    if (body[campo] === undefined || body[campo] === null) {
      throw requiredField(campo, 'no cadastro de depósito');
    }
  }
  const descricao = typeof body.descricao === 'string' ? body.descricao.trim() : '';
  if (descricao === '') throw invalidField('descricao', 'Informe a descrição do depósito.');
  if (descricao.length > MAXIMO_DESCRICAO) {
    throw invalidField('descricao', `Use no máximo ${MAXIMO_DESCRICAO} caracteres.`);
  }
  if (body.situacao !== 0 && body.situacao !== 1) {
    throw invalidField('situacao', 'Valores aceitos: 0 (inativo) ou 1 (ativo).');
  }
  if (typeof body.padrao !== 'boolean') throw invalidField('padrao', 'Deve ser booleano.');
  if (typeof body.desconsiderarSaldo !== 'boolean') {
    throw invalidField('desconsiderarSaldo', 'Deve ser booleano.');
  }
  return {
    descricao,
    situacao: body.situacao,
    padrao: body.padrao,
    desconsiderarSaldo: body.desconsiderarSaldo,
  };
}

// Hipótese local: a conta tem um único depósito padrão. Marcar outro como
// padrão desmarca o anterior.
function aplicarPadrao(depositos, idPadrao) {
  return depositos.map((deposito) =>
    deposito.id === idPadrao ? deposito : { ...deposito, padrao: false },
  );
}

export function createDepositoService({ store }) {
  const readDepositos = () => store.collection('depositos') ?? [];
  const saveDepositos = (depositos) => store.replaceState({ ...store.state(), depositos });

  return {
    list(query = {}) {
      const pagina = parseInteger(readScalar(query, 'pagina') ?? 1, 'pagina', { min: 1 });
      const limite = parseInteger(readScalar(query, 'limite') ?? 100, 'limite', { min: 1 });
      const situacao = parseInteger(readScalar(query, 'situacao') ?? 1, 'situacao', { min: 0, max: 1 });
      const descricaoRaw = readScalar(query, 'descricao');
      const descricao = descricaoRaw === undefined ? null : String(descricaoRaw).toLowerCase();

      const selecionados = readDepositos()
        .filter((deposito) => deposito.situacao === situacao)
        .filter((deposito) => descricao === null || deposito.descricao.toLowerCase().includes(descricao))
        .sort((a, b) => a.id - b.id);
      const inicio = (pagina - 1) * limite;
      return selecionados.slice(inicio, inicio + limite).map(toDeposito);
    },

    get(id) {
      const deposito = readDepositos().find((item) => item.id === id);
      if (!deposito) throw depositoNaoEncontrado(id);
      return toDeposito(deposito);
    },

    create(body) {
      const input = normalizeDeposito(body);
      let depositos = readDepositos();
      if (depositos.length >= MAXIMO_DEPOSITOS) {
        throw validationError(
          'Limite de depósitos atingido',
          `Até ${MAXIMO_DEPOSITOS} depósitos podem ser criados.`,
        );
      }
      const id = depositos.reduce((maior, deposito) => Math.max(maior, deposito.id), 0) + 1;
      depositos.push({ id, ...input });
      if (input.padrao) depositos = aplicarPadrao(depositos, id);
      saveDepositos(depositos);
      return { id };
    },

    replace(id, body) {
      let depositos = readDepositos();
      const index = depositos.findIndex((deposito) => deposito.id === id);
      if (index < 0) throw depositoNaoEncontrado(id);
      const input = normalizeDeposito(body);
      depositos[index] = { id, ...input };
      if (input.padrao) depositos = aplicarPadrao(depositos, id);
      saveDepositos(depositos);
      return { id, alertas: [] };
    },
  };
}
