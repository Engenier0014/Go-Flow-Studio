# Build Status

| | |
|---|---|
| Last updated | 2026-12-03 (Phase 0) |
| Android project (Gradle) | **Not created yet** (Phase 1) |
| App builds | **N/A**: there is no app code yet |
| APK | **None produced** |
| Tests | Extension inspector: **27/27 pass**. Dist-rebuild provenance check: **3/3 bundles identical**. |
| Device tests | **None**. No Android device was available to this session. |
| Provider or browser connections verified | **None**: Google Flow, extension, browser, ElevenLabs and LLM were all untested. |

## 1. What was built and tested in Phase 0

| Item | Command | Result |
|---|---|---|
| Inspector unit tests (traversal, absolute/drive/backslash paths, symlink, FIFO, zip bomb, encryption, duplicates, overlapping entries, path conflict, CRX, non-ZIP, case collision, validate-only, safe extraction, exec-bit stripping, refusal cases, manifest parsing, API/host scan, secret redaction, remote-code detection) | `python3 -I tools/extension_inspector/test_inspect_extension.py -v` | `Ran 27 tests … OK` (also with `-W error::UserWarning`) |
| Inspection of the supplied ZIP | `python3 -I tools/extension_inspector/inspect_extension.py input/flow-extension.zip --out work/… --json … --markdown …` | `ACCEPTED: 47 entries … errors=0 warnings=0 extracted=True` |
| Provenance: rebuild `dist/` from the included sources | `node tools/extension_inspector/verify_dist_rebuild.mjs <package> <out>` (esbuild 0.28.2) | `IDENTICAL` × 3; refusal cases checked (non-empty or inside-package output, cwd inside the package, a source escaping the package) |

The extracted files and generated reports were kept in a scratch directory outside the repository. They are not committed.

## 2. Environment of this session

This is an ephemeral cloud container. It is **not** the target phone.

| Tool | Version / state |
|---|---|
| OS | Ubuntu 24.04.5 LTS, x86_64, kernel 6.18 |
| CPU / RAM / disk | 4 vCPU / 15 GiB / about 60 GB free |
| JDK | OpenJDK 21.0.13.1 (`/usr/lib/jvm/java-21-openjdk-amd64`) |
| Gradle | 8.14.3 (embedded Kotlin 2.0.21 for build scripts) |
| Kotlin compiler (`kotlinc`) | not installed (Gradle's Kotlin plugin would supply one) |
| Android SDK, `sdkmanager`, `adb`, `aapt2` | **not installed**; `ANDROID_HOME` unset |
| Python | 3.13.18 |
| Node / npm | 22.23.5 / 10.9.9 |
| git / GitHub CLI | 2.43.0 / 2.89.0 |

**Network.**

- Outbound HTTPS goes through the session's policy proxy.
- Early in the session, connections to Maven Central, Google Maven (`dl.google.com`) and Mozilla Maven were **refused by the proxy (HTTP 403)**.
- Later in the same session the same hosts answered normally (200 or 30x), as did `services.gradle.org` and `plugins.gradle.org`. The cause (a policy update or a transient fault) was not determined.
- Future sessions should re-check before relying on these hosts.

## 3. Dependency versions found (lookup only)

These values were read from the official repositories' metadata on 2026-12-03. Nothing was downloaded into a build, and compatibility between them has not been tested.

| Component | Latest found | Note |
|---|---|---|
| Android Gradle Plugin | 9.5.3 (stable) | 9.6.0-alpha08 preview also listed |
| Gradle | 9.9.3 | — |
| Kotlin | 2.5.0 | — |
| Compose BOM | 2026.12.00 | — |
| Room | 2.8.5 | — |
| WorkManager | 2.12.0 | — |
| DataStore | 1.3.0 | — |
| Media3 | 1.12.0-rc01 | pre-release; latest stable not checked |
| GeckoView (release) | 161.0.20261130185826 | `geckoview-arm64-v8a` AAR 93,448,531 B (about 89 MiB); universal AAR 249,726,578 B |

## 4. Ways to build an APK later

The user develops from an Android phone with Termux and has no desktop.

| Path | How | Pros | Cons / status |
|---|---|---|---|
| **GitHub Actions (recommended)** | A workflow installs the SDK, runs `./gradlew assembleDebug` and the tests, and uploads the APK as an artifact to download on the phone | No load on the phone; reproducible | Debug signing needs care. A release keystore must be a CI secret, never committed. Private repositories have a monthly free-minutes quota (check GitHub's current limits). **Seller code must never enter CI or public artifacts.** |
| Termux on the phone | Install `openjdk-21`, the Android command-line tools and the native `aapt2`; set `android.aapt2FromMavenOverride` | Offline, local | Slow and memory-hungry with 6 GB RAM. **Not verified.** |
| This cloud container | Install the Android command-line tools each session (or via an environment setup script) | Fast machine | Ephemeral, so the SDK must be re-installed or scripted. Network access must be confirmed first. |

A local build that bundles an adapted extension copy (GeckoView route only, if the seller permits it) must happen **outside** public CI. The adapted copy stays in ignored local paths.

## 5. Reproducing the Phase 0 checks

```sh
cd Go-Flow-Studio                      # repository root; the ZIP is in input/ (not committed)
sha256sum input/flow-extension.zip     # expect 0605cc9f…f08c (see input/README.md)

python3 -I tools/extension_inspector/test_inspect_extension.py -v

python3 -I tools/extension_inspector/inspect_extension.py input/flow-extension.zip \
    --out work/extension-inspection/extracted \
    --json work/extension-inspection/report.json \
    --markdown work/extension-inspection/report.md

# Optional provenance check (needs Node; installs esbuild into a separate tool directory)
TOOLDIR="$(mktemp -d)"; npm install --prefix "$TOOLDIR" esbuild@0.28.2
ESBUILD_MODULE="$TOOLDIR/node_modules/esbuild" node tools/extension_inspector/verify_dist_rebuild.mjs \
    work/extension-inspection/extracted/flow-batch-studio work/extension-inspection/rebuild
```

## 6. Known issues and gaps

- There is no Android build toolchain in this session, and no Android project.
- The inspector has not been run inside Termux yet. It uses only the Python standard library, so it is expected to work.
- The dependency versions above are lookups, not a tested combination.
- Nothing has been verified on a device: the Lemur and GeckoView test plans are in the compatibility report, §13.
