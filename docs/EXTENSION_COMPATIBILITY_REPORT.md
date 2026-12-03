# Extension Compatibility Report — Flow Batch Studio 0.3.1

| | |
|---|---|
| Phase | 0: inspect before building |
| Date | 2026-12-03 |
| Subject | The seller-supplied browser extension ZIP (`flow-batch-studio-v0.3.1.zip`) |
| Method | Static inspection only. No extension code was run. |
| Device testing | **None yet.** No Android device was available to this session. |
| Verdict | **Not verified on Android.** The extension must not be called Android-compatible until the device tests in section 13 pass. |

Evidence tags used throughout:

- **[D]** documented: vendor documentation, MDN browser-compat-data, release notes or reputable reporting.
- **[S]** static analysis of this package.
- **[T]** tested on a device. No item has this tag yet.

Classification labels (as required by the project brief):

- **Compatible**: expected to work with the unmodified extension.
- **Compatible with adaptation**: works only after a recorded change to a *separate copy* of the extension, or with support code in Go-Flow Studio.
- **Unsupported**: does not work in that environment, and no reasonable adaptation is known.
- **Not yet verified**: there is not enough evidence either way. A device test is needed.

---

## 1. Summary

**What the extension is.** Flow Batch Studio is a Chrome Manifest V3 extension. It drives the normal **Google Flow website** (`flow.google.com`) by automating its page UI:

- It types scene prompts.
- It picks model and aspect settings.
- It attaches reference images.
- It submits generations and waits for the results.
- It saves the results through the browser's downloads API under `Flow_Projects/<project>/Generated_Images/Scene_NNN.<ext>` and `.../Generated_Videos/Clip_NNN.<ext>`.

It works in two stages: scene images first, then image-to-video clips. A dashboard page holds the projects, the prompt lists and the run settings. [S]

**What it is not.**

- It contains **no seller backend, no licence or activation check, and no credit or access mechanism**.
- It does not read cookies or tokens. It has no login of its own.
- It contacts no server other than Google Flow and the Google hosts that serve the generated media.

Generation therefore uses **whatever Google account is signed in to Flow in that browser**, and that account's own Flow plan or credits. [S]

> ⚠️ This differs from the project brief, which describes access or credits supplied "through the seller's extension/service". Nothing in this ZIP provides that. Whatever the seller sold must reach Flow through the signed-in Google account itself. That is outside the extension and outside Go-Flow Studio. **Please confirm with the seller what exactly they provide** (section 14, Q1).

**Android verdict by route.** Nothing below is tested yet.

| Route | Extension as supplied? | Static verdict | Main unknowns |
|---|---|---|---|
| **B. External Chromium browser that loads unpacked extensions (Lemur)** | Yes, unmodified | Not yet verified. This is the seller's intended Android path (their README names Lemur). | How Lemur implements `chrome.downloads`, the action button and `world: "MAIN"`; Flow's mobile layout; Google sign-in; whether runs survive the screen turning off |
| **A. GeckoView embedded in Go-Flow Studio** | No | Compatible with adaptation. Three changes to the manifest and packaging, no code changes, plus Go-Flow support code. | Google sign-in inside an embedded engine; whether Flow works in Gecko; seller permission; +89 MiB APK |
| A′. Firefox for Android (external) | No | Compatible with adaptation, but there is **no downloads API**, so outputs lose their folder structure | Signing or an unsigned-install route; Flow in Firefox |
| C. Remote desktop Chromium (cloud) | Yes, unmodified | Compatible [D], but costly | Monthly cost, Google sign-in from a datacenter IP, the account session living on a server, getting files back to the phone |
| Android System WebView | — | **Unsupported** [D] | No extension runtime. Google blocks sign-in in embedded WebViews. |
| D. Manual mode (official Flow app or any browser, no extension) | Not used | Always available | Slower. Go-Flow Studio still plans, exports prompts and imports results. |

**Recommendation.** Run the Lemur test plan (section 13.1) on the phone before any browser code is written. It needs no app code and only a few credits.

- If it passes, the generation backend is "external browser + file exchange". The extension stays unmodified.
- If it fails, run the GeckoView test plan (section 13.2) as the Phase 3 proof of concept. Remote Chromium should be considered only after both fail, and only with explicit approval of its costs.

---

## 2. Scope, method and safety

**Inputs.**

- The uploaded ZIP was preserved without changes. A byte-identical, read-only (`0444`) copy is kept at `input/flow-extension.zip` (see `input/README.md`).
- The ZIP is **not committed**: this repository is public and the extension is third-party code.
- `cmp` confirms the copy matches the upload.

**Tooling.**

- The inspection used `tools/extension_inspector/inspect_extension.py`, which uses the Python standard library only. Its 27 unit tests pass.
- It validates every archive entry **before** writing anything:
  - path traversal; absolute, drive and UNC paths; backslashes and control characters
  - symlinks and special files; encryption; compression methods
  - overlapping entries; local/central name mismatches
  - size and compression-ratio limits (zip bombs)
  - duplicate and case-colliding names; nested archives and native binaries
- It then extracts regular files only, into a new, empty inspection directory outside the repository. It never overwrites, never follows links, and strips the execute bit. It verifies the size, CRC and SHA-256 of every file written.
- Finally it parses `manifest.json` and scans the sources with regular expressions. Nothing from the archive is imported, evaluated or run. The archive is opened read-only.

**Provenance check.**

- The package ships readable sources and the bundled files that actually run (`dist/*.js`).
- The three bundles were rebuilt from the included sources using our own invocation of esbuild 0.28.2: bundle, IIFE format, `target: chrome100`.
- All three came out **byte-identical** to the shipped `dist/` files. Reviewing the readable sources is therefore equivalent to reviewing what the browser runs.
- esbuild only parses and concatenates. The seller's `build.sh` was **not** run, and no extension code was run.

**Compatibility data.**

- MDN `@mdn/browser-compat-data` **8.1.12**, queried locally (Appendix B).
- GeckoView API documentation (javadoc for the mozilla-central 164.0a1 build; the current release is 161, see `BUILD_STATUS.md`).
- Vendor pages and reporting listed in Appendix D.

