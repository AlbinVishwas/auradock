# 0.4.6 (23): progress

## 1. Focus timer starts by itself and End does not stop it: done
- Cause and fix: DECISIONS.md.
- Tests: `FocusEndTest` (Ask and Just dock start nothing; Always focus once, End, no restart; End clears session, alarm, Do Not Disturb; docking again starts one new one). Full unit suite passed three runs in a row.
- Emulator, debug build, Always focus, Split dock with the Focus widget: [flows/focus-end.mp4](flows/focus-end.mp4) (175 s), [flows/focus-end-zen.txt](flows/focus-end-zen.txt): zen_mode 0 before, 1 focusing, 0 after End and 0 two minutes later. Stills: `flows/1` to `3`.

## 2. Template snapshots: done
Perf build (release with R8) on the emulator, Templates scrolling, four passes each. `TemplateSnapshotTest`.

| | janky frames | 90th percentile |
|---|---|---|
| Before | 18.2 to 36.1% | 48 to 73 ms |
| After, first run | 2.4 to 11.4% | 18 to 36 ms |
| After, second run | 8.0 to 10.0% | 32 to 34 ms |

## 3. Battery "Turn on": done
With background use restricted on the emulator, "Turn on" opened the battery list: [ui/battery-turn-on-lands.jpg](ui/battery-turn-on-lands.jpg).

## 4. VIP circles: done
Four made-up VIPs: `ui/session-10.jpg`, `ui/session-13.jpg`.

## 5. Scrims and backgrounds: done
Ratios in [UI_RULES.md](../0.4.3/UI_RULES.md), computed from the images, not measured on screen. Screens at default and 1.3x in `ui/`.

## Checks
838 unit tests, 0 failures. `lintDebug`: 0 errors. `bundleRelease` (23, 0.4.6): `jarsigner` says "jar verified"; the R8 mapping was uploaded to Sentry. Nothing pushed.
