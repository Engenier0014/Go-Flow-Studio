# Project Audit — Phase 0

| | |
|---|---|
| Date | 2026-12-03 |
| Branch | `claude/go-flow-studio-audit-ek278f` |
| Scope | Inspect the repository, the toolchain and the supplied inputs before any app code is written |
| Result | The repository was empty. The extension ZIP was found, preserved and inspected statically. **No Android app exists yet, no APK was produced, and nothing has been tested on a device.** |

Related documents:

- [`EXTENSION_COMPATIBILITY_REPORT.md`](EXTENSION_COMPATIBILITY_REPORT.md)
- [`ARCHITECTURE.md`](ARCHITECTURE.md)
- [`BUILD_STATUS.md`](BUILD_STATUS.md)

---

## 1. Repository

| Item | Finding |
|---|---|
| Remote | `github.com/Engenier0014/Go-Flow-Studio` |
| Visibility | **Public** (GitHub API: `private: false`) |
| State before Phase 0 | Empty: no commits, no branches on the remote (`git ls-remote` returned no refs), no files besides `.git` |
| Existing source code, Gradle configuration, Android project | None |
| Existing visual reference assets | **None**, either in the repository or among the supplied files |
| Existing extension ZIP | None in the repository. It was supplied as an upload (see §2). |
| Files deleted or overwritten | None |

**Public-repository consequences** (rules applied from Phase 0 onwards):

- The seller's extension is third-party code. It is **never committed**, whether as the original, an adapted copy or anything extracted from it. `.gitignore` excludes `input/*` (except its README) and the `work/` inspection workspace.
- No secrets, keystores, `local.properties` or `.env` files are committed (`.gitignore`).
- The private project brief (the master prompt) is not committed. Its requirements are summarised in `ARCHITECTURE.md`.
- These documents describe the extension's behaviour with file and line references only. No seller code is reproduced.

Making the repository **private** is recommended before later phases (decision G1). See also the GitHub Actions note in `BUILD_STATUS.md`.

## 2. Supplied inputs

| Input | Status |
|---|---|
| Project brief (master prompt, Markdown, 945 lines) | Read in full. Kept out of the repository. |
| Extension ZIP `flow-batch-studio-v0.3.1.zip` | Copied byte-for-byte to the suggested location `input/flow-extension.zip`, made read-only (`0444`), and confirmed identical with `cmp`. SHA-256 `0605cc9fb18cd104438387cf388b3de210cb3fc1457da289501ea3ba36c0f08c`. Not committed. |
| Visual references for the glass UI | **Missing.** The brief requires the UI to follow them. They are needed before Phase 1 (decision G5). |
| API credentials (LLM provider, ElevenLabs) | None supplied, none needed yet. The brief says not to assume ElevenLabs API access until verified. |

## 3. Target device (from the brief)

| Item | Value |
|---|---|
| OS | Android 14 (API 34) |
| RAM | 6 GB |
| Free storage | about 10–30 GB |
| CPU ABI | ARM64 (arm64-v8a) |
| Development setup | Primarily from the phone, with Termux installed. No desktop, no Android Studio, no dedicated GPU. |

Consequences:

- Keep build and runtime memory low. Ship arm64 only where native libraries are involved.
- Heavy rendering must be optional and movable to a backend.
- APK builds should not depend on a desktop. See `BUILD_STATUS.md` for the options.

## 4. Build environment of this session

This analysis ran in an ephemeral cloud Linux container, not on the phone. It is described in full in `BUILD_STATUS.md`. In short:

- Ubuntu 24.04, x86_64, 4 CPUs, 15 GiB RAM.
- OpenJDK 21.0.13.1 and Gradle 8.14.3.
- **No Android SDK and no Kotlin compiler** on the PATH.
- Python 3.13.18, Node 22.23.5.
- Maven Central, Google Maven and Mozilla Maven were reachable later in the session, after an early period when the network proxy refused them.

## 5. What exists and what is missing

| Area | Exists after Phase 0 | Missing |
|---|---|---|
| Documentation | `docs/PROJECT_AUDIT.md`, `docs/EXTENSION_COMPATIBILITY_REPORT.md`, `docs/ARCHITECTURE.md` (draft), `docs/BUILD_STATUS.md`, `input/README.md` | — |
| Extension inspection | `tools/extension_inspector/` (standard-library Python inspector with 27 passing unit tests); full static report | Device test results. A Kotlin version for in-app ZIP import (Phase 3). |
| Extension package | v0.3.1 preserved, checksummed and inspected | Seller answers (compatibility report §14) |
| Browser strategy | Evidence-based options and device test plans | **Device proof of concept** (Lemur T1–T12, optionally GeckoView G1–G8) |
| Android app | — | Everything: Gradle project, design system, screens (Phase 1 onwards) |
| Design | Palette and component list from the brief | **Visual reference images** |
| AI providers | — | Choice of an OpenAI-compatible LLM provider and its key. ElevenLabs API access (unverified). |
| Backend | — | Optional. Not needed for the basic app. |
| Build pipeline | — | Android SDK or CI workflow (Phase 1) |

