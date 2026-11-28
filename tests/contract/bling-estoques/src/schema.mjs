// Validador mínimo de respostas contra os schemas do recorte OpenAPI.
// Cobre o que o recorte usa: $ref, allOf, type, enum, properties, items e required.
// Também recusa campos que o schema não declara, para o mock não inventar dados.

import { resolvePointer } from '../scripts/shared.mjs';

function tipoDe(value) {
  if (value === null) return 'null';
  if (Array.isArray(value)) return 'array';
  if (typeof value === 'number') return Number.isInteger(value) ? 'integer' : 'number';
  return typeof value;
}

function compativel(esperado, real) {
  if (esperado === real) return true;
  return esperado === 'number' && real === 'integer';
}

// Junta os ramos de allOf em um único schema de objeto.
function achatar(document, schema) {
  if (schema?.$ref) return achatar(document, resolvePointer(document, schema.$ref));
  if (!schema?.allOf) return schema ?? {};
  const resultado = { type: 'object', properties: {}, required: [] };
  for (const ramo of schema.allOf) {
    const parte = achatar(document, ramo);
    Object.assign(resultado.properties, parte.properties ?? {});
    resultado.required.push(...(parte.required ?? []));
  }
  return resultado;
}

export function validar(document, schema, value, caminho = '$', erros = []) {
  const alvo = achatar(document, schema);
  const real = tipoDe(value);
  const esperado = alvo.type ?? (alvo.properties ? 'object' : undefined);

  if (esperado && !compativel(esperado, real)) {
    erros.push(`${caminho}: esperado ${esperado}, veio ${real}`);
    return erros;
  }
  if (alvo.enum && !alvo.enum.includes(value)) {
    erros.push(`${caminho}: ${JSON.stringify(value)} fora de ${JSON.stringify(alvo.enum)}`);
  }
  if (real === 'object' && alvo.properties) {
    for (const nome of alvo.required ?? []) {
      // O ErrorResponse oficial exige "error.type", "message" e "description", que não são
      // propriedades dele (ficam dentro de "error"). Só valem obrigatórios declarados.
      if (nome in alvo.properties && !(nome in value)) erros.push(`${caminho}.${nome}: obrigatório ausente`);
    }
    for (const [nome, item] of Object.entries(value)) {
      if (!(nome in alvo.properties)) erros.push(`${caminho}.${nome}: campo não declarado na especificação`);
      else validar(document, alvo.properties[nome], item, `${caminho}.${nome}`, erros);
    }
  }
  if (real === 'array' && alvo.items) {
    value.forEach((item, indice) => validar(document, alvo.items, item, `${caminho}[${indice}]`, erros));
  }
  return erros;
}

export function schemaDaResposta(document, path, method, status) {
  const operacao = document.paths?.[path]?.[method.toLowerCase()];
  if (!operacao) throw new Error(`Operação ausente no recorte: ${method} ${path}`);
  const resposta = operacao.responses?.[String(status)];
  if (!resposta) return { declarado: false, schema: null };
  return { declarado: true, schema: resposta.content?.['application/json']?.schema ?? null };
}
