# The app's screens: blue glass (0.4.4; replaces the 0.4.3 coral and charcoal rules)

Scope: the app's own screens only. **The dock and every template stay as they are.** Tokens: `AuraDockUi` in `ui/theme/Color.kt`.

## Colours
- Blue scale: #020A24, #03195B, #0B2CB1, #1951FC, #3781FC, #6FB6FD, #CBE9FD (`Blue900` to `Blue100`).
- `SurfaceBase` #03060F, `SurfaceRaised` #0A1224. Text #EEF5FF / #C9D6EA / #93A3BD.
- `Accent` #3781FC, `AccentLight` #6FB6FD, `OnAccent` #020A24. `Error` #FF5A4E: errors, destructive and live states only.

## Rules
1. Text links and active labels on glass use `AccentLight`, never `Accent` (4.0:1 over a glow).
2. No tertiary or accent text directly over the bright part of a background image; put it on glass or below the fade.
3. Never blur scrolling content or an animating layer: glass draws a copy of the background blurred once. API 26 to 30: translucent fill, no blur.
4. Motion: tokens from `Motion.kt`. No bounce.

## Contrast (WCAG 2.x, computed 7 December 2026; glass is white 8% over what is behind)

| Text on | primary | secondary | tertiary | AccentLight | Accent |
|---|---|---|---|---|---|
| SurfaceBase | 18.5 | 13.8 | 7.9 | 9.4 | 5.5 |
| Glass | 15.9 | 11.8 | 6.8 | 8.1 | 4.7 |
| Glass over a #1951FC glow at 18% | 13.4 | 10.0 | 5.8 | 6.9 | 4.0 |
| Glass over a half-strength #3781FC patch of the hero image (worst case) | 7.0 | 5.2 | 3.0 | 3.6 | 2.1 |

- `OnAccent` on `Accent` (selected chip): 5.3.
- Primary button label (#EEF5FF) on the gradient: 3.4 at the top (#3781FC), 5.3 at the bottom (#1951FC). The label sits mid-height, about 4.2:1, **just under AA for 15 sp**. The colours are as specified; see DECISIONS.md.

## 0.4.5 (replaces the numbers above where they differ)
- Text tertiary #B4C3DC, links and active labels #8CC4FD, primary button gradient #1951FC to #0B2CB1 with the #EEF5FF label (5.3:1 at the top, higher below).
- Darkening, top to bottom: dot matrix 0.65 to 0.78, aurora 0.70 to 0.78, sweep 0.70 to 0.75.

Glass over each image, at its brightest area:

| Glass over | primary | secondary | tertiary | links |
|---|---|---|---|---|
| Dot matrix | 7.6 | 5.7 | 4.7 | 4.5 |
| Aurora | 7.8 | 5.8 | 4.8 | 4.7 |
| Sweep | 7.9 | 5.9 | 4.8 | 4.7 |

Single dots of the dot matrix, with no glass over them, can still be lower for tertiary text and links.

## 0.4.6
- Screen darkening: dot matrix 0.65 to 0.78, aurora 0.64 to 0.74, sweep 0.66 to 0.70. The cards' blurred copy stays at aurora 0.70 to 0.78 and sweep 0.70 to 0.75, so the ratios for glass above are unchanged.
- Text with no card on Home and Focus sits on `textScrim()` (45% `SurfaceBase`, soft edge).

| Text on, at the brightest pixel | primary | secondary | tertiary | links |
|---|---|---|---|---|
| Dot matrix, bare | 6.4 | 4.8 | 3.9 | 3.8 |
| Dot matrix with scrim | 11.4 | 8.5 | 7.0 | 6.8 |
| Aurora, bare | 8.4 | 6.3 | 5.2 | 5.0 |
| Sweep, bare | 7.5 | 5.6 | 4.6 | 4.5 |
