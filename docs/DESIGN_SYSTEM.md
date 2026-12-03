# Go-Flow Studio — Design system

| | |
|---|---|
| Module | `:core:designsystem` (`com.goflowstudio.core.designsystem`) |
| Visual direction | The glassmorphism reference mockup supplied by the user: deep plum backdrop, soft rose and peach glows, frosted glass panels, pearl highlights, rounded everything. The image is kept out of the repository while it is public. |
| Review page | **Settings → Component gallery** shows every component in every state |
| Verified | Robolectric screenshots of every screen (`ScreenshotTest`), WCAG contrast arithmetic (`ContrastTest`) |
| Not verified | Real-time blur, frame rate and TalkBack on a physical phone (see §7) |

## 1. Principles

1. **The approved look, not a stock Material dashboard.** Material 3 is used only underneath (sheets, text fields, ripples). Every visible surface is a Go-Flow component.
2. **Honest states.** A status is shown as connected, ready or running only after a real check succeeded. Every status pairs colour with a text label and a distinct dot shape.
3. **Readable glass.** Glass is tinted until text passes WCAG contrast over the brightest part of the backdrop, with blur on or off.
4. **Cheap by default.** The backdrop is static and blur is used only where content can scroll beneath glass. The app works the same without blur.

## 2. Tokens

### Colour (`theme/Color.kt`)

| Role | Value | Use |
|---|---|---|
| Background | `#1B1928`, gradient `#3B2B52` → `#241F36` → `#14131D` | Ambient backdrop, with rose `#9C5089`, peach `#E29A86`, violet and indigo glows and fine grain |
| Text primary / secondary / tertiary | `#F7F4FC` / `#DCD4E9` / `#C2B9D5` | Titles / body / hints |
| Primary (pearl) and on-primary (ink) | `#F6F3FB` / `#211A2D` | The one main action on a screen, selected chips and navigation items |
| Accent | Lavender `#C9BDF4`, violet `#9479E0`, pink `#EBA6CD`, peach `#F6BEA2` | Icons, highlights, the brand gradient |
| Status | Success `#6FD7A9`, warning `#F2C077`, critical `#F7978A`, active `#A9BCFF`, neutral `#BCB2D0` | Status dots and banners, always with a label |

### Glass tones

Each tone is one recipe: a tint over the blurred backdrop, an opaque **fallback** used when blur is off, a top-to-bottom sheen and a 1 dp luminous edge that is brighter at the top.

| Tone | Used for | Tint | Fallback | Blur radius |
|---|---|---|---|---|
| Subtle | Chips, icon tiles, small controls | 50 % | 78 % | 16 dp |
| Regular | Cards | 54 % | 84 % | 22 dp |
| Raised | Sheets, dialogs, banners | 68 % | 96 % | 30 dp |
| Chrome | Top bar, bottom navigation | 60 % | 98 % | 28 dp |

Chrome's fallback is nearly opaque because content scrolls under the bars: anything lighter lets text ghost through when blur is off.

### Typography (`theme/Type.kt`)

Urbanist, one variable font file (SIL Open Font License 1.1; the licence ships in the APK at `assets/licenses/urbanist-OFL.txt` and is listed under **Settings → Open-source licences**).

| Style | Size / line height | Weight |
|---|---|---|
| hero | 40 / 44 sp | Light |
| display | 34 / 40 sp | Light |
| headline | 24 / 30 sp | SemiBold |
| title | 19 / 24 sp | SemiBold |
| titleSmall | 16 / 21 sp | SemiBold |
| bodyLarge / body / bodySmall | 16 / 23, 14 / 20, 13 / 18 sp | Medium |
| label / labelSmall | 15 / 20, 12 / 16 sp | SemiBold |
| overline | 11 / 14 sp, tracked | Bold |

### Spacing, shape and size (`theme/Dimens.kt`)

- Spacing on a 4 dp grid: 2, 4, 8, 12, 16, 20, 24, 32, 44 dp. Screens use 20 dp side padding.
- Corner radii: 12 (small), 18 (medium), 26 (large), 32 dp (extra large), plus pills.
- Touch targets are at least 48 dp.

## 3. Glass rendering