**Line references.** File paths are relative to the package root `flow-batch-studio/`. Line numbers refer to the readable sources, not to `dist/`. No seller code is reproduced in this repository.

---

## 3. Package identity and provenance

| Property | Value |
|---|---|
| Uploaded file name | `flow-batch-studio-v0.3.1.zip` (kept as `input/flow-extension.zip`) |
| Size | 131,339 bytes |
| SHA-256 | `0605cc9fb18cd104438387cf388b3de210cb3fc1457da289501ea3ba36c0f08c` |
| SHA-1 | `0597ecbf969e962d5537b522fe55e474e8f7f933` |
| MD5 | `b1bddbced942f75fb18e0163eb41c167` |
| Entries | 47 (38 files, 9 directories), 382,133 bytes uncompressed |
| Compression | deflate (files) and stored (directories); highest ratio 4.22:1 |
| Archive comment | `eb3356596b170e4ad4eb16f1c86dcb5baa41c10a` (40 hex characters) |
| Entry timestamps | all `2026-12-03 11:13` (DOS time, no zone) |
| Entry creator | 46 × MS-DOS, 1 × Unix (`build.sh`, mode `0755`) |
| Name / version | Flow Batch Studio / 0.3.1 |
| Description (manifest) | "Two-stage batch production for Google Flow: scene images first, then image-to-video clips." |
| Author, homepage, update URL, key | none declared |

**Provenance observations.** [S]

- The archive layout matches what `git archive` produces:
  - the comment holds a commit ID;
  - every entry carries the same timestamp;
  - only the one executable file is marked as Unix-created;
  - directory entries are present.
- The package was therefore probably exported from a git repository at commit `eb33565…`. The seller may be able to confirm this.
- `CHANGES.md` states that 0.3.1 was modified from "v0.3.0 (as received)". The Flow-driver changes in 0.3.1 are said to be based on third-party reports about Flow's UI, and "not verified on a real account". The original author of 0.3.0 is not identified.
- The README's test section (line 67) says the real Google Flow and Lemur were **not tested**. Only a local mock of the Flow page was.
- There is no `key`, `update_url` or store metadata. The package is meant to be loaded unpacked in developer mode, so it gets no store review, no signature and no automatic updates.

---

## 4. Archive validation result

`ACCEPTED: 47 entries, errors=0, warnings=0`, with two informational findings:

| Check | Result |
|---|---|
| Path traversal; absolute, drive or UNC paths; backslashes; control characters | none |
| Symlinks, devices, FIFOs | none |
| Encrypted entries | none |
| Compression methods | stored and deflate only |
| Overlapping entries / local and central name mismatch | none |
| Zip-bomb ratio / size limits | within limits (max 4.22:1) |
| Duplicate or case-colliding names, file/directory conflicts | none |
| Nested archives, native binaries, WebAssembly | none |
| Non-UTF-8 text files | none |
| Secret-like strings (API keys, JWTs, private keys, OAuth client IDs) | none |
| ℹ️ `EXECUTABLE_BIT` | `build.sh` has the execute bit. It was stripped on extraction and never run. |
| ℹ️ `WRAPPED_PACKAGE` | `manifest.json` sits inside a `flow-batch-studio/` folder. Chrome's "Load unpacked" is fine with this (pick that folder). Firefox/GeckoView `.xpi` files need the manifest at the archive root. |

---

## 5. Manifest

| Key | Value |
|---|---|
| `manifest_version` | **3** |
| `background` | `{ "service_worker": "dist/service-worker.js" }`, a classic script (no `type: module`) |
| `content_scripts[0]` | `dist/main-world.js`, `world: "MAIN"`, `run_at: document_start` |
| `content_scripts[1]` | `dist/flow-content.js`, isolated world, `run_at: document_idle` |
| Content-script matches (both) | `https://flow.google.com/*`, `https://flow.google/*`, `https://labs.google/*` |
| `permissions` | `storage`, `unlimitedStorage`, `downloads`, `scripting` |
| `host_permissions` | `https://flow.google.com/*`, `https://flow.google/*`, `https://labs.google/*`, `https://flow-content.google/*`, `https://storage.googleapis.com/*`, `https://*.googleusercontent.com/*` |
| `action` | title only (`"Open Flow Batch Studio"`), no popup |
| `options_page` | `dashboard/dashboard.html` |
| `icons` | 48 and 128 px PNGs |
| Absent | `optional_permissions`, `content_security_policy` (MV3 default applies), `externally_connectable`, `web_accessible_resources`, `oauth2`, `key`, `update_url`, `browser_specific_settings`, `minimum_chrome_version` |

Files loaded at runtime [S]:

- the manifest
- the three `dist/` bundles
- `dashboard/dashboard.html`, `.css` and `.js`, plus the `core/*.js` ES modules that the dashboard imports
- the two icons

Not loaded: `README.md`, `CHANGES.md`, `build.sh`, `background/` and `content/` (sources of the bundles), and `tests/` (a mock Flow page and Playwright tests).

---

## 6. How it works at runtime [S]

| Component | Runs in | Role |
|---|---|---|
| Background service worker (`background/service-worker.js`) | extension | The action click opens or focuses the dashboard tab (L8–16). Message router (L114–144): `refs`, `refBlob`, `imgBlob`, `storedScenes`, `openDashboard`, `download`. Downloads (L74–111). |
| MAIN-world script (`content/main-world.js`) | Flow page's own JS world, `document_start` | While the extension sets `<html data-fbs-capture="1">`, it intercepts file-input clicks (patches `HTMLInputElement.prototype.click`, L9–17), so the extension can attach files instead of the native picker opening. |
| Isolated content script (`content/entry.js` → `runner.js`, `driver.js`, `dom.js`, `overlay.js`) | Flow page, isolated world | Runs batches by driving Flow's UI. Shows a floating status panel in a Shadow DOM (`overlay.js` L114–122). Answers `fbs-ping`. |
| Dashboard (`dashboard/*`, `core/*`) | extension page (opened as a tab) | Projects, prompt import (pasted text or a `.txt` file), reference images (≤ 25 MB each), settings, run control, diagnostics. |

