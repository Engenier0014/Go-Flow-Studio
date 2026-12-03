#!/usr/bin/env node
// Go-Flow Studio — provenance check for an extracted extension package.
//
// Rebuilds the package's bundled files (dist/*.js) from the readable sources shipped in the
// same package and compares them byte-for-byte with the shipped bundles. If they are
// identical, reviewing the readable sources is equivalent to reviewing what the browser runs.
//
// Safety:
//   - esbuild only parses and concatenates JavaScript; nothing from the package is executed.
//   - The package's own build scripts (e.g. build.sh) are NOT run.
//   - Output goes to <outDir>, which must be outside the package and new or empty.
//
// Usage (from the repository root, never from inside the extracted package):
//   npm install --prefix "$TOOLDIR" esbuild@0.28.2
//   ESBUILD_MODULE="$TOOLDIR/node_modules/esbuild" \
//     node tools/extension_inspector/verify_dist_rebuild.mjs <packageRoot> <outDir> [--job src:dist ...]
//
// The default jobs and build options reproduce Flow Batch Studio 0.3.1 (bundle, IIFE,
// target chrome100, paths relative to the package root). Exit status: 0 = all identical,
// 3 = at least one bundle differs or is missing, 1 = usage or build error.

import { createHash } from 'node:crypto';
import { existsSync, mkdirSync, readdirSync, readFileSync, realpathSync, statSync } from 'node:fs';
import { createRequire } from 'node:module';
import path from 'node:path';

const DEFAULT_JOBS = [
  ['content/entry.js', 'flow-content.js'],
  ['content/main-world.js', 'main-world.js'],
  ['background/service-worker.js', 'service-worker.js'],
];

function usage(message) {
  if (message) console.error(`error: ${message}`);
  console.error('usage: verify_dist_rebuild.mjs <packageRoot> <outDir> [--job src:distName ...]');
  process.exit(1);
}

const args = process.argv.slice(2);
const positional = [];
const jobs = [];
for (let i = 0; i < args.length; i++) {
  if (args[i] === '--job') {
    const spec = args[++i] || '';
    const [src, out] = spec.split(':');
    if (!src || !out || out.includes('/') || out.includes('\\')) usage(`bad --job "${spec}"`);
    jobs.push([src, out]);
  } else {
    positional.push(args[i]);
  }
}
if (positional.length !== 2) usage();

const root = realpathSync(path.resolve(positional[0]));
const outDir = path.resolve(positional[1]);
if (!existsSync(path.join(root, 'manifest.json'))) usage('packageRoot must contain manifest.json');
const inside = (child, parent) => {
  const rel = path.relative(parent, child);
  return rel === '' || (!rel.startsWith('..') && !path.isAbsolute(rel));
};
if (inside(outDir, root)) usage('outDir must be outside the package');
if (inside(process.cwd(), root)) usage('run this from outside the package directory');
if (existsSync(outDir)) {
  if (!statSync(outDir).isDirectory() || readdirSync(outDir).length) usage('outDir must be new or empty');
} else {
  mkdirSync(outDir, { recursive: true });
}

const require = createRequire(import.meta.url);
let esbuild;
try {
  esbuild = require(process.env.ESBUILD_MODULE || 'esbuild');
} catch (err) {
  usage(`cannot load esbuild (${err.message}); set ESBUILD_MODULE`);
}

const sha256 = (buf) => createHash('sha256').update(buf).digest('hex');
let allIdentical = true;
console.log(`esbuild ${esbuild.version}`);
for (const [src, out] of jobs.length ? jobs : DEFAULT_JOBS) {
  const entry = path.resolve(root, src);
  if (!inside(entry, root) || !existsSync(entry)) usage(`source not found inside package: ${src}`);
  await esbuild.build({
    absWorkingDir: root, entryPoints: [src], bundle: true, format: 'iife', target: 'chrome100',
    outfile: path.join(outDir, out), logLevel: 'warning', write: true, plugins: [],
  });
  const shippedPath = path.join(root, 'dist', out);
  const rebuilt = readFileSync(path.join(outDir, out));
  if (!existsSync(shippedPath)) {
    allIdentical = false;
    console.log(`MISSING    dist/${out} (rebuilt ${rebuilt.length} B, sha256 ${sha256(rebuilt)})`);
    continue;
  }
  const shipped = readFileSync(shippedPath);
  const same = shipped.equals(rebuilt);
  allIdentical &&= same;
  console.log(`${same ? 'IDENTICAL ' : 'DIFFERENT '} dist/${out}  shipped ${shipped.length} B ${sha256(shipped)}`
    + (same ? '' : `  rebuilt ${rebuilt.length} B ${sha256(rebuilt)}`));
}
process.exit(allIdentical ? 0 : 3);
