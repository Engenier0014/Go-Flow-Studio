# Go-Flow Studio — Architecture (draft)

| | |
|---|---|
| Status | **Phase 1 is implemented**: app shell, design system and the five main screens (§5.1). Everything else here is still a proposal. |
| Open | The **generation backend** (browser plus extension route) is decided only after the device proof of concept (Phase 3). See the [compatibility report](EXTENSION_COMPATIBILITY_REPORT.md). |
| Rule | A component is shown as connected, ready or running **only after a real check succeeded**. Nothing is reported finished until it works and has been tested. |

## 1. Constraints that shape the design

1. **Device.** Android 14, 6 GB RAM, ARM64, 10–30 GB free. Development happens from the phone (Termux), with no desktop. Keep memory, APK size and build cost low. Heavy work must be optional and movable to a backend.
2. **Roles.** The seller's extension is the image and video **generation engine**, used unmodified wherever possible. Go-Flow Studio is the **production manager**: planning, scenes, assets, approvals, editing, rendering, QC and delivery.
3. **Phase 0 facts about the extension.**
   - It runs only inside a browser with a Chrome-style extension runtime.
   - It cannot be called from outside that browser: no `externally_connectable`, no native messaging.
   - It writes results with a predictable naming scheme.
   - So the integration contract is **files**, plus engine delegates if GeckoView is embedded.
4. **No mandatory paid services.** The UI and local project management must work with no backend and no subscription.
5. **Honesty.** No fake progress or connection states, and no demo data outside a clearly marked demo mode. Errors are shown with actionable explanations.
6. **Security.**
   - Go-Flow never asks for or handles Google passwords, OTPs, cookies or tokens.
   - API keys for the LLM provider and ElevenLabs are stored encrypted on the device.
   - Imported archives and media are validated before use.

## 2. System context

```mermaid
flowchart LR
    U([User]) --> APP["Go-Flow Studio<br/>Android app"]
    APP -->|"exports prompt lists,<br/>reference images"| SH[("Shared storage<br/>Download/…")]
    BR["Browser with extension runtime<br/>(external Lemur, embedded GeckoView,<br/>or remote Chromium)"] -->|"extension saves<br/>Flow_Projects/…"| SH
    SH -->|"imports + validates"| APP
    BR <-->|"normal website use,<br/>sign-in by the user"| FLOW["Google Flow website"]
    APP -->|"API key (Keystore-encrypted)"| LLM["OpenAI-compatible LLM"]
    APP -->|"API key (Keystore-encrypted)"| EL["ElevenLabs API"]
    APP -.->|optional| BE["Optional backend<br/>(FastAPI, queue, render workers)"]
```

With an embedded GeckoView, the shared-storage hop is replaced by the engine's download delegate. The app receives each file and its relative name directly.

## 3. Generation backends (pluggable)

```kotlin
interface GenerationBackend {
    val id: BackendId                                   // EXTERNAL_BROWSER, EMBEDDED_GECKO, MANUAL, REMOTE_BROWSER
    suspend fun capabilities(): BackendCapabilities     // what this backend can automate and verify
    suspend fun status(): List<ComponentStatus>         // verified states only; others = NOT_VERIFIABLE
    suspend fun prepare(batch: GenerationBatch): PreparedBatch   // export prompts/refs, record mapping
    fun results(batch: PreparedBatch): Flow<ImportEvent>         // detected → validated → matched files
}
```

| Backend | When | Notes |
|---|---|---|
| `ExternalBrowserBackend` | If the Lemur tests T1–T12 pass | Unmodified extension. File exchange only. Go-Flow opens Flow in the browser and imports from `Download/Flow_Projects/`. |
| `EmbeddedGeckoBackend` | If the GeckoView PoC G1–G8 passes and the seller allows it | Separate optional module or build flavour (about +89 MiB). Adapted copy M1–M3, never committed. Go-Flow implements the tab, action, download and permission-prompt delegates. |
| `ManualBackend` | Always available | The user generates in the official Flow app or any browser, then imports files through a guided scene-mapping step. |
| `RemoteBrowserBackend` | Only with evidence plus explicit approval of costs | Not designed in detail. It needs a server and a file-sync service. |

### 3.1 Status model (Home and Browser screens)