**Communication.**

- `chrome.storage.local` is used as a message bus:
  - `fbs:project:<id>` holds config
  - `fbs:run:<id>` holds task state
  - `fbs:ctl:<id>` holds commands
  - `fbs:flowtab` is a heartbeat every 3 s
  - `fbs:lock` records the run owner
  - `fbs:diag:*` holds diagnostics
- Runtime messages go to the service worker.
- `tabs.sendMessage` pings the Flow tab.
- `scripting.executeScript` re-injects the content script into an already-open Flow tab (`core/connect.js` L9–24).

**Storage.**

- `storage.local` with `unlimitedStorage`.
- IndexedDB `flow-batch-studio` v2, with stores `projects`, `refs` and `media` (`core/db.js`). `media` keeps a copy of each generated **image** to use as the video stage's start frame (service worker L94–96).

**A run, step by step** (`content/runner.js`, `content/driver.js`):

1. Check that the page is not Google's sign-in page. If it is, stop and ask the user to sign in (runner L195, driver L17–21).
2. Reload once with `hl=en` if the page language isn't English, because the driver matches English labels (runner L197–206).
3. Open or create the Flow project page (driver L27–53). Close the "Agent" side panel and switch "Agent" mode off, since it would rewrite prompts (driver L55–100, L157–174).
4. Apply the model, aspect ratio, number of outputs and duration (driver L218 onwards). It learns the result orientation and never guesses settings it cannot read.
5. Attach reference files through Flow's file input, using a `DataTransfer` together with the MAIN-world interception (driver L352–387; dom L175–181).
6. Type the prompt, using `execCommand('insertText')` with a paste-event fallback and read-back verification (dom L133–157). Submit (driver L408–422).
7. **Confirm Flow's credit-cost dialog automatically if `autoConfirmCredits` is on. It is on by default** (driver L390–405; settings L53; runner L463).
8. Wait until new media appear and are stable (driver L425–443, L496–531).
9. Save each result. Images are named `Scene_NNN`, videos `Clip_NNN`, with numbers padded to at least 3 digits (runner L484–500; `core/validation.js`). See section 7, item 11.
10. Retry or fail per task (runner L411–422). Scenes interrupted in an earlier run are **generated again** on resume, and the log warns that this can use credits again (runner L288).

Defaults (`core/settings.js` L44–45):

- **Images**: "Nano Banana Pro", 16:9, 1 output, **concurrency 5**, 6 min timeout.
- **Videos**: "Veo 3.1 - Lite", 16:9, 8 s, start-frame mode, **concurrency 5**, 15 min timeout.

Prompt files accept `[Scene N]`, `Scene N: text` and `N. text` / `N) text` (`core/prompt-parser.js` L5–12). The project folder name is sanitized: trimmed, spaces become `_`, characters outside `[A-Za-z0-9_-]` are dropped, and it is cut to 60 characters (`core/project-manager.js` L5–7).

---

## 7. Required inspection items

| # | Item | Finding | Evidence |
|---|---|---|---|
| 1 | Original preserved | Byte-identical read-only copy in `input/` (not committed). The upload is untouched. | `cmp`, section 3 |
| 2 | Checksum | SHA-256 `0605cc9f…f08c` (full values in section 3) | — |
| 3 | Archive structure | 47 entries in a `flow-batch-studio/` folder. Clean validation. | section 4 |
| 4 | `manifest.json` | Found at `flow-batch-studio/manifest.json`. Strict JSON, no comments. | [S] |
| 5 | Manifest version | **3** | [S] |
| 6 | Background | MV3 **service worker** `dist/service-worker.js`, classic script. It uses no worker-only globals (`self`, `registration`, `clients`, `importScripts`), so it can also run as an event-page script in Gecko. All `chrome.*` calls are promise-style. | [S] |
| 7 | Content scripts | Two: MAIN world at `document_start` and isolated at `document_idle`, on Flow and `labs.google` pages | [S] |
| 8 | Permissions | `storage`, `unlimitedStorage`, `downloads`, `scripting` + 6 host patterns. No optional permissions. | [S] |
| 9 | Browser APIs | `action.onClicked`; `downloads.download/onChanged/search`; `runtime.getManifest/getURL/onMessage/sendMessage`; `scripting.executeScript`; `storage.local.get/set/remove`, `storage.onChanged`; `tabs.create/query/sendMessage/update` | [S], Appendix B |
| 10 | Storage | `storage.local` (+ `unlimitedStorage`), IndexedDB (`projects`, `refs`, `media`) in the extension's origin, and a one-time flag in the page's `sessionStorage` | [S] |
| 11 | Downloads | The service worker calls `chrome.downloads.download` with `filename: Flow_Projects/<folder>/<Generated_Images or Generated_Videos>/<Scene_NNN or Clip_NNN>.<ext>`, `conflictAction: 'uniquify'`, `saveAs: false`. It waits for `downloads.onChanged` and confirms with `downloads.search` (file size, exists) (L44–68, L97–109). Images are fetched as bytes first and saved from a `data:` URL; videos are downloaded from their URL. **Fallback**: if `chrome.downloads` is missing or fails, the page saves the file with a plain `<a download>` link named `Scene_NNN.ext`, **with no folders**, marked unverified (runner L475–500). | [S] |
| 12 | Authentication | **None of its own.** No login, licence, OAuth, `identity`, `cookies` or `webRequest` APIs. It relies on the user being signed in to Google in the same browser and stops on the sign-in page. Media fetches use `credentials: 'include'`, so the *browser* attaches its own cookies; the extension never reads them. | [S] |
| 13 | External services | **None** besides Flow and Google media hosts. No analytics or telemetry, no seller server, no remote code, no `eval`. The only hard-coded URLs are Flow's home and match patterns (`core/store.js` L5–6). | [S] |
| 14 | Google Flow interaction | Label- and structure-based **automation of Flow's web UI** (section 6). Synthetic pointer/mouse events (dom L114–121) with read-back checks, not blind coordinate clicks. It depends on Flow's current English UI. | [S] |
| 15 | Desktop-Chrome dependencies | Chromium-style MV3 service worker; `chrome.downloads` with sub-folders; `world: "MAIN"` (Chrome 111+, Firefox 128+); dashboard opened as a tab from the toolbar action; Flow's **desktop** layout and English labels; the tab must stay open, **in front, with the screen on** (README L79–81) | [S], [D] |

