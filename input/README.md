# `input/` — third-party extension packages (not committed)

Put the seller-supplied extension ZIP here, named:

```
input/flow-extension.zip
```

Everything in this folder **except this README** is ignored by git (see `.gitignore`).

- The repository is public.
- The extension is third-party, proprietary code.
- Never commit the ZIP, an extracted copy, or an adapted copy of it.

## Package inspected in Phase 0

| | |
|---|---|
| Original file name | `flow-batch-studio-v0.3.1.zip` |
| Extension | Flow Batch Studio 0.3.1 (Manifest V3) |
| Size | 131,339 bytes |
| SHA-256 | `0605cc9fb18cd104438387cf388b3de210cb3fc1457da289501ea3ba36c0f08c` |
| SHA-1 | `0597ecbf969e962d5537b522fe55e474e8f7f933` |
| MD5 | `b1bddbced942f75fb18e0163eb41c167` |

Check a copy before use:

```sh
sha256sum input/flow-extension.zip
```

In Termux, `sha256sum` is part of the default coreutils.

## Rules

1. **Keep the original unchanged.** Store it read-only (`chmod 444`).
2. **New version from the seller?** Keep the old ZIP as `flow-extension-<version>.zip`. Inspect the new one with `tools/extension_inspector/`, and record its checksums in `docs/EXTENSION_COMPATIBILITY_REPORT.md`.
3. **Adapted copies** (for example, for GeckoView) are produced only with the seller's permission. Keep them as separate files, outside git. Record every change: original hash, adapted hash, each change and its reason.
4. **Never extract a ZIP here.** Use the inspector with an output directory under `work/`, which is also ignored.
