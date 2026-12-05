# 0.4.3: the app's screens in the icon's colours

Scope: the app's own screens only (home and gallery, settings, onboarding, tasks, focus setup, widget add and edit sheets, dialogs, the notification strip's in-app preview). **The dock and every template stay pure black** (OLED, burn-in). Nothing in a template changes in this build.

Tokens: `AuraDockUi` in `ui/theme/Color.kt` (palette literals `IconPeach` and `IconFrost` are in `AuraDockPalette`). No colour literal outside `ui/theme/`.

## Where the colours come from

Sampled from `docs/design/icon/` (ic_background.png and ic_foreground.png):

| Seen in the icon | Value | Used for |
|---|---|---|
| Background, darkest to mid | #020102 to #291E1C, specified as #0E0D0C to #1C1A17 | `SurfaceBase`, `SurfaceRaised` |
| Symbol's cream-white | about #F0F0E0 (cream #FEFFED) | text (the dock's tones) |
| Symbol's peach edge light | about #F0D0B0 | `IconPeach`, the hairline |
| Red dot and glow | coral #FF5A4E / #FF8F86 | `AccentCoral`, `AccentCoralLight`, `AuraTint` |
| Top-right sheen | warm peach, #D3B59D at its brightest | the aura's cream core |

## Roles

| Token | Value | Role |
|---|---|---|
| `SurfaceBase` | #0E0D0C | every screen's background. Never #121212 or a neutral grey |
| `SurfaceRaised` | #1C1A17 | a sheet or pinned bar that is not frosted |
| `FrostedFill` | #26211D at 62% | the fill of a card, row group, sheet or dialog (API 31+, over a blurred background layer) |
| `FrostedFillNoBlur` | #26211D at 82% | the same on API 26 to 30, where there is no blur |
| `Hairline` | #F0D0B0 at 16%, 1 dp | the edge of every frosted surface |
| `TextPrimary` / `TextSecondary` / `TextTertiary` | #F2F1EA / #E4E3DC / #D2D1CA | the dock's day tones |
| `AccentCoral` / `AccentCoralLight` | #FF5A4E / #FF8F86 | the primary action, an active toggle, a selection, a focus ring: **nothing else** |
| `OnAccent` | #0E0D0C | text and icons on a coral fill |
| `AuraTint` | #FF8F86 at 14% | the glow behind a header or hero |
| `AuraIntensity` | 0.35 | the `AuraGlow` intensity on those screens |
| `FrostedRadius` | 28 dp | corner radius of a frosted surface (the app's shared radius) |

## Rules

1. **Warm charcoal, not grey.** No flat #121212, no grey cards.
2. **Frosted surface** = translucent fill + 1 dp `Hairline` + `FrostedRadius`. No heavy shadows (none, or a very soft one at most 8% alpha).
3. **Blur only where it is cheap.** Blur one *static* background layer behind the surfaces (`Modifier.blur`, or a `RenderEffect`, API 31+). On API 26 to 30 use `FrostedFillNoBlur` and no blur. **Never blur a scrolling list, an animating layer or the content itself.**
4. **Aura is subtle.** At most one `AuraGlow` per screen, behind the header or hero, at `AuraIntensity`, with `AuraTint` colours. **Static** (not animating) on list screens; it may drift only on a screen with nothing to scroll (onboarding, the empty state). It is **off** with Android's "Remove animations", in red night mode, and when the battery saver is on.
5. **Coral is sparing.** A screen has at most one coral fill (its primary action). Selected states, toggles and focus rings use coral as a stroke or a small fill. Body text and icons are never coral, except the dock's existing accents inside previews of the dock.
6. **Text** is cream: primary for titles and values, secondary for body, tertiary for captions and hints. Never below tertiary on a frosted surface.
7. **Motion** uses `docs/design/MOTION_STUDY.md` and `AuraDockMotion` tokens. No bounce. The frosted surfaces do not animate their blur.
8. **Dock previews inside the app** (gallery thumbnails, the dashboard's dock card) stay pure black: they show the dock as it is.

## Contrast (WCAG 2.x), computed 5 December 2026

The frosted fill over `SurfaceBase` composites to about #1D1917; over the aura tint it is about #2A201D (the worst case).

| Text on | `TextPrimary` | `TextSecondary` | `TextTertiary` | Needs |
|---|---|---|---|---|
| `SurfaceBase` | 17.1 | 15.1 | 12.7 | 4.5 (AA) |
| `FrostedFill` | 15.4 | 13.6 | 11.4 | 4.5 |
| `FrostedFill` over `AuraTint` | 14.0 | 12.3 | 10.4 | 4.5 |

| Pair | Ratio | Needs |
|---|---|---|
| `AccentCoral` on `FrostedFill` (a coral stroke, icon or large text) | 5.7 | 3 (UI) |
| `OnAccent` on `AccentCoral` (button label) | 6.3 | 4.5 |
| `OnAccent` on `AccentCoralLight` | 8.8 | 4.5 |

Every pair passes AA with room to spare. The `Hairline` is decorative (not a required contrast).

## Checks for every screen (when applied)

- Before and after screenshots in `docs/specs/0.4.3/ui/before` and `ui/after`, at the default font scale and 1.3x, with and without "Remove animations".
- API 26 to 30 fallback screenshot (no blur, `FrostedFillNoBlur`).
- No screen keeps the old grey look; grep for `0xFF121212` and the old card colours outside `ui/theme/`.
- The release build still passes R8.