---

## 8. Google Flow, credits and terms

**Website.** Google Flow is served at `flow.google.com` (moved from `labs.google/fx/tools/flow`; the manifest still matches both).

- Google's Flow help pages for Android point users to a native Flow app (beta) rather than mobile browsers [D].
- Running Flow in a phone browser is therefore off the recommended path. Its mobile layout may differ from the desktop layout the driver was written against. **Not yet verified.**

**Credits.**

- The extension spends the signed-in account's Flow credits.
- It has three behaviours that can spend more than expected [S]:
  1. `autoConfirmCredits` defaults to **on**.
  2. Concurrency defaults to **5** for both images and videos.
  3. Scenes interrupted mid-run are **regenerated** on resume.
- Go-Flow Studio will never touch, read, spoof or work around credits or account balances.
- For first runs, set auto-confirm **off** and concurrency to **1**, and start with **3 scenes**. The seller's own README also suggests 3 scenes.

**Terms.**

- The extension's README warns that automating Flow may be against Google's terms.
- Google's general Terms of Service restrict some forms of automated access. No Flow-specific automation terms were found [D].
- This is a **risk the account owner accepts** by running the extension. Go-Flow Studio itself does not automate the Flow website: it only manages the project and the files around it. A separate Google account used only for Flow would limit the blast radius.

---

## 9. Security review

| ID | Concern | Severity | Notes and mitigation |
|---|---|---|---|
| C1 | `https://*.googleusercontent.com/*` host permission is broad (content hosts of many Google products), and the service worker fetches whatever media URL the content script passes, with cookies | Medium | The URL comes from media elements on the Flow page. Only the extension's own scripts can message the service worker (no `externally_connectable`). Data is only saved locally. Accept for unmodified use. Narrowing it would be a recorded modification. |
| C2 | `https://labs.google/*` makes the content scripts and floating panel run on **every** Google Labs page, not only Flow | Low | Cosmetic and exposure only. No data leaves the browser. |
| C3 | The MAIN-world patch of `HTMLInputElement.prototype.click` on Flow pages | Low | Active only while the extension's marker attribute is set. Page scripts can see the patch. |
| C4 | **Credit spend**: auto-confirm on by default, concurrency 5, regeneration of interrupted scenes | **High (cost)** | Change the settings before the first run (section 8). Go-Flow Studio will show these settings in its pre-run checklist. |
| C5 | **Terms risk** of automating Flow with a Google account | **High (account)** | User decision (section 14, Q5) |
| C6 | Fragile UI automation: English labels and page structure; 0.3.1 changes based on third-party reports; never tested on real Flow | Medium | Expect breakage when Flow changes. Small batches, watch the first runs. |
| C7 | Provenance: author of 0.3.0 unknown; 0.3.1 modified by someone else; no signature | Medium | The `dist/` files match the included sources (verified). Ask the seller for a changelog and support channel. |
| C8 | Developer-mode unpacked install: no store review, no automatic updates | Medium | Go-Flow Studio will record the installed package's SHA-256 and flag any change. |
| C9 | On-device storage growth: `unlimitedStorage`, image copies in IndexedDB, reference images up to 25 MB | Low | Watch the browser's storage use on a phone with 10–30 GB free. Clear old projects in the dashboard. |
| C10 | The **Lemur** browser itself is closed source from a small vendor. One 2026 review reports an old Chromium base (124, **unverified**). The Google account is signed in there. | Medium–High | T1 records the real Chromium version. Install only `com.lemurbrowser.exts` from Google Play, keep it updated, and consider a separate Google account. |

**Positive findings** [S]:

- No remote code. No `eval`, `new Function` or string timers. No obfuscation. The shipped bundles equal the included sources.
- No telemetry, analytics or third-party servers.
- No `cookies`, `identity`, `webRequest`, `debugger`, `nativeMessaging`, `management` or `<all_urls>` permissions.
- Dynamic text in the dashboard goes through an escaping helper (54 uses). The overlay is isolated in a Shadow DOM.
- The README warns honestly about credits, terms and the untested state.

---

## 10. Capability classification by environment

Environments:

- **E1** Desktop Chrome: the design target. The user has no desktop.
- **E2** Lemur: an external Chromium-based Android browser that loads unpacked MV3 extensions.
- **E3** Firefox for Android: external.
- **E4** GeckoView embedded in Go-Flow Studio.
- **E5** Android System WebView embedded in Go-Flow Studio.
- **E6** Remote desktop Chromium in the cloud, viewed from the phone.

