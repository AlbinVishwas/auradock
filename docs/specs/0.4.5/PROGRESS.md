# 0.4.5 (22): progress

## Before the phases
- [x] 0.4.4 committed (`7af4df8`), without the r4 reference image and the dot-matrix PNG. Branch `release/0.4.5`.
- [x] "When I dock" merged with "Focus while docked" (`WhenIDockMergeTest`).
- [x] Overlay text; Solar accent on the sun and moon only; Solar pictures use the dusk sky (`ui/template-solar.jpg`).

## Phase 1
- [x] Screensaver line: not a failure. It was a hint shown 24 h after install while the screensaver had never started. Off Home; Settings, Dock, "Screensaver test" shows "Fix" (`ui/settings-dock-bottom.jpg`).
- [x] Cold start, perf build (R8, emulator), content after the app's first frame, 5 runs from screen recordings: before 249, 282, 449, 485, 549 ms; after 0 ms in all 5. Cause: a staggered blur-in on Home's three blocks. Launch to first frame (`am start -W`) is 1.7 to 2.3 s, unchanged.

## Phase 2 (screenshots in `flows/`, debug build)
- [x] 1-minute timer rang ("Timer done", insistent) after the app was swiped from Recents.
- [x] VIP added from contacts and shown on the Focus tab; the running session shows "Allowed: 1 person", not the name.
- [x] Templates, Digital, "Use this template": Home and the dock show it.
- [x] Permission sheets (Do Not Disturb, exact alarms, battery, overlay, contacts, calendar, location, notifications, notification access): Continue opens the system screen or prompt, Not now closes, Turn on works. Battery lands on the app info page. Calendar's refused state is the "Connect" button.
- [x] Fixed: no "Turn on Notifications" row on the Timer tab while exact alarms were allowed.
- [x] Dock now with a session running: docks at once, one SESSION_END alarm pending.

## Phase 3
- [x] Bold blue for new installs (existing ones keep Coral), chips in one row, event start and end times, scrim under onboarding's grid, contrast (UI_RULES.md).

## Phase 4
- [x] Perf build gfxinfo: Templates scroll 20 to 27% janky, p90 57 to 61 ms (first pass 37%, 105 ms). Dock now sheet 5% janky, p90 31 ms.
- [x] Screenshots at default and 1.3x in `ui/`.
- [x] `testDebugUnitTest lintDebug bundleRelease`: BUILD SUCCESSFUL, R8 ran, `jar verified`. The build uploaded the R8 mapping to Sentry.
- [x] Local commit. Not pushed.
