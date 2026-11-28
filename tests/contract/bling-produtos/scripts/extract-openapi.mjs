#!/usr/bin/env node
// Extrai do OpenAPI oficial do Bling v3 apenas as operações da tag `Produtos`,
// preservando componentes transitivos, segurança e procedência.
//
// Uso:
//   node scripts/extract-openapi.mjs                    # baixa a URL registrada
//   node scripts/extract-openapi.mjs --source spec.json # usa uma cópia local
//   node scripts/extract-openapi.mjs --update-provenance # aceita hash novo
//
// Sem dependências externas: requer apenas Node.js 20+.

import { createHash } from 'node:crypto';
import { mkdir, readFile, writeFile } from 'node:fs/promises';
import { dirname, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const HERE = dirname(fileURLToPath(import.meta.url));
const ROOT = resolve(HERE, '..');
const DEFAULT_OUT = resolve(ROOT, 'openapi/bling-produtos.openapi.json');
const PROVENANCE_PATH = resolve(ROOT, 'openapi/source.json');
const DEFAULT_URL =
  'https://developer.bling.com.br/build/assets/openapi-Dfpp2fup.json';
const TAG = 'Produtos';

function parseArgs(argv) {
  const args = { source: null, url: null, out: DEFAULT_OUT, updateProvenance: false };
  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i];
    if (arg === '--source') args.source = argv[++i];
    else if (arg === '--url') args.url = argv[++i];
    else if (arg === '--out') args.out = argv[++i];
    else if (arg === '--update-provenance') args.updateProvenance = true;
    else if (arg === '--help' || arg === '-h') {
      console.log(
        'Uso: node scripts/extract-openapi.mjs [--source <arquivo>] [--url <url>] [--out <arquivo>] [--update-provenance]',
      );
      process.exit(0);
    } else {
      throw new Error(`Argumento desconhecido: ${arg}`);
    }
  }
  return args;
}

const sha256 = (buffer) => createHash('sha256').update(buffer).digest('hex');