| Capability | E1 Chrome desktop | E2 Lemur | E3 Firefox Android | E4 GeckoView | E5 WebView | E6 Remote Chromium |
|---|---|---|---|---|---|---|
| Load the package **as supplied** | Compatible [D] | Not yet verified (vendor documents unpacked/ZIP loading [D]) | Unsupported [D] | Unsupported [D] | Unsupported [D] | Compatible [D] |
| Load an **adapted copy** (M1–M3, §12) | — | — | Compatible with adaptation [D] (needs Mozilla signing, or a build that allows unsigned add-ons) | Compatible with adaptation [D] (built-in from APK assets, unsigned allowed; or a signed XPI) | Unsupported | — |
| Background: MV3 `service_worker` | Compatible [D] | Not yet verified | Compatible with adaptation [D][S] (`background.scripts`) | Compatible with adaptation [D][S] | Unsupported | Compatible [D] |
| Isolated content script on Flow | Compatible [D] | Not yet verified | Compatible [D] (adapted copy) | Compatible [D] (adapted copy) | Unsupported | Compatible [D] |
| MAIN-world content script at `document_start` | Compatible [D] (111+) | Not yet verified (needs Chromium ≥ 111) | Compatible [D] (128+) | Compatible [D] (Gecko ≥ 128) | Unsupported | Compatible [D] |
| Toolbar action opens dashboard tab (`action.onClicked`, `tabs.*`) | Compatible [D] | Not yet verified | Compatible [D] (109+), UI path not yet verified | Compatible with adaptation [D] (app implements action and tab delegates) | Unsupported | Compatible [D] |
| Options page (dashboard) | Compatible [D] | Not yet verified | Compatible [D] (126+) | Compatible with adaptation [D] | Unsupported | Compatible [D] |
| `storage.local`, `unlimitedStorage`, IndexedDB | Compatible [D] | Not yet verified | Compatible [D] | Compatible [D] | Unsupported | Compatible [D] |
| `scripting.executeScript` (re-inject) | Compatible [D] | Not yet verified | Compatible [D] (102+) | Compatible [D] | Unsupported | Compatible [D] |
| `tabs.query` / `tabs.sendMessage` (find and ping the Flow tab) | Compatible [D] | Not yet verified | Compatible [D] (`tabs.query` is partial on Android) | Compatible with adaptation [D] | Unsupported | Compatible [D] |
| `downloads.download` into `Flow_Projects/…` + `onChanged`/`search` | Compatible [D] | **Not yet verified, critical** (seller says files land in `Download/Flow_Projects/<project>/`, untested) | **Unsupported** [D] (removed in Firefox for Android 79). The extension falls back to unverified, folder-less anchor downloads [S]. | Compatible with adaptation [D] (Go-Flow implements the download delegate and receives the relative file name) | Unsupported | Compatible [D] (files land on the server) |
| Fetch generated media with the browser's cookies | Compatible [D] | Not yet verified | Not yet verified | Not yet verified | Unsupported | Compatible [D] |
| Google account sign-in in that browser | Compatible [D] | Not yet verified (third-party Chromium) | Not yet verified (mainstream browser, expected) | **Not yet verified, high risk** (Google restricts sign-in in embedded browsers) | **Unsupported** [D] (Google blocks sign-in in embedded WebViews) | Not yet verified (datacenter IP may trigger extra checks) |
| Flow website usable (layout, features) | Compatible [D] | Not yet verified (Google points Android users to the Flow app) | Not yet verified | Not yet verified | Unsupported | Compatible [D] |
| Unattended batch (tab in front, screen on) | Compatible [D] | Not yet verified | Not yet verified | Compatible with adaptation (foreground service and keep-awake in Go-Flow), not yet verified | Unsupported | Compatible [D] (runs server-side) |
| Go-Flow Studio imports the outputs | — | Compatible with adaptation [D] (folder access to `Download/Flow_Projects` via the Storage Access Framework, to be verified, or media-store reads) | Compatible with adaptation [D] (no folders, name collisions such as `Scene_001 (1).png`; needs media-store reads or manual pick plus stricter matching) | Compatible with adaptation [D] (direct, through the delegate) | Unsupported | Compatible with adaptation (needs a sync service) |

**No row is "Compatible" on Android with a [T] tag. Nothing has been tested on a device.**

---

## 11. Options A / B / C (and D)

### Option A: GeckoView embedded in Go-Flow Studio

What the documentation says [D]:

**Installing extensions.**

- GeckoView runs WebExtensions through `WebExtensionController`.
- `install(uri)` requires a **Mozilla-signed** XPI. Unsigned packages fail with `ERROR_SIGNEDSTATE_REQUIRED` on release builds.
- `installBuiltIn` / `ensureBuiltIn` load an extension packaged **inside the APK** (`resource://android/assets/...`). Unsigned is allowed, and built-ins may be privileged.

**What the app must implement.** The embedding app supplies the browser chrome around the extension:

- `TabDelegate`: `onNewTab`, `onOpenOptionsPage`
- `ActionDelegate`: `onBrowserAction`, `onTogglePopup` / `onOpenPopup`
- `WebExtension.DownloadDelegate.onDownload`: receives the request plus the relative `filename`, `saveAs` and conflict flags. The app performs the save and reports progress back, so that `downloads.search` and `onChanged` work.
- `PromptDelegate.onInstallPromptRequest`: receives the permission and origin lists. This is where Go-Flow Studio shows the permissions and asks for **explicit approval** before enabling the extension.

**Manifest and code.** The changes are manifest-only (§12). `background.service_worker` is not supported by Gecko, so `background.scripts` is used; Firefox uses `scripts` when both keys are present. MAIN-world scripts need Gecko 128 or later. Promise-based `chrome.*` calls are supported in MV3 since Firefox 106.

**Size.** The arm64-only GeckoView AAR is about 89 MiB, which adds roughly that much to the APK.

Main risks: Google sign-in in an embedded engine; whether Flow works on Gecko; seller permission to adapt the extension and to bundle it into a private build; APK size and memory on a 6 GB phone.

**Verdict: Compatible with adaptation (static evidence). Not yet verified.** It gives the tightest integration: Go-Flow receives every download directly and can check every status. It is the second proof-of-concept candidate.

### Option B: External compatible browser

| Browser | Loads this ZIP? | Status |
|---|---|---|
| **Lemur** (`com.lemurbrowser.exts`, Chromium-based) | Yes: developer mode → "Load unpacked", or install from ZIP/CRX [D] | The seller's intended path. Closed source. **Not yet verified.** |
| Microsoft Edge for Android | No: store-listed extensions only [D] | Not usable for an unlisted ZIP |
| Kiwi Browser | — | Discontinued in January 2025 and removed from Google Play [D] |
| Chrome for Android | No extensions on phones [D] (only an experimental desktop-Android build) | Not usable |
| Firefox for Android | Adapted and signed copy only; no `downloads` API [D] | See E3 |
| Other forks (for example Quetta) | Unknown | Not investigated in depth |

How Go-Flow Studio fits in (no modification to the extension):

