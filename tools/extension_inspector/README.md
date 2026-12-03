# Extension inspector

These tools check a browser-extension ZIP **without running any of its code**. They were built in Phase 0 to inspect the seller-supplied Google Flow extension.

| File | Purpose |
|---|---|
| `inspect_extension.py` | Validates the archive, extracts it safely, parses the manifest, and scans the sources. Writes JSON and Markdown reports. |
| `test_inspect_extension.py` | 27 unit tests, all building synthetic archives (traversal, links, zip bombs, encryption and so on) |
| `verify_dist_rebuild.mjs` | Optional provenance check: rebuilds `dist/*.js` from the package's own sources with esbuild and compares the bytes |

## Requirements

- Python 3, standard library only. Tested with 3.13. In Termux: `pkg install python` (not yet tried on the device).
- For `verify_dist_rebuild.mjs` only: Node.js and esbuild 0.28.2, installed into a separate tool directory.

## Usage

Run from the repository root, never from inside the extraction directory:

```sh
python3 -I tools/extension_inspector/inspect_extension.py input/flow-extension.zip \
    --out work/extension-inspection/extracted \
    --json work/extension-inspection/report.json \
    --markdown work/extension-inspection/report.md
```

- `--out` must be a new or empty directory. Keep it under `work/`, which git ignores.
- `--validate-only` checks the archive and writes nothing to `--out`.
- Exit status:
  - `0`: archive accepted
  - `2`: archive rejected, nothing extracted
  - `1`: usage or I/O error
- `-I` (isolated mode) stops Python from importing modules from the current directory.

Tests:

```sh
python3 -I tools/extension_inspector/test_inspect_extension.py -v
```

Provenance check (optional):

```sh
TOOLDIR="$(mktemp -d)"; npm install --prefix "$TOOLDIR" esbuild@0.28.2
ESBUILD_MODULE="$TOOLDIR/node_modules/esbuild" node tools/extension_inspector/verify_dist_rebuild.mjs \
    work/extension-inspection/extracted/flow-batch-studio work/extension-inspection/rebuild
```

The default jobs and build options match Flow Batch Studio 0.3.1. Use `--job src:distName` for other layouts.

## What the inspector checks

**Before writing anything** (stage 1), it rejects the archive on any of these:

- path traversal (`..`), absolute paths, drive letters, backslashes, control characters
- names that are too long or too deep
- symlinks, devices and FIFOs; encrypted entries
- compression other than stored or deflate
- overlapping entries (non-recursive zip bombs); local/central header name mismatches; truncated entries
- per-file or total size limits; compression ratio above 100:1 for files over 1 MiB
- duplicate names; file/directory conflicts
- CRX headers and non-ZIP input

It warns on case collisions, nested archives, native or WebAssembly binaries (by extension), and non-text files whose first bytes look like an executable, WebAssembly or an archive.

**Extraction** (stage 2):

- regular files only, into `--out`
- `O_EXCL` and `O_NOFOLLOW` writes, parent directories checked for links
- the execute bit is stripped
- sizes are enforced while streaming; size and SHA-256 are verified
- files already written are removed on failure

**Analysis** (stages 3–4):

- The manifest is parsed (`//` and `/* */` comments are tolerated, `__MSG_*__` names are resolved). The tool works out which files the browser actually loads, by following HTML `<script>` and `<link>` tags, ES imports and `importScripts`.
- A regex scan of the sources covers:
  - `chrome.*` and `browser.*` API use, including simple aliases
  - URLs and hosts
  - network primitives
  - risky patterns: `eval`, `Function`, cookies, token vocabulary, network monkey-patching, obfuscation
  - secret-like strings, which are **always redacted** in the reports

## Limitations

- The scan is regex-based and static. Heavily obfuscated or dynamically built API calls can be missed. It is not a malware scanner.
- It reports what the code *references*, not what it does at runtime. Compatibility claims still need device tests.
- CRX files must have their header removed first (it reports `CRX_NOT_ZIP`).