function resolvePointer(document, ref) {
  if (!ref.startsWith('#/')) {
    throw new Error(`Referência externa não suportada: ${ref}`);
  }
  return ref
    .slice(2)
    .split('/')
    .map((part) => part.replaceAll('~1', '/').replaceAll('~0', '~'))
    .reduce((node, part) => {
      if (node === null || typeof node !== 'object' || !(part in node)) {
        throw new Error(`Referência quebrada: ${ref}`);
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

function isProductOperation(operation) {
  return Boolean(operation && Array.isArray(operation.tags) && operation.tags.includes(TAG));
}

function selectProductPaths(source) {
  const paths = {};
  for (const [path, pathItem] of Object.entries(source.paths ?? {})) {
    if (!pathItem || typeof pathItem !== 'object') continue;
    const kept = {};
    for (const [key, value] of Object.entries(pathItem)) {
      if (key === 'get' || key === 'put' || key === 'post' || key === 'delete' ||
          key === 'options' || key === 'head' || key === 'patch' || key === 'trace') {
        if (isProductOperation(value)) kept[key] = value;
      } else {
        kept[key] = value;
      }
    }
    if (Object.keys(kept).length > 0) paths[path] = kept;
  }
  return paths;
}

function transitiveRefs(selectedPaths, security, source) {
  const found = new Set();
  collectRefs(selectedPaths, found);
  collectRefs(security, found);
  for (const requirement of security ?? []) {
    for (const scheme of Object.keys(requirement)) {
      found.add(`#/components/securitySchemes/${scheme}`);
    }
  }
  for (const [path, pathItem] of Object.entries(selectedPaths)) {
    for (const [method, operation] of Object.entries(pathItem)) {
      if (!operation || typeof operation !== 'object' || !('responses' in operation)) continue;
      for (const requirement of operation.security ?? []) {
        for (const scheme of Object.keys(requirement)) {
          found.add(`#/components/securitySchemes/${scheme}`);
        }
      }
      void method;
      void path;
    }
  }

  const resolved = new Set(found);
  let pending = [...found];
  while (pending.length > 0) {
    const ref = pending.pop();
    const target = resolvePointer(source, ref);
    const nested = new Set();
    collectRefs(target, nested);
    for (const nestedRef of nested) {
      if (!resolved.has(nestedRef)) {
        resolved.add(nestedRef);
        pending.push(nestedRef);
      }
    }
  }
  return resolved;
}

function subsetComponents(source, refs) {
  const components = {};
  for (const [group, entries] of Object.entries(source.components ?? {})) {
    if (!entries || typeof entries !== 'object') continue;
    const kept = {};
    for (const [name, value] of Object.entries(entries)) {
      if (refs.has(`#/components/${group}/${name}`)) kept[name] = value;
    }
    if (Object.keys(kept).length > 0) components[group] = kept;
  }
  return components;
}

function assertAllRefsResolve(document) {
  const refs = new Set();
  collectRefs(document, refs);
  for (const ref of refs) resolvePointer(document, ref);
  return refs.size;
}

function buildSlice(source) {
  const paths = selectProductPaths(source);
  if (Object.keys(paths).length === 0) {
    throw new Error(`Nenhum caminho com a tag exata "${TAG}" no snapshot de origem.`);
  }
  const security = source.security;
  const refs = transitiveRefs(paths, security, source);
  const components = subsetComponents(source, refs);
  const slice = { openapi: source.openapi, info: source.info, servers: source.servers };
  if (security !== undefined) slice.security = security;
  const tags = (source.tags ?? []).filter((tag) => tag.name === TAG);
  if (tags.length > 0) slice.tags = tags;
  slice.paths = paths;
  slice.components = components;
  assertAllRefsResolve(slice);
  return slice;
}

async function loadSource(args, provenance) {
  if (args.source) {
    return {
      buffer: await readFile(resolve(args.source)),
      url: args.url ?? provenance?.source?.url ?? DEFAULT_URL,
      origin: `arquivo local ${args.source}`,
    };
  }
  const url = args.url ?? provenance?.source?.url ?? DEFAULT_URL;
  const response = await fetch(url);
  if (!response.ok) {
    throw new Error(`Falha ao baixar ${url}: HTTP ${response.status}`);
  }
  return {
    buffer: Buffer.from(await response.arrayBuffer()),
    url,
    origin: url,
  };
}

async function readProvenance() {
  try {
    return JSON.parse(await readFile(PROVENANCE_PATH, 'utf8'));
  } catch (error) {
    if (error.code === 'ENOENT') return null;
    throw error;
  }
}

async function main() {
  const args = parseArgs(process.argv.slice(2));
  const provenance = await readProvenance();
  const loaded = await loadSource(args, provenance);
  const sourceHash = sha256(loaded.buffer);

  if (provenance?.source?.sha256 && provenance.source.sha256 !== sourceHash && !args.updateProvenance) {
    throw new Error(
      `O snapshot de origem mudou.\n  registrado: ${provenance.source.sha256}\n  recebido:   ${sourceHash}\n` +
        'Revise as diferenças e repita com --update-provenance para fixar a nova versão.',
    );
  }

  const source = JSON.parse(loaded.buffer.toString('utf8'));
  const slice = buildSlice(source);
  const outPath = resolve(args.out);
  await mkdir(dirname(outPath), { recursive: true });
  const serialized = `${JSON.stringify(slice, null, 2)}\n`;
  await writeFile(outPath, serialized, 'utf8');
  const sliceBuffer = Buffer.from(serialized, 'utf8');

  const pathCount = Object.keys(slice.paths).length;
  const operationCount = Object.values(slice.paths).reduce(
    (total, pathItem) =>
      total +
      Object.keys(pathItem).filter((key) =>
        ['get', 'put', 'post', 'delete', 'options', 'head', 'patch', 'trace'].includes(key),
      ).length,
    0,
  );
  const componentCount = Object.values(slice.components).reduce(
    (total, group) => total + Object.keys(group).length,
    0,
  );

  const nextProvenance = {
    source: {
      url: loaded.url,
      sha256: sourceHash,
      bytes: loaded.buffer.length,
      fetchedAt: new Date().toISOString(),
    },
    slice: {
      path: relative(ROOT, outPath).split('\\').join('/'),
      tag: TAG,
      sha256: sha256(sliceBuffer),
      bytes: sliceBuffer.length,
      paths: pathCount,
      operations: operationCount,
      components: componentCount,
    },
    generator: 'scripts/extract-openapi.mjs',
  };
  await writeFile(PROVENANCE_PATH, `${JSON.stringify(nextProvenance, null, 2)}\n`, 'utf8');

  console.log(`Origem: ${loaded.origin}`);
  console.log(`Hash da origem: ${sourceHash}`);
  console.log(`Recorte: ${pathCount} caminhos, ${operationCount} operações, ${componentCount} componentes`);
  console.log(`Escrito: ${relative(ROOT, outPath)}`);
  console.log(`Procedência: ${relative(ROOT, PROVENANCE_PATH)}`);
}

main().catch((error) => {
  console.error(`Erro: ${error.message}`);
  process.exitCode = 1;
});
