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

## Over the real background images (measured 7 December 2026, glass = 8% white over the blurred, darkened image)
The images are darkened so that text on glass reaches AA across 95% of each image, except the aurora's captions and links (Albin chose a lighter aurora) (darkening top to bottom: dot matrix 0.65 to 0.78, aurora 0.64 to 0.74, sweep 0.65 to 0.70). Ratios at that 95th percentile:

| Glass over | primary | secondary | tertiary | AccentLight |
|---|---|---|---|---|
| Dot matrix (Home, Focus) | 11.0 | 8.2 | 4.7 | 5.6 |
| Aurora (other screens) | 7.1 | 5.3 | 3.1 | 3.6 |
| Sweep (onboarding) | 11.2 | 8.4 | 4.8 | 5.7 |

The brightest 5% (single dots, streaks) can be lower. The primary button label stays about 4.2:1.