States (`StatusKind` in `:core:model`): `Connected`, `Ready`, `Not configured`, `Offline`, `Needs attention`, `Running`, `Generating`, `Downloading`, plus four that keep the UI honest: `Checking…`, **`Not verified`** (Go-Flow cannot confirm it from where it runs), `Not ready` (a combined state whose conditions are not all verified) and `Planned` (not built yet). The screens show when the last check ran.

Phase 1 implements this table for the external-browser column only (`StatusRules`): "Browser online" comes from the network state and a package query for Lemur; the four extension and sign-in rows stay `Not verified`; Production ready stays `Not ready`.

| Indicator | External browser | Embedded GeckoView |
|---|---|---|
| Browser online | Browser app installed (package query) | Engine initialised |
| Flow website loaded | Not verifiable | Navigation and progress events |
| User signed in | Not verifiable | Inferred from navigation (Google sign-in page or Flow page). Never from cookies. |
| Extension installed / enabled | Not verifiable | Extension controller list and metadata |
| Extension running | Inferred from new matching files | Inferred from extension downloads |
| Production ready | Only after a **test generation's file was imported and validated** in the current session | All of the above verified |

## 4. File-exchange contract (proposed, from the extension's observed behaviour)

**Export (Go-Flow → extension dashboard)**

- **Project name.** Go-Flow proposes a project name such as `GFS_7K2Q_Little_Moon`. It already satisfies the extension's folder sanitizer (trim, spaces → `_`, only `[A-Za-z0-9_-]`, ≤ 60 characters), so the folder the extension writes is known in advance. The name is stored with the Go-Flow project.
- **Prompt lists.** `images.txt` and `videos.txt` use the `[Scene N]` format. Go-Flow assigns `N = 1…n` at export time and stores an **export record**: `N → sceneId`, plus a prompt hash and the export time.
- **Reference images.** These are written to a shared folder for the user to attach in the extension's dashboard.
- **Pre-run checklist.** Go-Flow shows: auto-confirm credits off, concurrency, scene count and an estimated credit use (labelled as an estimate).

**Import (extension → Go-Flow)**

- **Location.** `Download/Flow_Projects/<project>/Generated_Images/` and `Generated_Videos/`. Access is through a persisted Storage Access Framework grant on `Download/Flow_Projects`. Android 11+ forbids granting only the `Download` root itself; whether this sub-folder can be granted is to be verified on the device. Media-store queries are the fallback.
- **Names.** Files must match `^(Scene|Clip)_(\d{3,})(?:\s?\((\d+)\))?\.(png|jpg|webp|mp4|webm|mov)$`.
- **Matching.**
  - The project comes from the folder.
  - The kind (image or video) comes from the sub-folder and prefix.
  - The scene comes from the number, through the export record.
  - The file time must be after the export time.
  - **Never by download order.** A `(n)` suffix means a re-run: the file becomes a *new version candidate* for review and never silently replaces an approved asset.
- **Validation.**
  1. The size must be stable across two scans.
  2. Check magic bytes.
  3. Decode the image bounds, or read the video's duration, resolution and codec with `MediaExtractor`.
  4. Compute the SHA-256.
  5. Copy into app-private, content-addressed storage. The file in `Download/` is left untouched.
- **Result.** The scene asset becomes "generated — awaiting approval". Generation is reported as successful **only after** a valid file has been imported.

## 5. Modules

Modules are created **when their phase starts**. No empty placeholder modules.

### 5.1 Implemented in Phase 1

| Module | Contents |
|---|---|
| `:app` | `MainActivity` (edge-to-edge), `GoFlowApplication`, `AppContainer` (manual dependency injection), navigation between the five destinations with saved state, back handling, the component gallery route |
| `:core:model` | Plain Kotlin/JVM: `StatusKind`, `ProductionComponent`, `BrowserIndicator`, `StatusRules` (the honesty rules), appearance settings, storage figures |
| `:core:data` | `SystemStatusRepository` (connectivity callbacks plus a package query for Lemur, re-checked on resume), `AppearanceRepository` (DataStore), `StorageRepository` (app data and cache sizes, cache clearing), `ExternalLauncher` (opens Flow in Lemur or the Play Store and reports what really happened) |
| `:core:designsystem` | Tokens, glass rendering with fallback, 15+ glass components, icons, brand mark (see `DESIGN_SYSTEM.md`) |
| `:feature:home` | Hero, Create New Video (explains Phase 2), production status with details, recent projects (empty state), notifications and account sheets |
| `:feature:studio` | The production pipeline with the phase that builds each step, Approval Center (empty), studio tools (planned) |
| `:feature:browser` | Lemur card (install or open Flow), the seven indicators, why some checks cannot be verified |
| `:feature:library` | Search, filters and the asset categories, each saying which phase fills it |
| `:feature:settings` | Production connections, appearance (blur and motion), storage, privacy and safety, about, open-source licences, component gallery |