## 6. Key findings

1. **The extension is a website automation tool, not a credit or access service.**
   - Flow Batch Studio drives the normal Google Flow web UI in a desktop-Chrome-style browser.
   - It saves results to `Downloads/Flow_Projects/<project>/…`.
   - It has no seller server, licence or credit logic. It does not read cookies or tokens.
   - Generation spends the signed-in Google account's own Flow credits.
   - This contradicts the brief's description of seller-provided credits. It needs clarification from the seller.
2. **No Android route is verified.**
   - The seller's README names the Lemur browser (Chromium-based; loads unpacked extensions) as the Android route, but says it was **not tested** on Lemur or on the real Flow.
   - GeckoView would need a separately adapted copy: three manifest and packaging changes, no code changes, plus Go-Flow support code.
   - Android WebView is unsupported.
   - A remote desktop browser would work but costs money and carries account risk.
3. **Credit-spend defaults are aggressive.** Credit dialogs are auto-confirmed, concurrency is 5, and interrupted scenes are regenerated on resume. These should be changed before any test.
4. **Integration contract.** The extension cannot be called from outside the browser: it has no `externally_connectable` and no native messaging. Go-Flow Studio must therefore integrate through **files**: export prompt lists and references, then import and validate the downloaded results. With an embedded GeckoView, it can also integrate through the engine's delegates.

## 7. Risks

| ID | Risk | Impact | Mitigation |
|---|---|---|---|
| R1 | The extension does not work in any Android browser | No automated generation | Device PoC first. Manual mode (D) is always available. |
| R2 | Google blocks sign-in in the chosen browser (embedded engines especially) | Route unusable | Test sign-in first (T6/G2) |
| R3 | Google's terms on automated access | Account restrictions | User decision. Small batches. Possibly a separate account. |
| R4 | Unexpected credit spend | Cost | Auto-confirm off, concurrency 1, 3-scene tests. Go-Flow pre-run checklist. |
| R5 | Flow UI changes break the automation | Failed or wasted runs | Watch first runs. Keep manual mode. Ask the seller for updates. |
| R6 | Seller code or secrets leak through the public repo | Legal and security | `.gitignore` rules, review before each commit, make the repo private |
| R7 | No Android SDK in the cloud session, and none on a desktop | Cannot build APKs | CI build path (GitHub Actions), or install the SDK in the session or in Termux |
| R8 | APK size and memory with GeckoView (about +89 MiB arm64) | Slow phone builds, memory pressure | Optional module or flavour, only if Option A is chosen |
| R9 | Seller does not permit adaptation or bundling | Option A blocked | Ask first (Q4) |
| R10 | Trust in the external browser (closed source, Chromium version unverified) | Account security | Verify the version (T1), official Play install, keep it updated |

## 8. Decisions needed from you

| Gate | Decision | Needed before |
|---|---|---|
| G1 | Keep the repository public, or make it private? | Phase 1 (recommended now) |
| G2 | Seller clarifications: what is sold besides the ZIP, the supported Android browser, the version history, and whether adaptation or signing is allowed (report §14, Q1–Q4) | Phase 3 |
| G3 | Accept the terms and credit risk of automating Flow, and choose which Google account to use | Any test run |
| G4 | Run the Lemur device tests T1–T12 yourself, or skip straight to a GeckoView PoC in Phase 3 | Phase 3 |
| G5 | Upload the visual reference images (for example into `design/references/`), and say whether they may be committed to the public repo | Phase 1 |
| G6 | LLM provider (OpenAI-compatible) and ElevenLabs API access | Phases 5 and 7 |

## 9. Next steps

1. **Phase 1, design system and UI foundation.** It can start as soon as the visual references arrive (G5). It does not depend on the browser decision. It begins by creating the Gradle project and a working APK build path.
2. **In parallel (user):** run the Lemur tests T1–T12 on the phone with a 3-scene budget and report the results.
3. **Phase 3:** choose the generation backend from the device results, build the proof of concept, and port the ZIP validation rules to Kotlin for in-app import.
