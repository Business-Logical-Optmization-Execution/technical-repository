#!/usr/bin/env node
// Confere o recorte OpenAPI fixado: procedência, quatro caminhos, nove
// operações da tag `Produtos`, referências resolvíveis e segurança preservada.
//
// Uso:
//   node scripts/verify-slice.mjs
//   node scripts/verify-slice.mjs --source spec.json   # confere também o hash da origem
//
// Sem dependências externas: requer apenas Node.js 20+.

import { createHash } from 'node:crypto';
import { readFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = dirname(fileURLToPath(import.meta.url));
const ROOT = resolve(HERE, '..');
const SLICE_PATH = resolve(ROOT, 'openapi/bling-produtos.openapi.json');
const PROVENANCE_PATH = resolve(ROOT, 'openapi/source.json');
const TAG = 'Produtos';

const EXPECTED_OPERATIONS = [
  'GET /produtos',
  'POST /produtos',
  'DELETE /produtos',
  'GET /produtos/{idProduto}',
  'PUT /produtos/{idProduto}',
  'PATCH /produtos/{idProduto}',
  'DELETE /produtos/{idProduto}',
  'PATCH /produtos/{idProduto}/situacoes',
  'POST /produtos/situacoes',
];

const HTTP_METHODS = ['get', 'put', 'post', 'delete', 'options', 'head', 'patch', 'trace'];
const failures = [];
const checks = [];

function check(label, condition, detail) {
  if (condition) {
    checks.push(`OK   ${label}`);
  } else {
    failures.push(`FALHA ${label}${detail ? ` — ${detail}` : ''}`);
  }
}

const sha256 = (buffer) => createHash('sha256').update(buffer).digest('hex');

function resolvePointer(document, ref) {
  if (!ref.startsWith('#/')) {
    throw new Error(`referência externa não suportada: ${ref}`);
  }
  return ref
    .slice(2)
    .split('/')
    .map((part) => part.replaceAll('~1', '/').replaceAll('~0', '~'))
    .reduce((node, part) => {
      if (node === null || typeof node !== 'object' || !(part in node)) {
        throw new Error(`referência quebrada: ${ref}`);
      }
      return node[part];
    }, document);
}

function collectRefs(node, found) {
  if (Array.isArray(node)) {
    for (const item of node) collectRefs(item, found);
    return;
  }
  if (node && typeof node === 'object') {
    for (const [key, value] of Object.entries(node)) {
      if (key === '$ref') found.add(value);
      else collectRefs(value, found);
    }
  }
}

function parseArgs(argv) {
  const args = { source: null };
  for (let i = 0; i < argv.length; i += 1) {
    if (argv[i] === '--source') args.source = argv[++i];
    else throw new Error(`Argumento desconhecido: ${argv[i]}`);
  }
  return args;
}

async function main() {
  const args = parseArgs(process.argv.slice(2));
  const sliceBuffer = await readFile(SLICE_PATH);
  const provenance = JSON.parse(await readFile(PROVENANCE_PATH, 'utf8'));
  const slice = JSON.parse(sliceBuffer.toString('utf8'));

  check('procedência registra a URL de origem', typeof provenance.source?.url === 'string' &&
    provenance.source.url.startsWith('https://developer.bling.com.br/build/assets/'));
  check('procedência registra SHA-256 da origem', /^[a-f0-9]{64}$/.test(provenance.source?.sha256 ?? ''));
  check('hash do recorte confere com a procedência', sha256(sliceBuffer) === provenance.slice?.sha256,
    `esperado ${provenance.slice?.sha256}, obtido ${sha256(sliceBuffer)}`);
  check('tag registrada é `Produtos`', provenance.slice?.tag === TAG);

  const paths = Object.keys(slice.paths ?? {});
  const expectedPaths = [...new Set(EXPECTED_OPERATIONS.map((entry) => entry.split(' ')[1]))];
  check('quatro caminhos exatamente', paths.length === expectedPaths.length,
    `encontrados: ${paths.join(', ')}`);
  check('conjunto de caminhos é o esperado',
    expectedPaths.every((path) => paths.includes(path)) &&
      paths.every((path) => expectedPaths.includes(path)),
    `encontrados: ${paths.join(', ')}`);

  const operations = [];
  for (const [path, pathItem] of Object.entries(slice.paths ?? {})) {
    for (const [key, value] of Object.entries(pathItem)) {
      if (!HTTP_METHODS.includes(key)) continue;
      operations.push(`${key.toUpperCase()} ${path}`);
      check(`operação ${key.toUpperCase()} ${path} declara a tag exata \`${TAG}\``,
        Array.isArray(value.tags) && value.tags.includes(TAG));
      check(`operação ${key.toUpperCase()} ${path} tem respostas`,
        value.responses && Object.keys(value.responses).length > 0);
    }
  }
  check('nove operações exatamente', operations.length === EXPECTED_OPERATIONS.length,
    `encontradas: ${operations.join(', ')}`);
  check('pares método/caminho são os esperados',
    EXPECTED_OPERATIONS.every((entry) => operations.includes(entry)) &&
      operations.every((entry) => EXPECTED_OPERATIONS.includes(entry)),
    `encontrados: ${operations.join(', ')}`);

  const refs = new Set();
  collectRefs(slice, refs);
  const broken = [];
  for (const ref of refs) {
    try {
      resolvePointer(slice, ref);
    } catch (error) {
      broken.push(error.message);
    }
  }
  check('nenhuma referência quebrada', broken.length === 0, broken.join('; '));
  check('recorte não contém referências externas',
    [...refs].every((ref) => ref.startsWith('#/')));

  const componentRefs = [...refs].filter((ref) => ref.startsWith('#/components/'));
  const usedSecuritySchemes = new Set();
  const collectSecuritySchemes = (requirements) => {
    for (const requirement of requirements ?? []) {
      for (const scheme of Object.keys(requirement)) usedSecuritySchemes.add(scheme);
    }
  };
  collectSecuritySchemes(slice.security);
  for (const pathItem of Object.values(slice.paths ?? {})) {
    for (const [key, value] of Object.entries(pathItem)) {
      if (HTTP_METHODS.includes(key)) collectSecuritySchemes(value.security);
    }
  }
  const unreferenced = [];
  for (const [group, entries] of Object.entries(slice.components ?? {})) {
    for (const name of Object.keys(entries)) {
      const referenced =
        componentRefs.includes(`#/components/${group}/${name}`) ||
        (group === 'securitySchemes' && usedSecuritySchemes.has(name));
      if (!referenced) unreferenced.push(`${group}/${name}`);
    }
  }
  check('todos os componentes do recorte são referenciados', unreferenced.length === 0,
    unreferenced.join(', '));

  const security = slice.security ?? [];
  const requiredSchemes = new Set(
    security.flatMap((requirement) => Object.keys(requirement)),
  );
  check('segurança global preservada', requiredSchemes.size > 0,
    'nenhum esquema de segurança global');
  for (const scheme of requiredSchemes) {
    check(`esquema de segurança ${scheme} presente`,
      Boolean(slice.components?.securitySchemes?.[scheme]));
  }
  check('esquema OAuth2-Docs preservado',
    Boolean(slice.components?.securitySchemes?.['OAuth2-Docs']));

  if (args.source) {
    const sourceBuffer = await readFile(resolve(args.source));
    check('hash do snapshot de origem confere com a procedência',
      sha256(sourceBuffer) === provenance.source?.sha256,
      `esperado ${provenance.source?.sha256}, obtido ${sha256(sourceBuffer)}`);
  }

  for (const line of checks) console.log(line);
  if (failures.length > 0) {
    for (const line of failures) console.error(line);
    console.error(`\n${failures.length} verificação(ões) falharam.`);
    process.exitCode = 1;
    return;
  }
  console.log(
    `\nRecorte válido: ${expectedPaths.length} caminhos, ${operations.length} operações, ` +
      `${componentRefs.length} referências resolvidas.`,
  );
}

main().catch((error) => {
  console.error(`Erro: ${error.message}`);
  process.exitCode = 1;
});