`:core:model` and `:core:data` were created in Phase 1, earlier than the table below planned, because the status rules and settings need them. They hold only what Phase 1 uses.

| Module | Covers (brief's architectural areas) | Phase |
|---|---|---|
| `:app` | App shell, navigation host, wiring | 1 |
| `:core:designsystem` | Glass components, tokens, blur with fallback | 1 |
| `:core:model` | Project, Scene, Asset, Job, Profile, Timeline models | 2 |
| `:core:data` | Room, DataStore, file store, checkpoints, persistent logs | 2 |
| `:core:common` | Logging (with secret redaction), notifications, result types | 1–2 |
| `:core:security` | Keystore-backed secret store, archive and file validation | 3 |
| `:feature:home`, `:feature:studio`, `:feature:browser`, `:feature:library`, `:feature:settings` | Main destinations | 1–2 |
| `:feature:projects`, `:feature:approvals` | Project management, Approval Center | 2, 5 |
| `:feature:profiles`, `:feature:timeline` | Editing profiles, timeline editor | 4, 7 |
| `:integration:extension` | Extension import, inspection (Kotlin port of `tools/extension_inspector`), compatibility, permission approval, version history and rollback by hash | 3 |
| `:integration:browser` | Browser manager interface, external-browser backend | 3 |
| `:integration:gecko` | Embedded GeckoView backend (optional flavour) | 3, only if chosen |
| `:domain:director` | AI Director, research notes, script, storyboard, references, scene prompts | 5 |
| `:domain:generation` | Jobs, idempotency keys, retries, export and import association | 6 |
| `:integration:llm`, `:integration:elevenlabs` | Replaceable provider adapters | 5, 7 |
| `:domain:editing`, `:domain:timeline` | Editing Brain engines, validated timeline model | 7 |
| `:domain:render`, `:domain:qc` | Render abstraction (local or remote), quality checks | 8 |
| `:domain:delivery` | YouTube delivery package (never publishes) | 8–9 |

## 6. Technology (proposed)

| Concern | Choice | Notes |
|---|---|---|
| Language and UI | Kotlin, Jetpack Compose, Material 3 heavily themed | Compose BOM 2026.12.00 is the latest found |
| Presentation | MVVM with unidirectional state (`StateFlow`) | — |
| Concurrency | Coroutines and Flow | — |
| Persistence | Room (projects, scenes, assets, jobs, export records, logs); DataStore (preferences) | Room 2.8.5 and DataStore 1.3.0 are the latest found |
| Background | WorkManager for resumable import scans and sync | Android does not guarantee indefinite background work. Long runs need the app in front or a foreground service. |
| Secrets | Android Keystore AES-256-GCM key; ciphertext in DataStore | Jetpack `security-crypto` is deprecated, so it is not used |
| Files | Storage Access Framework for import and export; media store where needed | — |
| Rendering | Media3 Transformer on the device (to be evaluated); optional server-side FFmpeg | FFmpegKit is retired and its binaries were withdrawn, so it is not a dependency |
| Dependency injection | Manual constructor injection (`AppContainer`); Hilt later only if the graph grows | No annotation processing beyond Room, to keep phone builds light (decision D11) |
| SDK levels | compileSdk 37.2, targetSdk 36, minSdk 29 (decided in Phase 1) | Compose BOM 2026.12.00 and Haze 2.2.0 require compileSdk 37.2. Real-time blur (`RenderEffect`) needs API 31+; below that, glass uses an opaque tinted fallback |
| Glass | Haze 2.2.0 | Only the top bar and bottom navigation blur scrolling content; sheets and dialogs never blur (see `DESIGN_SYSTEM.md`) |

The versions are lookups from the official repositories on 2026-12-03 (`BUILD_STATUS.md`). Their compatibility is checked when the project is created.

## 7. Data model (core entities)

`Project` (stable UUID, state):

- Draft
- Planning
- Awaiting Approval
- Generating
- Editing
- Rendering
- Quality Check
- Final Approval
- Delivered
- Needs Attention

Other entities:

- `Scene`: stable id, number, prompts, references.
- `Asset`: id, kind, version, SHA-256, path, **immutable once approved**.
- `Job`: id, scene id, kind, backend, state, idempotency key, attempts, timestamps.
- `ExportRecord`: project, extension project name, scene-number map, prompt hashes.
- `ImportRecord`: source URI and name, matched scene, validation result.
- `ExtensionPackage`: SHA-256, version, manifest summary, approved permissions with time, enabled flag, adapted-from and change log.
- `EditingProfile` with versions.
- `Timeline`: validated clips (asset, scene, in/out points, start/end, speed, crop, motion, transition, grade, subtitles, audio layers).
- `ApprovalDecision`.
- `LogEntry`, with secrets redacted.

Recovery:

- Checkpoint after every state change.
- Retry only the failed task, within retry limits.
- Never regenerate a scene that already has a valid, approved asset.

## 8. Extension management (Settings → Browser & Extensions)

1. **Import.** The user picks a ZIP through the Storage Access Framework. It is copied into app-private storage and the **original bytes are kept unchanged**.
2. **Validate.** The Kotlin port of the Phase 0 inspector checks: traversal, links, encryption, ratio and size limits, manifest parsing, permissions, and API and host scan. Nothing from the package is executed.
3. **Review and approve.** Show the name, version, hash, permissions and host access, compatibility for the selected engine, and security notes. The user gives **explicit approval**, which is recorded with the package hash.
4. **Enable.**
   - Embedded engine: install the approved build. Any adapted copy is separate, with its change record.
   - External browser: Go-Flow cannot install into another app. It shares the original ZIP and shows the loading steps.
5. **Afterwards.** Re-inspect, update, roll back by hash, remove, view logs, reset the browser session (embedded engine: clear site data). For an external browser, session reset is the user's action in that browser.

## 9. Security and privacy

- Google sign-in happens only on Google's own pages inside the browser engine. Go-Flow never sees passwords, OTPs, cookies or tokens and never stores them.
- API keys are encrypted with a non-exportable Keystore key and excluded from backups. They are never written to logs, which use redaction.
- Archives and media are validated for type, size and decodability before use. Nothing imported is executed.
- HTTPS only; cleartext traffic is disabled.
- No user media is uploaded to third-party services without consent. A data-flow page in Settings explains what stays local and what is sent where.
- Nothing is published automatically. The delivery package requires final approval.

## 10. Decision log

| ID | Decision | Status |
|---|---|---|
| D1 | The seller extension and any adapted copy are never committed. The original is preserved byte-for-byte with checksums. | Decided (Phase 0) |
| D2 | Extension inspection is static and non-executing. Standard-library Python now; a Kotlin port for in-app import in Phase 3. | Decided |
| D3 | Generation sits behind a `GenerationBackend` interface. Integration is a file-exchange contract (§4) plus engine delegates where embedded. | Proposed |
| D4 | Browser route order: external Lemur (unmodified) → embedded GeckoView (adapted, optional) → remote Chromium (only with evidence and approval). Manual mode always available. | **Pending device PoC** |
| D5 | Android WebView is not used for Flow or the extension (unsupported) | Proposed |
| D6 | Secrets use a Keystore AES-GCM key, not `security-crypto` | Proposed |
| D7 | Rendering: Media3 Transformer locally, optional server FFmpeg. No FFmpegKit. | Proposed (evaluate in Phase 8) |
| D8 | APK builds through CI (GitHub Actions) or a session-installed SDK. Seller code never enters CI or public artifacts. | Proposed |
| D9 | Repository visibility | **Pending user (G1)** |
| D10 | Adapted Gecko copy and Mozilla signing | **Pending seller permission (Q4)** |
| D11 | Manual DI through `AppContainer`; minSdk 29, targetSdk 36, compileSdk 37.2 | Decided (Phase 1) |
| D12 | Recommended extension settings before any run: auto-confirm credits off, concurrency 1, 3-scene tests | Proposed (user applies them in the extension) |
| D13 | Glass: Haze blur on API 31+ with an opaque fallback; Auto, On and Off in Settings; no blur in sheets and dialogs; static backdrop | Decided (Phase 1); look and frame rate to be checked on the phone |
| D14 | Status honesty lives in one place (`StatusRules`) and is unit-tested: no Connected or Ready without a real check | Decided (Phase 1) |
