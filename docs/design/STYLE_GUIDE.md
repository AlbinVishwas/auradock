# AuraDock style guide

Source of truth for how the app looks. Transcribed from the style-guide frame of the Claude Design handoff (`docs/design/handoff/claude-design-v1/project/StyleGuide.dc.html`, handoff v1) and, for what that frame does not say, from the screen frames beside it. If the frames and this file ever differ, the frames win; the older `AuraDock-style-guide.pdf` is superseded by them.
Tokens live in `app/src/main/java/com/auradock/ui/theme/` (see [../DESIGN.md](../DESIGN.md)).

*Two quiet colours, one loud. Flat black, big type, nothing extra.*

## Colour

| Name | Hex | Token (`AuraDockColors`) | Use |
|---|---|---|---|
| Black | `#000000` | `Background` | Ground |
| Card | `#161616` | `Surface` | Cards |
| Sheet | `#1C1C1E` | `SurfaceRaised` | Bottom sheets |
| Field | `#262626` | `Field` | Chips, text fields |
| Inactive | `#3A3A3A` | `Inactive` | Off states |
| Outline | `#5C5C5C` | `Outline` | Empty checkboxes, rings |
| Tertiary | `#8A8A8A` | `Tertiary` | Done items |
| Secondary | `#A3A3A3` | `OnSurfaceVariant` | Secondary text |
| White | `#FFFFFF` | `OnBackground` | Primary text |
| Quiet pill | `#2E2E2E` | `QuietPill` | Secondary buttons |
| **Accent** | `#FEFFED` | `Accent` (text on it: `OnAccent`, black) | The app's accent. The one filled action per screen (Dock now, Save, Continue), toggles, checkboxes, selected states, overdue items, badges. Never decorative. |
| **Coral** | `#FF5A4E` + `#FF8F86` | `Coral`, `CoralLight` | Dock templates only: the default colourway of the Bold clock (see Bold clock below for the other presets). Never in the app's own UI. Template thumbnails in the app are dock renders, so they may show coral. The logo's coral dot is the one brand exception. |

### Dock text

The dock's text is warm near-white, not grey (B10). Day is the lit dock; night steps every tone down for OLED. The dim greys
(`Outline`, `Inactive`, `HeldCaption`, `DockLineDone`, `DimLabel`) stay as they are: they are states, not text.

| Name | Hex | Token (`AuraDockColors`) | Use |
|---|---|---|---|
| Dock text primary, day | `#F2F1EA` | `DockTextPrimaryDay` (`DockText`) | Main dock line: the weekday, the task title, the temperature, the split widgets' main figures |
| Dock text secondary, day | `#E4E3DC` | `DockTextSecondaryDay` (`DockSecondary`, `DockLine`) | Second line: a date, a condition, a time column, the morning intention and meeting lines |
| Dock text tertiary, day | `#D2D1CA` | `DockTextTertiaryDay` (`DockLabel`, `StripText`) | Labels, captions, the notification strip, done items on the dock |
| Dock text primary, night | `#C4C3BC` | `DockTextPrimaryNight` | Main line at night (Split and World docks) |
| Dock text secondary, night | `#AEADA6` | `DockTextSecondaryNight` | Second line at night |
| Dock text tertiary, night | `#9A9993` | `DockTextTertiaryNight` | Labels at night |

### Face accents and the Solar sky (StandBy Build 2)

Every clock face has its own accent, one of the eleven edit-mode colours (`BoldPalette`), Coral until the user picks one. Bold uses its two-tone
colourway; Digital its digits, weekday and alarm icon; Analog its second hand; Classic its weekday; Focus its digits; World its home dot and label;
Minimal and Productivity their colon, only once an accent has been picked. Split keeps its own tones.

| Sky | Top | Bottom | Token |
|---|---|---|---|
| Dawn | peach `#FFB48C` | lilac `#A48BD6` | `SolarDawnTop`, `SolarDawnBottom` |
| Day | lime `#A6D64B` | cyan `#2EB3CF` | `SolarDayTop`, `SolarDayBottom` |
| Dusk | coral `#FF7A5C` | violet `#5B3FA8` | `SolarDuskTop`, `SolarDuskBottom` |
| Night | deep blue `#0C1838` | black | `SolarNightTop`, `SolarNightBottom` |

## Type

