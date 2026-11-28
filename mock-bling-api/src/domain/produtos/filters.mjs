// Leitura e validação da query de listagem, combinando filtros antes de paginar.

import { addOneYear, parseBlingDateTime } from '../dates.mjs';
import { invalidField, validationError } from '../errors.mjs';
import { saldoNoDeposito } from './projections.mjs';

const CRITERIOS = [1, 2, 3, 4, 5];
const TIPOS = ['T', 'P', 'S', 'E', 'PS', 'C', 'V'];

export function readScalar(query, name) {
  const value = query?.[name];
  if (value === undefined) return undefined;
  if (Array.isArray(value)) return value[0];
  if (value !== null && typeof value === 'object') {
    throw invalidField(name, 'Parâmetro de consulta inválido.');
  }
  return value;
}

export function readArrayQuery(query, name) {
  const values = [];
  for (const key of [name, `${name}[]`]) {
    const value = query?.[key];
    if (value === undefined) continue;
    if (Array.isArray(value)) values.push(...value);
    else if (value !== null && typeof value === 'object') {
      throw invalidField(`${name}[]`, 'Parâmetro de consulta inválido.');
    } else values.push(value);
  }
  return values;
}

export function parseInteger(value, name, { min = 0, max = Number.MAX_SAFE_INTEGER } = {}) {
  if (typeof value !== 'string' && typeof value !== 'number') {
    throw invalidField(name, 'Deve ser um inteiro.');
  }
  const text = String(value).trim();
  if (text === '' || !/^-?\d+$/.test(text)) throw invalidField(name, 'Deve ser um inteiro.');
  const parsed = Number(text);
  if (!Number.isSafeInteger(parsed) || parsed < min || parsed > max) {
    throw invalidField(name, `Deve estar entre ${min} e ${max}.`);
  }
  return parsed;
}

function parseDate(query, name) {
  const raw = readScalar(query, name);
  if (raw === undefined) return null;
  const date = parseBlingDateTime(raw);
  if (date === null) throw invalidField(name, 'Use o formato AAAA-MM-DD HH:mm:ss.');
  return date;
}

function validateWindow(start, end, label) {
  if (start === null || end === null) return;
  if (end.getTime() < start.getTime()) {
    throw validationError(`Intervalo de ${label} inválido`, 'A data final não pode ser anterior à inicial.');
  }
  if (end.getTime() > addOneYear(start).getTime()) {
    throw validationError(
      `Intervalo de ${label} superior a um ano`,
      'O Bling aceita no máximo um ano entre a data inicial e a final.',
    );
  }
}

export function parseListQuery(query = {}) {
  const criterio = parseInteger(readScalar(query, 'criterio') ?? 1, 'criterio', { min: 1, max: 5 });
  if (!CRITERIOS.includes(criterio)) throw invalidField('criterio', 'Valores aceitos: 1 a 5.');

  const tipo = readScalar(query, 'tipo') ?? 'T';
  if (!TIPOS.includes(tipo)) {
    throw invalidField('tipo', `Valores aceitos: ${TIPOS.join(', ')}.`);
  }

  const pagina = parseInteger(readScalar(query, 'pagina') ?? 1, 'pagina', { min: 1 });
  const limite = parseInteger(readScalar(query, 'limite') ?? 100, 'limite', { min: 1 });

  const saldoRaw = readScalar(query, 'filtroSaldoEstoque');
  const filtroSaldoEstoque = saldoRaw === undefined
    ? 1
    : parseInteger(saldoRaw, 'filtroSaldoEstoque', { min: 0, max: 2 });

  const depositoRaw = readScalar(query, 'filtroSaldoEstoqueDeposito');
  const deposito = depositoRaw === undefined
    ? null
    : parseInteger(depositoRaw, 'filtroSaldoEstoqueDeposito', { min: 1 });

  const idComponenteRaw = readScalar(query, 'idComponente');
  const idComponente = idComponenteRaw === undefined
    ? null
    : parseInteger(idComponenteRaw, 'idComponente', { min: 1 });

  const idCategoriaRaw = readScalar(query, 'idCategoria');
  const idCategoria = idCategoriaRaw === undefined
    ? null
    : parseInteger(idCategoriaRaw, 'idCategoria', { min: 1 });

  const idLojaRaw = readScalar(query, 'idLoja');
  const idLoja = idLojaRaw === undefined
    ? null
    : parseInteger(idLojaRaw, 'idLoja', { min: 1 });

  const nomeRaw = readScalar(query, 'nome');
  const nome = nomeRaw === undefined ? null : String(nomeRaw);

  const idsProdutos = readArrayQuery(query, 'idsProdutos')
    .map((value) => parseInteger(value, 'idsProdutos[]', { min: 1 }));
  const codigos = readArrayQuery(query, 'codigos').map((value) => String(value));
  const gtins = readArrayQuery(query, 'gtins').map((value) => String(value));

  const inclusaoInicial = parseDate(query, 'dataInclusaoInicial');
  const inclusaoFinal = parseDate(query, 'dataInclusaoFinal');
  const alteracaoInicial = parseDate(query, 'dataAlteracaoInicial');
  const alteracaoFinal = parseDate(query, 'dataAlteracaoFinal');
  validateWindow(inclusaoInicial, inclusaoFinal, 'inclusão');
  validateWindow(alteracaoInicial, alteracaoFinal, 'alteração');

  return {
    criterio,
    tipo,
    pagina,
    limite,
    filtroSaldoEstoque,
    deposito,
    idComponente,
    idCategoria,
    idLoja,
    nome,
    idsProdutos,
    codigos,
    gtins,
    inclusaoInicial,
    inclusaoFinal,
    alteracaoInicial,
    alteracaoFinal,
  };
}

