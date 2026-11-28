// Validação e normalização dos campos graváveis de produto simples.
// Campos desconhecidos são ignorados; `duns` é descartado antes de validar
// porque a conta simulada não tem Checkin de Recebimentos.

import { isValidDateOnly } from '../dates.mjs';
import { invalidField, missingField, validationError } from '../errors.mjs';

const REQUIRED = ['nome', 'tipo', 'situacao', 'formato'];
const TIPOS = ['S', 'P', 'N'];
const FORMATOS = ['S', 'V', 'E'];

function isPlainObject(value) {
  return value !== null && typeof value === 'object' && !Array.isArray(value);
}

function isNumber(value) {
  return typeof value === 'number' && Number.isFinite(value) && value >= 0;
}

function isInteger(value) {
  return Number.isInteger(value) && value >= 0;
}

function text(value, name, { min = 0, max = Infinity, trim = false } = {}) {
  if (typeof value !== 'string') throw invalidField(name, 'Deve ser um texto.');
  const result = trim ? value.trim() : value;
  if (result.length < min) throw invalidField(name, `Deve ter pelo menos ${min} caractere(s).`);
  if (result.length > max) throw invalidField(name, `Deve ter no máximo ${max} caracteres.`);
  return result;
}

function number(value, name) {
  if (!isNumber(value)) throw invalidField(name, 'Deve ser um número maior ou igual a zero.');
  return value;
}

function integer(value, name) {
  if (!isInteger(value)) throw invalidField(name, 'Deve ser um inteiro maior ou igual a zero.');
  return value;
}

function boolean(value, name) {
  if (typeof value !== 'boolean') throw invalidField(name, 'Deve ser booleano.');
  return value;
}

function oneOf(value, name, allowed) {
  if (!allowed.includes(value)) {
    throw invalidField(name, `Valores aceitos: ${allowed.join(', ')}.`);
  }
  return value;
}

function object(value, name) {
  if (!isPlainObject(value)) throw invalidField(name, 'Deve ser um objeto.');
  return structuredClone(value);
}

function categoria(value) {
  if (!isPlainObject(value)) throw invalidField('categoria', 'Deve ser um objeto com id.');
  if (!Number.isInteger(value.id)) throw invalidField('categoria', 'O id da categoria deve ser inteiro.');
  return { id: value.id };
}

function estoque(value) {
  if (!isPlainObject(value)) throw invalidField('estoque', 'Deve ser um objeto.');
  const result = {};
  if (value.minimo !== undefined) result.minimo = number(value.minimo, 'estoque.minimo');
  if (value.maximo !== undefined) result.maximo = number(value.maximo, 'estoque.maximo');
  if (value.crossdocking !== undefined) result.crossdocking = integer(value.crossdocking, 'estoque.crossdocking');
  if (value.localizacao !== undefined) result.localizacao = text(value.localizacao, 'estoque.localizacao');
  // saldoVirtualTotal é de leitura e não é gravável.
  return result;
}

function dimensoes(value) {
  if (!isPlainObject(value)) throw invalidField('dimensoes', 'Deve ser um objeto.');
  const result = {};
  for (const name of ['largura', 'altura', 'profundidade']) {
    if (value[name] !== undefined) result[name] = number(value[name], `dimensoes.${name}`);
  }
  if (value.unidadeMedida !== undefined) {
    const unidade = String(value.unidadeMedida);
    if (!['0', '1', '2'].includes(unidade)) {
      throw invalidField('dimensoes.unidadeMedida', 'Valores aceitos: "0", "1" ou "2".');
    }
    result.unidadeMedida = unidade;
  }
  return result;
}

function camposCustomizados(value) {
  if (!Array.isArray(value)) throw invalidField('camposCustomizados', 'Deve ser uma lista.');
  return structuredClone(value);
}

