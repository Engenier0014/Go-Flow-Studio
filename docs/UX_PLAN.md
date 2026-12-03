# Go-Flow Studio — Design and layout plan

| | |
|---|---|
| Status | Approved direction from the user's feedback on the first phone build (2026-12-03) |
| Replaces | The plum Phase 1 look and its dashboard-style screens |
| References | (A) the glass "AI video" mockup: stacked hero cards, slide-to-start, prompt card, video board. (B) the teal-blue streaming-app mockup: deep blue-teal backdrop, poster carousel, outlined chips, floating icon dock. Both stay out of the repository. |

## 1. What the first phone build taught us

| Feedback | Cause | Answer in this plan |
|---|---|---|
| "Motion is slow" | The hero art animated in an endless 14 s loop; every glass panel re-blurred on every frame; the APK was an unoptimised debug build | No idle animations, glass without per-frame blur on ordinary phones, short transitions, an R8-optimised build (§6) |
| "The slide button does not work" | The "Create New Video" pill only reacted to taps, although its chevrons invite a slide | A real slide-to-create control: drag the knob, or tap; both open the New Video screen (§4.1) |
| "Make it sky blue" | Plum palette | The Sky palette (§3) |
| "Not like the reference" | Text-heavy status lists, drawn art instead of imagery, a generic list layout | Image-led screens, poster cards, chips, circular glass controls, a video board (§4) |
| "The browser opens outside the app" | Phase 1 handed Flow to Lemur | Google Flow runs inside the app with an embedded engine (§5) |

## 2. Principles

1. **One job per screen.** Home starts videos, Studio runs productions, Browser generates, Library stores, Settings connects.
2. **Imagery first, text second.** Large rounded images and posters carry the screens, as in both references. Long explanations live in sheets.
3. **The pipeline is the product.** Every project shows where it is in the 11-step production pipeline and what it needs next.
4. **Honest states, quietly shown.** Real checks only (`StatusRules`), summarised in one compact card; details on demand.
5. **Fast on a 6 GB budget phone.** Nothing animates unless the user touches it or work is running.

## 3. Visual language: Sky

| Role | Value | Use |
|---|---|---|
| Backdrop | Deep ocean gradient `#114A68` → `#0B3350` → `#061B2C` | Every screen |
| Glows | Sky `#4FC3F7`, azure `#2F86D8`, aqua `#53D6DF`, ice `#CFEFFF` | Soft light behind the glass, strongest at the top |
| Glass | Smoked blue-teal tint, 1 dp luminous edge, top sheen | Cards, chips, dock, sheets |
| Primary | White `#F6FBFF` with ink `#062235` | The one main action, selected chips and the selected dock item (as in both references) |
| Accent | Sky `#7DD3FC`, aqua `#67E8F9`, ice `#BAE6FD` | Highlights, the brand gradient, progress |
| Text | `#F3F9FF` / `#CFE2F1` / `#A9C7DB` | Primary / secondary / tertiary, checked by `ContrastTest` |
| Status | Emerald `#5EE0A8`, amber `#F7C873`, coral `#FF9E8C`, sky `#8FD8FF`, mist `#A8C3D6` | Always with a word, never colour alone |

Shapes: 28 dp cards, 34 dp hero cards, pills for chips and buttons, circles for icon buttons.
Type: Urbanist; light display weights with one bold word, as in reference A ("Imagine it. We'll **create** it.").

## 4. Screens

### Navigation

Floating glass dock with five circular items: **Home · Studio · Browser · Library · Settings** (master prompt §3).
The selected item becomes a white pill with its icon and label; the others are icons with spoken labels.
Full-screen flows (New Video, Project, component gallery) hide the dock and use a back button, like reference A.

### 4.1 Home: start a video in one gesture

| # | Block | Content | Feature |
|---|---|---|---|
| 1 | Header | Brand, greeting, notifications, account | §3 header |
| 2 | Style deck | Three stacked image cards, one per built-in editing profile (Little Melody World, Islamic & Quran, Cinematic Storytelling). Swipe to change; tap to start with it. | §3 hero, §8 profiles |
| 3 | Headline | "Imagine it. We'll create it." and the supporting line | §3 hero |
| 4 | Slide to create | Knob with an arrow, "Create New Video", chevrons. Drag to the end, or tap. Opens New Video with the front style chosen. | §3 main button |
| 5 | Continue | Recent projects as poster cards: cover, name, date, stage, progress from the real project state | §3 recent projects |
| 6 | Production readiness | One card: "n of 6 ready" with six small icons. Tap for the full list and the seven browser indicators. | §3 status, §4 indicators |