function matchesCriterio(produto, criterio) {
  const excluido = Boolean(produto._local?.excluido);
  switch (criterio) {
    case 1: return !excluido;
    case 2: return !excluido && produto.situacao === 'A';
    case 3: return !excluido && produto.situacao === 'I';
    case 4: return excluido;
    case 5: return true;
    default: return false;
  }
}

function matchesTipo(produto, tipo) {
  switch (tipo) {
    case 'T': return true;
    case 'P': return produto.tipo === 'P';
    case 'PS': return produto.tipo === 'P' && produto.formato === 'S';
    default: return false;
  }
}

function within(date, start, end) {
  const time = date?.getTime();
  if (time === undefined) return false;
  if (start !== null && time < start.getTime()) return false;
  if (end !== null && time > end.getTime()) return false;
  return true;
}

function matchesSaldo(produto, filtro, deposito) {
  const saldo = saldoNoDeposito(produto, deposito);
  if (filtro === 0) return saldo === 0;
  if (filtro === 1) return saldo > 0;
  return saldo < 0;
}

export function matchesFilters(produto, options) {
  if (!matchesCriterio(produto, options.criterio)) return false;
  if (!matchesTipo(produto, options.tipo)) return false;
  if (!matchesSaldo(produto, options.filtroSaldoEstoque, options.deposito)) return false;

  if (options.idsProdutos.length > 0 && !options.idsProdutos.includes(produto.id)) return false;
  if (options.codigos.length > 0 && !options.codigos.includes(produto.codigo)) return false;
  if (options.gtins.length > 0 && !options.gtins.includes(produto.gtin)) return false;

  if (options.nome !== null && !String(produto.nome ?? '').toLowerCase().includes(options.nome.toLowerCase())) {
    return false;
  }
  if (options.idCategoria !== null && produto.categoria?.id !== options.idCategoria) return false;
  if (options.idLoja !== null && !(produto._local?.lojas ?? []).includes(options.idLoja)) return false;
  if (options.idComponente !== null) {
    const componentes = Array.isArray(produto.componentes) ? produto.componentes : [];
    if (!componentes.some((componente) => componente?.id === options.idComponente)) return false;
  }

  if (options.inclusaoInicial !== null || options.inclusaoFinal !== null) {
    if (!within(parseBlingDateTime(produto.dataInclusao), options.inclusaoInicial, options.inclusaoFinal)) {
      return false;
    }
  }
  if (options.alteracaoInicial !== null || options.alteracaoFinal !== null) {
    if (!within(parseBlingDateTime(produto.dataAlteracao), options.alteracaoInicial, options.alteracaoFinal)) {
      return false;
    }
  }

  return true;
}

function compareFor(criterio) {
  if (criterio === 1) {
    return (left, right) => {
      const leftDate = parseBlingDateTime(left.dataInclusao)?.getTime() ?? 0;
      const rightDate = parseBlingDateTime(right.dataInclusao)?.getTime() ?? 0;
      return rightDate - leftDate || right.id - left.id;
    };
  }
  return (left, right) => left.id - right.id;
}

export function selectProdutos(produtos, options) {
  const selected = produtos.filter((produto) => matchesFilters(produto, options));
  selected.sort(compareFor(options.criterio));
  const start = (options.pagina - 1) * options.limite;
  return selected.slice(start, start + options.limite);
}