| Role | Face | Spec | Token (`AuraDockTypography`) |
|---|---|---|---|
| Bold clock digits | Fredoka Bold (700, its heaviest) | Only the Bold clock (StandBy Build 1: rounded display digits). Leaning, 80% opacity, screen blend, laid out by glyph ink (see below) | `AuraDockTypography.BoldDigits`, `FredokaFamily` (drawn in `BoldClock`) |
| Display numbers | Host Grotesk ExtraBold / Bold | Everywhere else a big number or date shows on the dock: Classic's day number and weekday, temperatures, the Minimal and Productivity clocks and the clock widget | `DisplayGrotesk` (`DockDayNumber`, `DockTemperature`, `ClockDisplay`, ...) |
| Digital digits | Oswald Light | StandBy Build 2's Digital face: tall, thin, condensed, about 75% of the height, in the face's accent (Barlow Condensed is not bundled) | `DigitalDigits`; column `DigitalDate`, `DigitalTemperature`, `DigitalAlarm` |
| Analog numerals | Fredoka Medium | 1 to 12 on the Analog dial, sized from the dial | `AnalogNumeral` |
| Solar time | Host Grotesk Light | Huge, thin, centred, near-white at 70% | `SolarTime` |
| Title | Mona Sans ExtraBold | 32–36 / 1.1 | `ScreenTitle` (34), `StepTitle` (32), `Greeting` (40), `WelcomeTitle` (48) |
| Section | Mona Sans Bold | 22 | `Section` |
| Button and numbers | Mona Sans Bold | 18 | `Button` |
| Body | Inter Medium | 16 / 1.4 | `Body` |
| Secondary | Inter Regular | 15, `#A3A3A3` | `Secondary` |
| Caption | Inter Medium | 13 | `Caption` |

Sentence case everywhere. No Apple fonts. Few words, big type. Mona Sans, Host Grotesk (heaviest weight ExtraBold), Fredoka, Inter and Oswald (SIL OFL) are bundled in `res/font/`; their licences are in `docs/licenses/`.

## Components

- **Primary pill**: 56 dp high, accent fill, black text. One per screen. **Quiet pill**: `#2E2E2E`. **Text button**: grey.
- **Task rows**: empty, overdue and done. Done rows sink to the bottom.
- **Toggles and checkboxes**: on, off, selected, empty, dimmed (picker limit reached).
- **Permission card**: icon, title, one-line reason, Allow pill. Shows Allowed / Not allowed.
- **Chips and badges**: app icons sit in 28 dp rounded tiles (real app icons in the build); "In use" badge, outlined, with a check.

## Shape and spacing

