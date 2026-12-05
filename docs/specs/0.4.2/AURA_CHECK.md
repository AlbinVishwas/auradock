# Aura: measured on the emulator (0.4.2)

Emulator-5554 (Medium_Phone_API_36.1, Android 16, host GPU), debug build, 5 December 2026. The phase times come from the aura's own debug log (`Aura` tag, phase and elapsed ms, debug builds only); each is the first frame drawn in that phase, so it can run one frame (up to about 100 ms on this emulator) late. The reference is the wallet top-up clip, measured at 60 fps.

## Full sequence (starting Focus, and real waits)

| Phase | Clip | Built (token) | Measured, Focus start | Measured, fake 2 s wait | Matches? |
|---|---|---|---|---|---|
| Dim and blur the backdrop | 0–0.4 s | 0–400 ms (`AuraDim`) | DIM at 17 ms | DIM at 16 ms | Yes |
| Glow rises from the bottom edge | 0.4–0.75 s | 400–750 ms (`AuraRise`) | RISE at 400 ms | RISE at 400 ms | Yes |
| Swirl behind spinner and status line | 0.75–2.5 s | from 750 ms, at least 800 ms (`AuraSwirlMin`), until the wait ends (Focus: at most 2 s, `AuraSwirlMaxFocus`) | SWIRL at 750 ms | SWIRL at 750 ms | By design: the clip's swirl is as long as its wait. Here a quick success swirls 0.8 s |
| Bloom (success only) | 2.5–2.9 s | 400 ms (`AuraBloom`) | BLOOM at 1550 ms | BLOOM at 1566 ms | Yes (starts when the swirl ends) |
| Collapse to black, dot and result line | 2.9–3.3 s | 400 ms (`AuraCollapse`) | COLLAPSE at 1950 ms | COLLAPSE at 1950 ms | Yes |
| Result line stays, then leaves | (clip ends on it) | 1200 ms hold, 400 ms fade (`AuraResultHold`, `AuraExit`) | RESULT at 2367, EXIT at 3550, DONE at 3950 ms | same | Added, so the line can be read |

Failure (Do Not Disturb refused, or the work failed): DIM 16 → RISE 400 → SWIRL 750 → EXIT 1566 → DONE 1950 ms. No BLOOM or COLLAPSE ever logged. Matches the spec ("no bloom, the glow fades out").

Under 600 ms: nothing shows. Checked by unit test (`AuraSequenceTest`, "a wait under 600 ms shows nothing"); on the emulator a small photo import shows nothing.

## Dock entry (short, about 1.5 s)

| Phase | Built | Measured |
|---|---|---|
| Rise from the bottom edge | 0–300 ms | RISE at 17–33 ms |
| Swirl | 300–700 ms | SWIRL at 300 ms |
| Bloom | 700–1050 ms | BLOOM at 700–717 ms |
| Glow fades while the clock fades in | 1050–1500 ms | EXIT at 1050 ms |
| Done | 1500 ms | DONE at 1500–1533 ms |

Total 1.5 s. The dock is composed at once; its alpha follows the aura's last phase, so the clock is fully visible when it ends.

## Where it does not play (checked)

| Case | Result |
|---|---|
| Animations removed (animator scale 0) | `plays=false reduced=true`, no phases |
| Back to the dock within 5 minutes | `plays=false`, no phases |
| Dark room (light sensor at 1 lux) on entering the dock | skipped after the first light reading, no phases |
| Light room, fresh process | plays, phases as above |
| Red night mode on | not drawn (gate checked in unit tests; the dock-entry gate also reads the light, as red mode needs 10 s of dark) |

## Jank (from `dumpsys gfxinfo`, emulator, so use it for comparison, not as an absolute)

| Case | Janky frames | 90th percentile frame time |
|---|---|---|
| Dock entry, aura plays (4 runs) | 39%, 47%, 59%, 65% | 113–150 ms |
| Dock entry, aura skipped (second entry within 5 min) | 12%, 31%, 31% | 48–65 ms |
| Focus start, aura plays (1 clean run) | 9.7% | 48 ms |
| Focus start, first run after a cold start | 77% (13 frames only; the sheet start was cut off) | 97 ms |

Reading it: on this emulator the dock-entry aura roughly doubles the janky frames and the 90th-percentile frame time. Forcing the gradient fallback (the Android 8–12 path) gave the same numbers, so it is the cost of animating a full-screen layer over the dock here, not the shader; a shader-only band (only the rows the glow can reach) did not change it. The focus start, which also draws the glow plus the blurred backdrop, was clean in its one good run. The emulator is not a Galaxy A55: **the dock-entry smoothness must be checked on the A55** (see the A55 list). If it stutters there, the fix to try first is drawing the glow into a half-resolution layer.

## Not checked

- The Android 8–12 gradient fallback on a real older phone (only forced on the emulator for the jank experiment).
- The bloom's look at full speed on video: the emulator's screenshot takes about a second, so stills only caught the swirl; the timing comes from the log, not from frames.
- Setup ("Setting up your dock"): the end of onboarding is one saved flag, far under 600 ms, so it shows nothing in practice; the code path is unit-tested only.
