#!/usr/bin/env node
// Confere o recorte fixado: procedência, as oito operações esperadas,
// referências resolvíveis e segurança preservada.
//
// Uso:
//   node scripts/verify-slice.mjs
//   node scripts/verify-slice.mjs --source spec.json   # confere também o hash da origem

import { readFile } from 'node:fs/promises';
import { resolve } from 'node:path';
import {
  EXPECTED_OPERATIONS,
  HTTP_METHODS,
  PROVENANCE_PATH,
  SLICE_PATH,
  TAGS,
  collectRefs,
  resolvePointer,
  sha256,
} from './shared.mjs';

const failures = [];
const check = (label, ok, detail = '') => {
  if (ok) console.log(`OK    ${label}`);
  else failures.push(`FALHA ${label}${detail ? ` — ${detail}` : ''}`);
};

const sourceArgIndex = process.argv.indexOf('--source');
const sliceBuffer = await readFile(SLICE_PATH);
const slice = JSON.parse(sliceBuffer.toString('utf8'));
const provenance = JSON.parse(await readFile(PROVENANCE_PATH, 'utf8'));

check('hash do recorte confere com a procedência', sha256(sliceBuffer) === provenance.slice.sha256);

if (sourceArgIndex >= 0) {
  const source = await readFile(resolve(process.argv[sourceArgIndex + 1]));
  check('hash da origem confere com a procedência', sha256(source) === provenance.source.sha256);
}

const operations = [];
for (const [path, item] of Object.entries(slice.paths)) {
  for (const [method, operation] of Object.entries(item)) {
    if (!HTTP_METHODS.includes(method)) continue;
    operations.push(`${method.toUpperCase()} ${path}`);
    check(`${method.toUpperCase()} ${path} pertence às tags`, operation.tags.some((tag) => TAGS.includes(tag)));
  }
}
check(
  'as oito operações esperadas, e só elas',
  JSON.stringify([...operations].sort()) === JSON.stringify([...EXPECTED_OPERATIONS].sort()),
  operations.join(', '),
);

const refs = new Set();
collectRefs(slice, refs);
let quebradas = 0;
for (const ref of refs) {
  try {
    resolvePointer(slice, ref);
  } catch {
    quebradas += 1;
  }
}
check(`${refs.size} referências resolvem dentro do recorte`, quebradas === 0, `${quebradas} quebradas`);
check('segurança OAuth2 preservada', Boolean(slice.components?.securitySchemes?.OAuth2));

if (failures.length > 0) {
  console.error(failures.join('\n'));
  process.exitCode = 1;
} else {
  console.log('Recorte verificado.');
}