- It checks whether Lemur is installed. This is the only browser state it can verify.
- It opens Flow in Lemur.
- It exports prompt lists and reference images for the extension's dashboard.
- It watches `Download/Flow_Projects/<project>/` and imports and validates new files. A completed generation is inferred from verified files.
- It cannot verify sign-in, extension state or "running" inside another app. Those show as **"Not verifiable from Go-Flow"** until a test run's file arrives.

**Verdict: Not yet verified. Most likely path.** First proof-of-concept candidate.

### Option C: Remote Chromium

A desktop Chromium on a cloud VM, viewed from the phone, runs the extension **unmodified** [D].

| | |
|---|---|
| Cost | Roughly US$5–25 per month for a 2–4 GB VM, plus storage and traffic |
| Account security | The Google session lives on a server |
| Sign-in | Datacenter IPs may trigger extra verification |
| Usability | Latency and a small-screen remote desktop |
| Files | Outputs land on the server, so an extra sync service is needed |

**Verdict: Compatible [D] but not justified now.** Consider it only if A and B fail on the device, and only after explicit approval of its costs and risks. It is never mandatory.

### Option D: Manual mode (always available)

The user generates in the official Flow app or any browser, and Go-Flow Studio imports the files through a guided mapping step. No extension is involved. This is also the fallback whenever the automated route is down.

---

## 12. Required modifications

- **Chromium-based routes (E1, E2, E6): none.** The original package is used as is.
- **Gecko routes (E3, E4)** need a separate adapted copy. It is never committed, and every change is recorded:

| ID | Change | Reason |
|---|---|---|
| M1 | Repackage with `manifest.json` at the archive root (`.xpi`) | Gecko does not accept a wrapped folder |
| M2 | Add `"scripts": ["dist/service-worker.js"]` to `background`, keeping `service_worker` | Gecko has no extension service workers |
| M3 | Add `browser_specific_settings.gecko` with `id` (for example `flow-batch-studio@go-flow.local`) and `strict_min_version: "128.0"` | An ID is required for signing and built-ins. 128 is needed for MAIN-world scripts. |

- No JavaScript changes are expected. This is verified statically only.
- E3 additionally loses sub-folders because of the missing downloads API. That cannot be fixed without code changes, and none are planned.

**Change record format** for any adapted copy:

- original SHA-256 and adapted SHA-256
- the list of changes (ID, file, before and after, reason)
- the tool and version that produced it, and the date
- who approved it

**Settings, not code**, recommended before the first run: auto-confirm credits **off**, concurrency **1**, **3 scenes**.

---

## 13. Device test plans (proof of concept)

### 13.1 Lemur. The user can run this now on the phone; no app code is needed.

Use a test project name such as `GFS_Test_01`, which survives the extension's folder-name sanitizer unchanged.

| # | Test | Pass when | Record |
|---|---|---|---|
| T1 | Install Lemur from Google Play (check the package is `com.lemurbrowser.exts`). Open `chrome://version`. | Opens | Lemur version, Chromium version, Android version |
| T2 | Unzip the **original** ZIP into a folder. `chrome://extensions` → Developer mode → Load unpacked → choose the `flow-batch-studio` folder (the one with `manifest.json`) | "Flow Batch Studio 0.3.1" listed, enabled, no errors | Screenshot of the card and any errors |
| T3 | Open the extension's details | Permissions and site access match section 5 | Screenshot |
| T4 | Open the extension from Lemur's extensions menu (the action) | Dashboard opens in a tab | How the action is reached |
| T5 | In the dashboard's run settings: auto-confirm credits **off**, concurrency **1** for images and videos | Saved | — |
| T6 | Open `flow.google.com`. Sign in normally on Google's own page. | Flow loads signed in, with no "browser may not be secure" block | Any warnings |
| T7 | Reload the Flow tab | The floating panel appears, the dashboard shows the Flow tab connected, and Tools → Diagnostics runs | Diagnostics text (check it for personal data before sharing) |
| T8 | Image stage with **3** short `[Scene N]` prompts, no references | 3 images. The credit dialog appears for **manual** confirmation. | Credits used, time, errors |
| T9 | Check the Files app | `Download/Flow_Projects/GFS_Test_01/Generated_Images/Scene_001…003.*` exist and open | Exact paths and names, any `(1)` renames, any save prompts |
| T10 | Video stage for **scene 1 only** | `Generated_Videos/Clip_001.mp4` exists and plays | Credits used, duration, size |
| T11 | During a 1-scene run, switch apps for 60 s. Repeat with the screen off, then in split-screen. | The run continues, or pauses and recovers cleanly | Behaviour in each case |
| T12 | Stop and start the run again | Completed scenes are **not** regenerated. Only interrupted ones are (as documented). | Credits used on resume |

### 13.2 GeckoView: developer proof of concept in Phase 3, only if Option A is pursued

| # | Test | Pass when |
|---|---|---|
| G1 | Minimal app, pinned GeckoView release, arm64 only, opens `flow.google.com` | Page loads. Record APK size and memory. |
| G2 | Google sign-in inside GeckoView | Completes without a block. **If not, Option A stops here.** |
| G3 | Generate 1 image manually in Flow | Works |
| G4 | Install the adapted copy (M1–M3) as a built-in from **local, uncommitted** assets. Go-Flow shows the permissions and the user approves. | Listed, enabled |
| G5 | Content scripts, overlay, MAIN-world file attach | Panel visible, reference upload works |
| G6 | Action → dashboard through the action and tab delegates | Dashboard opens in an app-managed tab |
| G7 | Downloads through the download delegate | Go-Flow receives `Flow_Projects/<folder>/<subdir>/<name>`, and the extension sees the completion |
| G8 | 3-scene image run; background behaviour; memory on the 6 GB phone | Completes. Memory recorded. |

### 13.3 Go-Flow import checks (Phase 3, in the app)

- Can `Download/Flow_Projects` be granted through the Android folder picker? Android 11+ blocks only the `Download` root.
- Are new files detected reliably while the app is open?
- Do valid and invalid files (zero-byte, partial, wrong type) produce the right result?

---

## 14. Open questions