const validators = {
  nome: (value) => text(value, 'nome', { min: 1, max: 120, trim: true }),
  codigo: (value) => text(value, 'codigo'),
  gtin: (value) => text(value, 'gtin'),
  gtinEmbalagem: (value) => text(value, 'gtinEmbalagem'),
  marca: (value) => text(value, 'marca'),
  unidade: (value) => text(value, 'unidade'),
  descricaoCurta: (value) => text(value, 'descricaoCurta'),
  descricaoComplementar: (value) => text(value, 'descricaoComplementar'),
  linkExterno: (value) => text(value, 'linkExterno'),
  observacoes: (value) => text(value, 'observacoes'),
  descricaoEmbalagemDiscreta: (value) => text(value, 'descricaoEmbalagemDiscreta'),
  preco: (value) => number(value, 'preco'),
  precoCusto: (value) => number(value, 'precoCusto'),
  pesoLiquido: (value) => number(value, 'pesoLiquido'),
  pesoBruto: (value) => number(value, 'pesoBruto'),
  itensPorCaixa: (value) => number(value, 'itensPorCaixa'),
  volumes: (value) => integer(value, 'volumes'),
  tipo: (value) => {
    if (value === 'P') return value;
    if (TIPOS.includes(value)) {
      throw invalidField('tipo', 'A V1 simula somente produtos simples (tipo "P").');
    }
    throw invalidField('tipo', `Valores documentados: ${TIPOS.join(', ')}.`);
  },
  formato: (value) => {
    if (value === 'S') return value;
    if (FORMATOS.includes(value)) {
      throw invalidField('formato', 'A V1 simula somente o formato simples ("S").');
    }
    throw invalidField('formato', `Valores documentados: ${FORMATOS.join(', ')}.`);
  },
  situacao: (value) => {
    if (value === 'E') {
      throw invalidField('situacao', 'Use PATCH /produtos/{idProduto}/situacoes para excluir.');
    }
    return oneOf(value, 'situacao', ['A', 'I']);
  },
  tipoProducao: (value) => oneOf(value, 'tipoProducao', ['P', 'T']),
  condicao: (value) => oneOf(value, 'condicao', [0, 1, 2]),
  actionEstoque: (value) => oneOf(value, 'actionEstoque', ['Z', 'T']),
  freteGratis: (value) => boolean(value, 'freteGratis'),
  artigoPerigoso: (value) => boolean(value, 'artigoPerigoso'),
  dataValidade: (value) => {
    if (!isValidDateOnly(value)) throw invalidField('dataValidade', 'Use o formato AAAA-MM-DD.');
    return value;
  },
  categoria,
  estoque,
  dimensoes,
  fornecedor: (value) => object(value, 'fornecedor'),
  tributacao: (value) => object(value, 'tributacao'),
  midia: (value) => object(value, 'midia'),
  linhaProduto: (value) => object(value, 'linhaProduto'),
  estrutura: (value) => object(value, 'estrutura'),
  camposCustomizados,
};

export function normalizeProduto(body, { partial = false } = {}) {
  if (!isPlainObject(body)) {
    throw validationError('Corpo inválido', 'Envie um objeto JSON com os dados do produto.');
  }

  const source = { ...body };
  delete source.duns;

  if (!partial) {
    for (const name of REQUIRED) {
      if (source[name] === undefined || source[name] === null) throw missingField(name);
    }
  }

  const result = {};
  for (const [name, validate] of Object.entries(validators)) {
    if (source[name] === undefined) continue;
    result[name] = validate(source[name]);
  }
  return result;
}

// Objetos são mesclados em profundidade; listas e escalares substituem.
export function mergeProduto(base, patch) {
  const result = { ...base };
  for (const [key, value] of Object.entries(patch)) {
    if (isPlainObject(value) && isPlainObject(result[key])) {
      result[key] = mergeProduto(result[key], value);
    } else {
      result[key] = structuredClone(value);
    }
  }
  return result;
}
