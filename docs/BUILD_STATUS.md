# Build Status

| | |
|---|---|
| Last updated | 2026-12-03 (Phase 1) |
| Android project | **Created**: Gradle, 9 modules (`:app`, `:core:model`, `:core:data`, `:core:designsystem`, `:feature:home`, `:feature:studio`, `:feature:browser`, `:feature:library`, `:feature:settings`) |
| App builds | **Yes.** `./gradlew :app:assembleDebug` succeeds, with no compiler warnings. |
| APK | `app/build/outputs/apk/debug/app-debug.apk`: 37,771,926 bytes, version 0.1.0-phase1 (1), signed with this session's debug key (APK Signature Scheme v2, verified with `apksigner`). It is a build output and is not committed. |
| Tests | **77 / 77 pass** (JVM and Robolectric). Phase 0 extension inspector: 27 / 27. |
| Device tests | **None.** No phone was connected, and this container has no hardware virtualisation (no KVM), so no emulator either. The APK has **not** been installed or launched anywhere yet. |
| Provider or browser connections verified | **None.** Phase 1 makes only two real checks: whether the device is online and whether Lemur Browser is installed. Both are covered by Robolectric tests only. Google Flow, the extension, ElevenLabs and the AI provider are untouched. |

## 1. Phase 1 — what was built and tested

| Area | Tests | What they cover |
|---|---|---|
| `:core:model` | 11 | Status rules: nothing is reported Connected or Ready without a real check; Production ready only when all six checks are positive, which cannot happen in Phase 1; offline handling; the seven browser indicators |
| `:core:designsystem` | 7 | `ContrastTest`: WCAG contrast of every glass tone over the brightest backdrop, with blur on and off (see `DESIGN_SYSTEM.md`) |
| `:core:data` | 18 | Package-manager check for Lemur (Robolectric `ShadowPackageManager`), connectivity callbacks, storage measurement and cache clearing (symlinks are not followed), DataStore appearance settings, the status repository's timing and refresh |
| `:feature:home`, `:feature:library`, `:feature:browser` | 3 + 5 + 4 | View models: honest statuses, offline state and greeting on Home; library search and filters; opening Flow in Lemur, and the messages when that is not possible |
| `:app` | 29 | 15 behaviour tests driving the real app with touch input (navigation, back, sheets, dialogs, saved settings, cache clearing, browser launch results, offline banner, honesty checks), 13 screenshot tests (32 images, every screen and sheet), 1 launch test of `MainActivity` |