Cards 24 dp radius, sheets 28 dp top radius, pills fully rounded. 4 dp grid, 20 dp screen margins, 48 dp touch targets.
Rows inside a screen (permission rows, the Setup link, the dashboard's nav tiles, the facts card) are 20 dp, as the handoff's screen frames draw them; fields and the time row in a sheet are 16 dp.
Flat: no shadows, gradients, glows or blur surfaces.

## Motion

Calm and physical. Springs settle without overshoot. Nothing bouncy.

- **Sheets and cards**: `pageSpring()`, damping 1, stiffness 400 (no overshoot). The scrim fades to 60% black. Drag to dismiss follows the finger 1:1. Built in `ui/components/AuraSheet.kt` (Material's sheet cannot take a custom spring).
- **Blur to focus** (new content): blur 12 to 0, opacity 0 to 1, 4 dp rise, 260 ms, ease cubic(0.2, 0, 0, 1). Lists stagger 40 ms.
- **Dock now morph**: the pill expands into the full screen (container transform, 450 ms emphasized). The thumbnail clock scales into the dock clock. System bars hide at 60% (not built: the bars hide when the dock opens).
- **Task tick**: circle fills 120 ms, strike-through draws left to right 220 ms, text fades to `#8A8A8A`. After 600 ms the row eases to the bottom, with a light haptic tick (the delayed move and the tick are not built: the row moves at once).
- **Carousels**: snap on `pageSpring()`, started with the fling velocity, so a fast flick carries on past a short one. Neighbours scale and dim with their position in the scroll, not at a fixed 88% and 40%.
- **Dock clock**: the digits that change roll up one slot in 320 ms (`MinuteRoll`, `EasingStandBy`; no fade or scale): on Bold across the clock's whole area, on the other clocks inside the time's own line. This replaces the old 300 ms blur crossfade.
- **Motion source**: the values and reasoning are in [MOTION_STUDY.md](MOTION_STUDY.md) (frame study of the StandBy reference); the tokens are in `ui/theme/Motion.kt`. A notification strip rises 12 dp while the Bold clock refits to the area above it. The clock drifts up to 3 dp a minute for burn-in (built as a slow ±4 dp drift).

## App icon

A glass desk clock on a stand (screen outline, two hands, a coral hub) in warm cream, lit from the top right, on a warm charcoal ground. The icon since 0.4.4 is the blue one, in `docs/design/icon/blue/`; the description above is the coral set. Its sources, in `docs/design/icon/coral/`, all 1024 x 1024 unless noted; never redraw or restyle them, regenerate the Android files from them.

| Layer | Source | In the app |
|---|---|---|
| Background | `ic_background.png`: charcoal gradient, edge to edge, no alpha | `mipmap-*dpi/ic_launcher_background.webp` |
| Foreground | `ic_foreground.png`: the clock and its glow on transparent, centred in the safe zone | `mipmap-*dpi/ic_launcher_foreground.webp`; full size as `drawable-nodpi/ic_splash_icon.webp` |
| Monochrome | `ic_monochrome.png`: white outline on transparent, for themed icons | `mipmap-*dpi/ic_launcher_monochrome.webp` |
| Play Store | `playstore_512.png` (512 x 512, square, no alpha) | `docs/store/assets/playstore-icon-512.png`; also the source of the legacy icons and the site icons |
| Preview | `icon_preview.png` | Reference only, not shipped |

`mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml` are the `<adaptive-icon>` (background, foreground, monochrome). Below API 26 the app uses `ic_launcher.webp` (the Play Store art) and `ic_launcher_round.webp` (the same, circle-masked) at 48 dp: 48, 72, 96, 144, 192 px.

**Colours** (sampled from the sources)
- Background gradient: near black `#020102` at the bottom left, through `#372825` in the middle, to a warm tan glow (`#BDA08E` to `#DDC3AE`) at the top right.
- Symbol: cream `#FEF4E4` (screen rim, hands, stand) with a coral hub (`#F47862`, from the brand coral `#FF5A4E`). This is not the app accent cream `#FEFFED`; the two are never swapped.
- Splash background: `#0E0D0C` (`@color/splash_background` in `res/values/colors.xml`), the dark end of the charcoal, so the splash meets the icon without a visible edge.

**Safe zone and mapping.** A layer is 108 dp; the launcher shows the inner 72 dp and a mask can cut to 66 dp. The 1024 canvas is mapped 1:1 onto the 108 dp layer (a plain resize of the whole canvas to 108, 162, 216, 324, 432 px for mdpi to xxxhdpi, lossless WebP). Never crop, pad, inset, rescale or recentre the symbol: it is already centred and sized for the safe zone. The foreground and monochrome keep their alpha. The splash uses the same foreground at full size: Android 12+ masks it to a circle about 2/3 of 240 dp, and the safe zone fits inside it.

**Monochrome and themed icons.** Android 13+ tints `ic_launcher_monochrome` with the wallpaper colours and ignores the background layer. It is white on transparent; do not add colour or a fill.

**Notification icon** (`res/drawable/ic_stat_auradock.xml`). 24 dp, one flat white, drawn in strokes of 1.5: a rounded screen, two hands, a stem and a base, simplified from `ic_monochrome.png`. The system tints it. Used by the dock watcher's foreground service and task reminders (`@color/notification_icon` is its only colour). No glow, no hub, no second colour.

**Do**
- Show the foreground on the charcoal background (or the full icon) wherever it appears.
- Keep the icon free of text; the name goes beside it.
- Regenerate every density from the 1024 sources when anything changes.

**Don't**
- Recolour the layers, or swap the coral hub for the accent.
- Rescale, crop, move or add padding to a layer.
- Add text, a badge or a frame.
- Use the foreground on a light background without the charcoal tile (its glow and cream strokes disappear).
- Use the notification icon at any size other than a status-bar icon.

## Aura

The aura is a soft glow of coral (`#FF5A4E` to `#FF8F86`), warm amber (`#FFB067`) and cream (`#FEFFED`) on black. No purple. It is the one exception to the flat rule above.

It is drawn by one component, `AuraGlow` (`ui/aura/`). On Android 13+ it is an AGSL shader. On Android 8 to 12 it is three slow moving radial gradients. Its timings are `Aura*` tokens in `ui/theme/Motion.kt`.

**Where it is allowed.** Only in these three places:
- **Entering the dock:** a short 1.5 s version. The glow rises from the bottom edge (`AuraEntryRise`, 300 ms), swirls (`AuraEntrySwirl`, 400 ms), blooms (`AuraEntryBloom`, 350 ms), then fades out (`AuraEntryFade`, 450 ms) as the clock fades in. It is skipped when the dock is re-entered within `AuraDockRepeatGapMs` (5 minutes), and when the room is dark.
- **Starting a focus session:** the dashboard's Focus row opens a sheet with 25, 50 and 90 minutes. While Do Not Disturb is applied the glow swirls, for at least `AuraSwirlMin` (800 ms) and up to `AuraSwirlMaxFocus` (2 s), then blooms to "Focus on · 50 min". If Do Not Disturb fails, the glow fades with no bloom.
- **Real waits over `AuraWaitThreshold` (600 ms):** "Bringing in your photos" (photo import) and "Setting up your dock" (the end of onboarding). Under 600 ms nothing shows.

Full sequence: the content behind blurs and dims (`AuraDim`, 400 ms), the glow rises (`AuraRise`, 350 ms), swirls, blooms on success (`AuraBloom`, 400 ms), collapses to a dot with the result line (`AuraCollapse`, 400 ms), holds (`AuraResultHold`) and leaves (`AuraExit`, 400 ms).

**Where it is not allowed.**
- In red night mode.
- When Android's "Remove animations" is on. Then only the end state shows.
- Inside the burn-in drift layer.
- On any other screen, or as decoration on a button, card, icon or background.
- More than one at a time.

It is drawn with `graphicsLayer` and draw-phase reads only, so its frames never recompose the screen.

**Do**
- Use `AuraGlow` and the `Aura*` tokens, and nothing else, for this effect.
- Bloom only on success.

**Don't**
- Add purple or any other colour to the glow.
- Use it as a loader for waits under 600 ms.
- Show a bloom on a failure.
- Draw it in the drift layer.

## Handoff v1 values the guide does not list

Colours: icon tile `#222222` (`IconTile`), hairline between rows `#242424` (`RowDivider`), badge outline `#3A3A33` (`BadgeBorder`), done circle and time-wheel band `#333333` (`DoneCircle`, `WheelHighlight`), nav tile outline `#222222` (`TileOutline`), sheet handle `#4A4A4A` (`SheetHandle`), dimmed wheel rows `#6B6B6B` (`WheelDim`), Bold colon dots `rgba(200,200,200,0.8)` (`BoldColon`, was 45% grey).
Type: `WelcomeTitle` 48, `Greeting` 40, `StepTitle` 32, `StepBody` 17, `RowTitle` 15 SemiBold, `RowCaption` 13, `SmallAction` 13 SemiBold, `Meta` 14, `CardTitle` 17 SemiBold, `RowLabel` 15 Medium, `SheetTitle` 24, `FieldLabel` 13, `FieldText` 17, `EmptyState` 20, `EventTime` 18 / `EventMeridiem` 12, wheel 28 / 24 / 20, `BoldStrip` 16.
Size and shape: carousel card 320 x 144, radius 22; sheet field 56, radius 16; time wheel 168 high with 48 dp rows; dock thumbnail 157 high, radius 16; app row 60; search bar 48; small pill 36.
Bold clock (rewritten in 0.2.3; reference: `docs/design/references/bold/` when added, Apple StandBy-style large clock):
- **Layout** is in landscape coordinates and turned as a whole by the dock when the window is portrait, so it is identical with auto-rotate on or off, in both landscapes. Glyphs are measured by their ink, not advance widths. The combined ink box of the digits and colon is centred in the safe area (40 dp at the sides, 24 dp top and bottom) and scaled to 90% of the safe width, capped at 80% of the safe height, so three-digit times come out larger than four-digit ones. With a notification strip the same rules apply to the area above it.
- **Digits** lean a little (1 −3°, 2 +5°, 3 −4°, 0 +5°, the others 3–5°) about their own centre; the layout measures the leaning ink. Each digit's ink overlaps the previous digit's ink by 0.06 em, for every pair.
- **Colon**: two dots 0.165 em wide (about a quarter of the digit height, as in the reference photos), centres at 33% and 67% of the digit height, centred in the gap and reaching 30% of their width into each neighbouring digit; fill `rgba(235,235,235,0.75)` (`BoldColon`), drawn above the digits with screen blend.
- **Frosted glass**: digits at 80% opacity with screen blend (overlaps read lighter), a 2% white wash from each glyph's top edge (`BoldFrost`); no blur, glow or shadow. The finished clock is drawn at 85% (`Brightness`) for burn-in; the 3 dp burn-in drift stays.
- **Colour presets** (`BoldPalette`, saved on the phone, chosen by dots under the Bold card in Templates): Coral `#FF5A4E`/`#FF8F86` (default), Blue `#2F6BFF`/`#5C8DFF`/`#8FB0FF`, Pink `#FF3D8B`/`#FF7AB0`, Violet `#B04BD8`/`#9A7BFF`/`#D07BC4`, Amber `#FF9F1C`/`#FFC266`, Mint `#2FD39A`/`#7BE8C1`, Mono `#EDEDED`/`#BDBDBD`. Tones alternate across the digits. Dimming is applied to the finished clock, so it is the same for every preset.

## Where the handoff frames and the app part ways

See the report that came with release 0.1.4: the data the frames show but the app does not have (event end time and place), screens the frames drop that the app still needs (Dock from anywhere, the screensaver step in Setup), and states that only exist in one frame.

## Notes on interpretation

- "28dp rounded tiles": read as a 28 dp square tile with a rounded corner (`AuraDockSizes.appTile`, `AuraDockRadii.tile`; the chip's tile has a 9 dp corner in the frame, `AuraDockRadii.chipTile`).
- The frames' status-bar and gesture-bar areas are part of the 412 x 915 frame; the app draws between the bars, so top and bottom paddings are the frame's minus the bar (`fromScreenTop`, `fromScreenBottom`).
