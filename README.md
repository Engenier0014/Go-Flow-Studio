# Go-Flow Studio

An Android app for producing AI videos with approval at every step: plan the story, generate scenes in Google Flow through a browser extension, collect and validate the results, add voice-over, edit, render and prepare a delivery package. The app never publishes anything itself.

## Status

| Phase | State |
|---|---|
| 0 — Audit and extension compatibility | Done: [project audit](docs/PROJECT_AUDIT.md), [extension compatibility report](docs/EXTENSION_COMPATIBILITY_REPORT.md) |
| 1 — Design system and main screens | Done: glass design system, Home, Studio, Browser, Library, Settings. Builds and passes 77 tests; **not yet run on a phone**. |
| 2 onward | Projects, browser integration, AI Director, generation, voice-over, editing, rendering, delivery |

What the Phase 1 app does for real: it checks whether the phone is online and whether Lemur Browser is installed, opens Google Flow in Lemur (or the Play Store listing to install it), saves appearance settings, and measures and clears its cache. Every other component is shown as not configured, not verified or planned, with the phase that adds it. Nothing is shown as connected or ready without a real check.

## Documentation

- [Architecture](docs/ARCHITECTURE.md): modules, status model, file-exchange contract, decisions
- [Design system](docs/DESIGN_SYSTEM.md): tokens, glass rendering, components, accessibility
- [Build status](docs/BUILD_STATUS.md): toolchain, tests, how to build, known gaps

## Build

Needs JDK 17 or newer and the Android SDK (compile SDK 37.2).

```sh
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest      # behaviour and screenshot tests (Robolectric)
```

See [BUILD_STATUS.md](docs/BUILD_STATUS.md) for every test command.

## Repository rules

- The seller's extension and any copy or adaptation of it are never committed (`input/` is ignored). Its checksum is recorded in [input/README.md](input/README.md).
- No API keys, passwords, tokens or keystores in the repository.
- Go-Flow never asks for Google passwords, one-time codes, cookies or tokens.