| # | Question | For |
|---|---|---|
| Q1 | What does the seller provide besides this ZIP: a plan on your Google account, credits, an account, a membership? The ZIP has **no** access or credit mechanism. | Seller / user |
| Q2 | Which Android browser does the seller support? The README names Lemur, and says Lemur and real Flow were not tested. Has anyone run it on Android? | Seller |
| Q3 | Who wrote 0.3.0? Is there a newer version, a changelog, a support channel? What is commit `eb33565…`? | Seller |
| Q4 | Is making an adapted copy for Gecko, or having it signed by Mozilla for private use, allowed? | Seller |
| Q5 | Do you accept the terms risk of automating Flow with your Google account? Would you use a separate account? | User |
| Q6 | What credit budget may the device tests use? | User |

---

## Appendix A. Package inventory (SHA-256)

All paths are under `flow-batch-studio/`. "Loaded" is derived from the manifest and the references in the loaded files.

| Path | Bytes | SHA-256 | Loaded |
|---|---:|---|---|
| `CHANGES.md` | 3297 | `1d3b9f9fe3c9b7635ffc3cdff8229b217363d1ce246e2bf326be692dd2a6e61c` | no |
| `README.md` | 7391 | `5dcc573cf491805f4a9c5fc947936a1a0592740b0ad822a62f4085f34a8404de` | no |
| `background/service-worker.js` | 6747 | `c0a4009a991a7b4884943afb5205ff54b8586bb67b3d5da33c09bd5a9b5bb2cc` | no (source of `dist/`) |
| `build.sh` | 646 | `cf1f09ebc6a38718aa96914219e198dba6847771eb6bcc89020a5368605991c0` | no |
| `content/dom.js` | 9073 | `aa357e9cf38cf1aacc6daa02e47f2725c8ec30104343a95b8ad095067c9aeaab` | no (source of `dist/`) |
| `content/driver.js` | 28626 | `9546a69f2ef6b1e86f7666749d448c06ad86700addd56edf2213a3e81c60538a` | no (source of `dist/`) |
| `content/entry.js` | 785 | `562421c94805b13ba017a52cbca1fa4fb8a4d1a4da04ab20d1401a89affbfeed` | no (source of `dist/`) |
| `content/main-world.js` | 1354 | `cc3078905a9e67589686669d7b3e72fb7fe8e07ac8fac9228a261aba788ffb55` | no (source of `dist/`) |
| `content/overlay.js` | 9848 | `3197e5fd890b0e7af4063aeef23429c4523706cace95adc01b5959099ef5c470` | no (source of `dist/`) |
| `content/runner.js` | 25695 | `4fc59b9b751133935f46822b9b5d92d567c8b4cacce610b3d80521ac680f98af` | no (source of `dist/`) |
| `core/art.js` | 13315 | `b1d447fd768ee3cf6b1e7a181d153e40468f9c8c9b8b2e3846fead7ab296a836` | dashboard |
| `core/connect.js` | 2407 | `b36e32811fd3e13346e65ee1633c435238eb9855beb3f43fd7d3e725e09e16c6` | dashboard |
| `core/db.js` | 2473 | `c5578bfee66dc9bf6e17b6e2da3c29be6a7207e29aaa163a4c3bca183d3c937c` | dashboard |
| `core/project-manager.js` | 2921 | `3125481c1c176f28c1d838fc9add01e758bd50f3fc2ba2110869da14c85a11f8` | dashboard |
| `core/prompt-parser.js` | 3960 | `d9d7de447e74cadd086451ba67e8c55fa86e5d8a2a11a216dde36051988b7910` | dashboard |
| `core/reference-manager.js` | 1796 | `83a46d13926ca039f4e65ba14f38890d3e53343e17a345487293492d6111b929` | dashboard |
| `core/run-state.js` | 4462 | `5d6578384207b808b870c9657317f29e732588f497f8b94aca3b02c8d2bf5d2a` | dashboard |
| `core/runctl.js` | 4507 | `8c625bcf3fb9f829ca5f091ae9b95496d6a9a5a6bb92413137bf70a2320e3770` | dashboard |
| `core/settings.js` | 4305 | `d001214d4fd3edee9f146faa3b41cabb73210badeb06a63ef42422844719f0ec` | dashboard |
| `core/store.js` | 1681 | `d280904063df12ee997b48843522a135b49eadc8378f8ecb6f99371cec665fdb` | dashboard |
| `core/validation.js` | 4657 | `86eb0395f697f2ee59555cb955d4733cec313e8862586270446d7a63b1511afa` | dashboard |
| `dashboard/dashboard.css` | 24932 | `1a20d6f0322bcad029826638fa15bfbb301c349da7274ecace55f5f1058ccb80` | dashboard |
| `dashboard/dashboard.html` | 742 | `afa64ad443fe11570fdcc6fa8789b520bc37cdd5098d75847ecc529a56bab351` | options page |
| `dashboard/dashboard.js` | 58998 | `da10902e6beda34aa6e0a533683053a1c1a03aaeec249ab33501e08886b3c628` | dashboard |
| `dist/flow-content.js` | 94758 | `d1f500341b837ed2c5da29fdb96bedecee498da37eee7a4b017ce0fe33901202` | content script |
| `dist/main-world.js` | 1157 | `9cb2140a4bd955df57de47ea17ba776ef70d79d354a52d71649f9d3277594740` | content script (MAIN) |
| `dist/service-worker.js` | 8099 | `3371ab12e42414d814531b0c520bb455e50f08f1c0aa2e0503d636b01529c172` | background |
| `icons/icon128.png` | 710 | `13c53c47c4dc109283d981c9ea6cea1485f567f04a767b724798ecaf45bd9635` | icon |
| `icons/icon48.png` | 271 | `cdff246afdd191bd047cb265700cb7595b864e0d52f9496d4de102d6a60d55a4` | icon |
| `manifest.json` | 1104 | `42b0d775210c671b9a732774dbecb257b3ca008302a16b9287c7aa9e7457a583` | manifest |
| `tests/core.test.mjs` | 4457 | `9e3f39098e91e0a0265581eccd32ed044ed5a0f1e2a971e7ac7ecc6257dcaad9` | no |
| `tests/e2e-connect.mjs` | 6794 | `8786618cd3da8cc24120f357c270a2fde6e340e3a451b190cc9e73e498e5fb7b` | no |
| `tests/e2e-resume.mjs` | 7237 | `00df405fd17b0674d2908dbefe6bd897e09deef1eb16279389e41dda13fdce6f` | no |
| `tests/e2e.mjs` | 10220 | `c86f9c04c99539eda7158a9bd81fbaf03b6c002f438b7c78fd9b3935b810228d` | no |
| `tests/mock/flow.html` | 13477 | `9baab09ae64f84f0842be32835c81b106f4bcad8cc321910be1624e51fdf6a4b` | no |
| `tests/mock/server.mjs` | 2644 | `b5655a5f6d0dc79ff1c8192fbd8fc5d7adb30c336491b32f3dbe9c554774a4e5` | no |
| `tests/pw.mjs` | 1046 | `ecfb24bfe58e2cc37596e0c3d243094588addea57eba6976d3cd2ae1e058f896` | no |
| `tests/ui-smoke.mjs` | 5541 | `24a787e2a037d27c5a0ee01d797a6ebfa1e8a8be551450e87bc186e22d611451` | no |