- **Library.** [Haze](https://github.com/chrisbanes/haze) 2.2.0 (`haze`, `haze-blur`), Apache 2.0.
- **Layering.** `GlassBackdrop` is the root of the app. Its static plum background is glass source 0, and each screen's scrolling list is source 1 (`glassContentSource`). Cards inside the list blur only the background. The top bar and bottom navigation sit outside both sources, so they blur the background **and** the content scrolling beneath them.
- **When blur runs.** Only on Android 12+ (`RenderEffect`). Settings → Glass blur offers Auto, On and Off; Auto skips low-RAM devices. Without blur every surface draws its tone's fallback fill, so contrast does not drop.
- **Sheets and dialogs do not blur.** They are separate windows over a dark scrim. A blur there would cost GPU time for almost no visible change, and glass inside them would sample the screen behind the overlay instead of the overlay. `NoBackdropBlur` turns blur off for everything inside them.
- **Static backdrop.** The background never animates, so glass never has to re-blur every frame.

## 4. Components (`component/`)

| Component | Notes |
|---|---|
| `GlassScreen`, `GlassScreenHeader`, `GlassTopBar` | Scrolling screen with a top bar that turns to glass and shows the title once the header scrolls away; handles system-bar insets |
| `GlassBottomNavigation` | Floating glass bar; the selected item gets a pearl pill; `selectableGroup` semantics |
| `GlassButton` | Primary (pearl), Secondary (glass), Ghost (text). Disabled primary becomes a faint pearl outline with light text; loading shows a spinner and announces "Working" |
| `GlassActionPill` | The hero call to action ("Create New Video") |
| `GlassIconButton`, `GlassFloatingActionButton` | Round glass or pearl buttons, optional badge |
| `GlassCard`, `GlassImageCard`, `GlassVideoCard`, `GlassIconTile` | Glass panels; clickable cards press-scale and announce their action |
| `GlassChip`, `GlassSegmentedControl` | Filters and exclusive choices; pearl when selected |
| `GlassTextField` | Search and prompt input with a clear button |
| `GlassStatusIndicator`, `StatusDot` | Status pill: coloured dot and label. Active states pulse, checks spin, "Not verified" is a hollow ring and "Planned" a dashed ring |
| `GlassStatusRow` | Title with its status pill on one line and the detail below at full width, so long explanations wrap cleanly. Used on Home, Browser, Studio and Settings |
| `GlassSettingsItem`, `GlassDivider`, `GlassSectionHeader` | Lists inside cards; section headers with an optional action pill |
| `GlassProgressIndicator`, `GlassSpinner` | Determinate and indeterminate progress |
| `GlassEmptyState`, `GlassLoadingState`, `GlassErrorState`, `GlassBanner` | Every screen state; banners announce politely (live region) and keep their action at the end |
| `GlassBottomSheet`, `GlassDialog`, `SheetParagraph`, `SheetBullet`, `SheetFact` | Fully expanded sheets with a close button; confirmation dialogs |
| `BrandMark`, `BrandWordmark` (`brand/`) | Gradient ring with a play mark; the same artwork as the launcher icon |
| `GoFlowIcons` (`icon/`) | Line icons drawn as vectors in one consistent 1.6 stroke, no icon font |

## 5. Accessibility

- **Contrast.** `ContrastTest` composites every glass tone over the brightest backdrop, with blur on and off, and checks WCAG ratios:

  | Pair | Minimum |
  |---|---|
  | Primary text on Subtle, Regular, Raised or Chrome glass | 7 : 1 |
  | Secondary, tertiary and accent text on glass | 4.5 : 1 |
  | Primary and secondary text on the bare background | 4.5 : 1 |
  | Label inside a status pill | 4.5 : 1 |
  | Status dot against its glass | 3 : 1 |
  | Ink on a pearl button | 7 : 1 |

- **Not by colour alone.** Status pills always carry a word, and each kind of state has its own dot shape.
- **Screen readers.** Each status row is read as one item: "title, Status: …, detail". Clickable rows announce their action ("Show details"). Screen titles are headings, sheets and dialogs set a pane title, and banners are live regions.
- **Motion.** Settings → Motion follows the system "Remove animations" setting or forces Reduced. Reduced motion stops pulsing dots, press scaling and screen cross-fades.
- **Touch.** Targets are at least 48 dp and the bottom bar respects gesture-navigation insets.
- **Font scaling.** Text wraps instead of being cut off; Library tiles grow with their text.

## 6. Adding a component

1. Build it from `Modifier.glass` or `GlassSurface`, using tokens only.
2. Give it real semantics: a role, a state description and a click label where relevant.
3. Add it to the component gallery, then run `./gradlew :app:testDebugUnitTest --tests '*ScreenshotTest*'` and review `app/build/outputs/roborazzi/`.
4. If it puts text on a new background, extend `ContrastTest`.

## 7. Known limits

- **Blur has not been seen on a phone.** Robolectric renders blur only approximately. Its look and its frame rate must be checked on the target phone (Android 14).
- **TalkBack has not been tried on a device.** Semantics are covered by the Compose tests.
- **Platform ripples freeze in Robolectric screenshots.** Their exit animation runs on the render thread, which Robolectric does not drive. Screenshot tests click through the semantics action for this reason; behaviour tests use real touch input.
