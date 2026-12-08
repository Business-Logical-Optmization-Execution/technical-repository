#!/usr/bin/env node
// Extrai do OpenAPI oficial do Bling v3 as operações das tags `Depósitos` e
// `Estoques`, com os componentes transitivos, a segurança e a procedência.
//
// Uso:
//   node scripts/extract-openapi.mjs                     # baixa a URL registrada
//   node scripts/extract-openapi.mjs --source spec.json  # usa uma cópia local
//   node scripts/extract-openapi.mjs --update-provenance # aceita hash novo
//
// Sem dependências externas: requer apenas Node.js 20+.

import { readFile, writeFile } from 'node:fs/promises';
import {
  DEFAULT_URL,
  HTTP_METHODS,
  PROVENANCE_PATH,
  ROOT,
  SLICE_PATH,
  TAGS,
  collectRefs,
  resolvePointer,
  sha256,
} from './shared.mjs';
import { relative, resolve } from 'node:path';

function parseArgs(argv) {
  const args = { source: null, updateProvenance: false };
  for (let i = 0; i < argv.length; i += 1) {
    if (argv[i] === '--source') args.source = argv[++i];
    else if (argv[i] === '--update-provenance') args.updateProvenance = true;
    else throw new Error(`Argumento desconhecido: ${argv[i]}`);
  }
  return args;
}

function selectPaths(source) {
  const paths = {};
  for (const [path, pathItem] of Object.entries(source.paths ?? {})) {
    const kept = {};
    for (const [method, operation] of Object.entries(pathItem ?? {})) {
      if (!HTTP_METHODS.includes(method)) continue;
      if (operation?.tags?.some((tag) => TAGS.includes(tag))) kept[method] = operation;
    }
    if (Object.keys(kept).length > 0) {
      for (const [key, value] of Object.entries(pathItem)) {
        if (!HTTP_METHODS.includes(key)) kept[key] = value;
      }
      paths[path] = kept;
    }
  }
  return paths;
}

function transitiveRefs(document, source) {
  const found = new Set();
  collectRefs(document, found);
  for (const requirement of source.security ?? []) {
    for (const scheme of Object.keys(requirement)) found.add(`#/components/securitySchemes/${scheme}`);
  }
  const pending = [...found];
  while (pending.length > 0) {
    const nested = new Set();
    collectRefs(resolvePointer(source, pending.pop()), nested);
    for (const ref of nested) {
      if (!found.has(ref)) {
        found.add(ref);
        pending.push(ref);
      }
    }
  }
  return found;
}

function buildSlice(source) {
  const paths = selectPaths(source);
  const refs = transitiveRefs(paths, source);
  const components = {};
  for (const [group, entries] of Object.entries(source.components ?? {})) {
    const kept = {};
    for (const [name, value] of Object.entries(entries ?? {})) {
      if (refs.has(`#/components/${group}/${name}`)) kept[name] = value;
    }
    if (Object.keys(kept).length > 0) components[group] = kept;
  }
  const slice = { openapi: source.openapi, info: source.info, servers: source.servers };
  if (source.security !== undefined) slice.security = source.security;
  const tags = (source.tags ?? []).filter((tag) => TAGS.includes(tag.name));
  if (tags.length > 0) slice.tags = tags;
  slice.paths = paths;
  slice.components = components;
  const all = new Set();
  collectRefs(slice, all);
  for (const ref of all) resolvePointer(slice, ref);
  return slice;
}

async function main() {
  const args = parseArgs(process.argv.slice(2));
  let provenance = null;
  try {
    provenance = JSON.parse(await readFile(PROVENANCE_PATH, 'utf8'));
  } catch (error) {
    if (error.code !== 'ENOENT') throw error;
  }

  const url = provenance?.source?.url ?? DEFAULT_URL;
  let buffer;
  if (args.source) {
    buffer = await readFile(resolve(args.source));
  } else {
    const response = await fetch(url);
    if (!response.ok) throw new Error(`Falha ao baixar ${url}: HTTP ${response.status}`);
    buffer = Buffer.from(await response.arrayBuffer());
  }

  const sourceHash = sha256(buffer);
  if (provenance?.source?.sha256 && provenance.source.sha256 !== sourceHash && !args.updateProvenance) {
    throw new Error(
      `O snapshot de origem mudou.\n  registrado: ${provenance.source.sha256}\n  recebido:   ${sourceHash}\n` +
        'Revise as diferenças e repita com --update-provenance.',
    );
  }

  const slice = buildSlice(JSON.parse(buffer.toString('utf8')));
  const serialized = `${JSON.stringify(slice, null, 2)}\n`;
  await writeFile(SLICE_PATH, serialized, 'utf8');

  const operations = Object.values(slice.paths).reduce(
    (total, item) => total + Object.keys(item).filter((key) => HTTP_METHODS.includes(key)).length,
    0,
  );
  const components = Object.values(slice.components).reduce((total, group) => total + Object.keys(group).length, 0);
  const next = {
    source: { url, sha256: sourceHash, bytes: buffer.length, fetchedAt: new Date().toISOString() },
    slice: {
      path: relative(ROOT, SLICE_PATH).split('\\').join('/'),
      tags: TAGS,
      sha256: sha256(Buffer.from(serialized, 'utf8')),
      bytes: Buffer.byteLength(serialized, 'utf8'),
      paths: Object.keys(slice.paths).length,
      operations,
      components,
    },
    generator: 'scripts/extract-openapi.mjs',
  };
  await writeFile(PROVENANCE_PATH, `${JSON.stringify(next, null, 2)}\n`, 'utf8');
  console.log(`Recorte: ${next.slice.paths} caminhos, ${operations} operações, ${components} componentes`);
}

main().catch((error) => {
  console.error(`Erro: ${error.message}`);
  process.exitCode = 1;
});