## Appendix B. API support (MDN browser-compat-data 8.1.12)

Each cell gives the first version with support.

| Feature used | Chrome | Firefox (desktop) | Firefox for Android |
|---|---|---|---|
| `background.service_worker` | 88 | **no** | **no** |
| `background.scripts` | MV2 only | 48 | 48 |
| `content_scripts.world` | 111 | 128 | 128 |
| `options_page` | ≤ 65 | 126 | 126 |
| `action`, `host_permissions`, `action.onClicked` | 88 | 109 | 109 |
| `permissions.scripting`, `scripting.executeScript` | 88 | 102 | 102 |
| `permissions.unlimitedStorage` | 20 | 56 | 56 |
| `downloads.download` / `onChanged` / `search` | 22 | 47 | 48, **removed in 79** |
| `downloads.download` `filename` / `conflictAction` | yes | yes | 48, **removed in 79** |
| `downloads.download` `saveAs` | yes | yes | **no** |
| `storage.local`, `storage.onChanged` | 19 | 45 | 48 |
| `runtime.getManifest` / `getURL` / `onMessage` / `sendMessage` | 22–26 | 45 | 48 |
| `tabs.create` / `update` / `sendMessage` | 4–20 | 45 | 54 |
| `tabs.query` | 16 | 45 | 85 (partial: may return a subset of tabs) |
| `runtime.sendNativeMessage` / `connectNative` | 29 | 50 | no (GeckoView: privileged extensions only, 68+) |

BCD records Firefox for Android (Fenix). GeckoView embedders can still provide `downloads` through `WebExtension.DownloadDelegate` (Option A).

## Appendix C. Reproducing this report

```sh
# From the repository root. The ZIP is in input/ (not committed).
sha256sum input/flow-extension.zip
python3 -I tools/extension_inspector/inspect_extension.py input/flow-extension.zip \
    --out work/extension-inspection/extracted \
    --json work/extension-inspection/report.json \
    --markdown work/extension-inspection/report.md
python3 -I tools/extension_inspector/test_inspect_extension.py
```

`work/` is ignored by git. Never commit extracted seller files.

## Appendix D. Sources

- MDN, [Chrome incompatibilities](https://developer.mozilla.org/en-US/docs/Mozilla/Add-ons/WebExtensions/Chrome_incompatibilities); [manifest `background`](https://developer.mozilla.org/docs/Mozilla/Add-ons/WebExtensions/manifest.json/background); [browser-compat-data](https://github.com/mdn/browser-compat-data) (npm 8.1.12)
- Mozilla [bug 1711570](https://bugzilla.mozilla.org/show_bug.cgi?id=1711570): promise support for `chrome.*` in MV3
- GeckoView: [Interacting with Web content and WebExtensions](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/consumer/web-extensions.html); [Managing extensions](https://firefox-source-docs.mozilla.org/mobile/android/geckoview/design/managing-extensions.html); [`WebExtensionController` javadoc](https://mozilla.github.io/geckoview/javadoc/mozilla-central/org/mozilla/geckoview/WebExtensionController.html)
- Mozilla support: [Add-on signing in Firefox for Android](https://support.mozilla.org/en-US/kb/add-signing-firefox-android); [Unsigned add-ons](https://support.mozilla.org/en-US/kb/unsigned-addons); [Extension signing (wiki)](https://wiki.mozilla.org/Add-ons/Extension_Signing); [Loading add-ons from file on Firefox for Android (forum)](https://discourse.mozilla.org/t/is-add-on-loading-from-file-possible-in-firefox-for-android-139-0-4/144353)
- Lemur: [Google Play listing](https://play.google.com/store/apps/details?id=com.lemurbrowser.exts); [AppBrain](https://www.appbrain.com/app/lemur-browser-web-extensions/com.lemurbrowser.exts); [Getting extensions to work on Lemur](https://extensionto.com/blog/getting-extensions-to-work-on-lemur-browser)
- Edge for Android extensions: [Android Authority](https://www.androidauthority.com/microsoft-edge-chrome-extensions-upgrade-3614551); [MobileSyrup](https://mobilesyrup.com/2025/03/17/microsoft-officially-adds-extensions-to-edge-for-android/)
- Kiwi discontinued: [Android Authority](https://androidauthority.com/kiwi-browser-shutting-down-3519510)
- Chrome for Android extensions (experimental build): [Android Authority](https://www.androidauthority.com/try-new-chrome-for-android-with-extensions-3569268)
- Google Flow on Android: [Flow Help](https://support.google.com/flow/answer/16353333?hl=en&co=GENIE.Platform%3DAndroid)
- Google sign-in in embedded browsers: [Google Developers Blog](https://developers.googleblog.com/2021/06/upcoming-security-changes-to-googles-oauth-2.0-authorization-endpoint.html); [Google Account Help](https://support.google.com/accounts/answer/7675428)
- [Google Terms of Service](https://policies.google.com/terms)