### 4.2 New Video: describe it, then create (reference A, screen 2)

1. Back · "New video".
2. Style chips: the three profiles, or no profile.
3. **Prompt card**: "Your idea" in a large text area, tap-to-insert examples, reference images as rounded thumbnails.
4. **Details card**: format (16:9, 9:16, 1:1), length (30 s, 1, 3, 5 min), language, optional title.
5. Dock: **+** adds reference images (system photo picker, copied into the project), **mic** dictates the idea (system speech input), white **✦** creates the project.

The project is saved immediately as a Draft. Planning with the AI Director starts from the project once a provider is configured (Phase 5).

### 4.3 Project: the video board (reference A, screen 3)

1. Back · project name · menu (rename, duplicate, delete).
2. Preview in the project's format, with stage, length and format chips.
3. **Pipeline rail**: Plan → Script → Storyboard → References → Images → Videos → Voice → Edit → Render → Check → Deliver. The current step glows; each step opens a sheet with what it does, what it needs and its phase.
4. **Next step card**: the one thing to do now, or what is missing (for example "Connect an AI provider").
5. **Scenes strip**: scene cards once a storyboard exists; until then an explanation.
6. Details: idea, style, language, created and updated.

### 4.4 Studio: run productions (reference B, home)

1. "Studio", new-project button.
2. Filter chips: All, Drafts, In production, Needs approval, Delivered (real filters over project states).
3. Projects as a poster carousel; empty state with a create button.
4. Production desk tiles: Approval Center, Editing profiles, Timeline, Render queue, Quality check, Delivery packages. Tiles for later phases are dimmed, show their phase and explain themselves.

### 4.5 Browser: Google Flow inside Go-Flow

1. Glass address bar: back, page address with a lock, reload, menu (desktop site, open in Lemur instead, clear browsing data).
2. The page, full width.
3. Readiness strip: engine, Flow loaded, signed in, extension; tap for all seven indicators.
4. Files Flow downloads are saved into Go-Flow (Library › Downloads), not the phone's Download folder.

### 4.6 Library

Search, filter chips, sort; real items (projects, downloads) as image tiles; empty categories show what will fill them.

### 4.7 Settings

Production connections (AI Director, Browser & extensions, ElevenLabs, Cloud rendering), Appearance (glass blur, motion), Storage, Privacy, About and licences, component gallery.

## 5. The in-app browser

| Step | What | Verified by |
|---|---|---|
| 1 (this build) | GeckoView (Mozilla's engine) embedded in the Browser tab: Flow opens inside the app, desktop-site switch, back and forward, downloads captured into the app. Lemur stays as a fallback. | The user, on the phone: page loads, Google sign-in completes, one manual generation, one download (tests G1–G3) |
| 2 | Load the adapted copy of the seller's extension as a built-in extension (manifest-only changes M1–M3, recorded). Show its permissions and ask for approval first. App-managed tabs for its dashboard. | Tests G4–G8 |
| 3 | Go-Flow sends scene prompts and receives each download with its scene ID. Needs either the extension's own interface or a small bridge added to the adapted copy (a code change: seller's permission and a change record first). | Tests to be written |

The app controls the browser fully (pages, navigation, desktop mode, downloads, load state). It never reads cookies, passwords or tokens, and sign-in happens only on Google's own page.
If Google blocks sign-in inside the embedded engine, step 1 fails and Lemur (outside the app) remains the route.

## 6. Motion and performance

- Tab change 180 ms fade; full-screen flows 220 ms slide; press feedback is a quick spring.
- Swipes follow the finger; releases settle with springs.
- No animation runs while nothing happens. Spinners only while work is running. Reduced motion removes movement.
- Glass is a tint, sheen and edge over a static backdrop. Real-time blur is used only where it adds something and only on capable phones (Settings → Glass blur: Auto, On, Off).
- Phone builds are R8-optimised and non-debuggable, so Compose runs at full speed and its baseline profiles are installed.

## 7. Phasing

| Phase | Screens and features |
|---|---|
| Now | Sky design, Home, New Video, Project, Studio projects, Library, Settings; projects saved on the phone; Browser step 1 |
| 3 | Browser steps 2–3, extension import and approval |
| 4 | Editing profile manager |
| 5 | AI Director: plan, script, storyboard, approvals |
| 6 | Generation queue and downloads matched to scenes |
| 7 | Voice, timeline (simple and detailed views), Editing Brain |
| 8 | Rendering and quality control |
| 9 | Delivery package and final QA |