```sh
./gradlew :core:model:test :core:designsystem:testDebugUnitTest :core:data:testDebugUnitTest \
    :feature:home:testDebugUnitTest :feature:library:testDebugUnitTest \
    :feature:browser:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Screenshots are written to `app/build/outputs/roborazzi/`. They were reviewed by eye. They are not compared against stored images yet.

**What the tests cannot show.**

- Robolectric approximates rendering. Glass blur, animation smoothness and frame rate must be checked on the phone.
- Lemur detection was tested with a simulated package manager, not the real Lemur app.
- Opening Google Flow was tested by recording the intents the app sends, not by opening a browser.

## 2. Toolchain

| Component | Version | Note |
|---|---|---|
| Gradle (wrapper) | 9.9.3 | The wrapper JAR matches Gradle's published SHA-256, and `distributionSha256Sum` pins the download |
| Android Gradle Plugin | 9.5.3 | Compiles Kotlin itself, so modules do not apply `kotlin-android` |
| Kotlin | 2.5.0 | With the Compose compiler plugin |
| Compose BOM | 2026.12.00 | Material3 1.5.0 underneath the Go-Flow components |
| Haze | 2.2.0 | Glass blur (Apache 2.0) |
| AndroidX | core-ktx 1.19.1, activity-compose 1.13.0, lifecycle 2.11.1, DataStore 1.3.0 | — |
| Coroutines | 1.11.0 | — |
| Tests | JUnit 4.13.2, Robolectric 4.18.1, Roborazzi 1.81.0, androidx.test core 1.7.0 | — |
| SDK levels | compileSdk 37.2 (API 37, minor level 2), targetSdk 36, minSdk 29 | Compose BOM 2026.12.00 and Haze 2.2.0 require compileSdk 37.2. Android 17's behaviour changes are not opted into until they can be tested on a device. Blur needs API 31+; older phones use the tinted fallback. |
| Build tools | 37.0.0 | `aapt2`, `apksigner` |
| JDK | OpenJDK 21 | Bytecode targets Java 17 |

## 3. Environment of this session

This is an ephemeral cloud container, **not** the target phone.

| Item | State |
|---|---|
| OS / CPU / RAM | Ubuntu 24.04, x86_64, 4 vCPU, 15 GiB; no KVM |
| Android SDK | Installed for this session in `/opt/android-sdk`: platforms 36, 37.0 and 37.2, build-tools 36.0.0 and 37.0.0, platform-tools. It disappears with the container. |
| Network | Maven Central answered **HTTP 429 (rate limited)** for some artifacts. See below. |

**Maven Central workaround (session-local, not committed).** A Gradle init script in `~/.gradle/init.d/` added Google's official Maven Central mirror (`https://maven-central.storage-download.googleapis.com/maven2/`) ahead of `mavenCentral()`. It also pointed Robolectric's runtime download at the same mirror (`robolectric.dependency.repo.url`). The project's own repository settings are unchanged. Builds elsewhere (GitHub Actions, Termux) normally need no workaround.

## 4. Ways to build the APK yourself

The user develops on an Android phone with Termux and has no desktop.

| Path | How | Status |
|---|---|---|
| **GitHub Actions (recommended)** | A workflow installs the SDK, runs the tests and `./gradlew assembleDebug`, and uploads the APK for download on the phone | Not set up yet. A release keystore must be a CI secret, never committed. **Seller code must never enter CI or public artifacts.** |
| Termux on the phone | `openjdk-21`, the Android command-line tools and a native `aapt2` (`android.aapt2FromMavenOverride`) | Not tried. A 9-module Compose build is heavy for 6 GB RAM. |
| A cloud session like this one | Install the SDK, then run the commands in §1 | Worked in Phase 1 |

**Debug signing.** Every debug build is signed with the debug key of the machine that built it. An APK from a different machine cannot update the installed app: uninstall first. A fixed signing key arrives with the CI workflow.

## 5. Known issues and gaps

- Nothing has run on a physical device or emulator yet. Glass blur, performance, TalkBack and the Lemur launch need checking on the phone.
- The debug APK is large (37.8 MB) because it is not minified. A release build with R8 will be much smaller.
- Screenshot tests record images but do not yet fail on visual changes.
- There is no CI workflow yet.

## 6. Phase 0 checks (still valid)

| Item | Command | Result |
|---|---|---|
| Extension inspector unit tests | `python3 -I tools/extension_inspector/test_inspect_extension.py -v` | `Ran 27 tests … OK` |
| Inspection of the supplied ZIP | `python3 -I tools/extension_inspector/inspect_extension.py input/flow-extension.zip --out work/… --json … --markdown …` | `ACCEPTED: 47 entries … errors=0 warnings=0 extracted=True` |
| Provenance: rebuild `dist/` from the included sources | `node tools/extension_inspector/verify_dist_rebuild.mjs <package> <out>` (esbuild 0.28.2) | `IDENTICAL` × 3 |

```sh
sha256sum input/flow-extension.zip     # expect 0605cc9f…f08c (see input/README.md)
python3 -I tools/extension_inspector/test_inspect_extension.py -v
python3 -I tools/extension_inspector/inspect_extension.py input/flow-extension.zip \
    --out work/extension-inspection/extracted \
    --json work/extension-inspection/report.json \
    --markdown work/extension-inspection/report.md
```

The extracted files and generated reports stay outside the repository.
