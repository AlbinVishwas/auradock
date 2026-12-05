# 0.4.3: where I stopped, and what is left

Stopped because the weekly usage limit was at 95% (resets about one day after 5 December 2026, 16:00 UTC). Everything below is not started unless ticked.

## Done
- [x] Palette from the icon, `AuraDockUi` tokens in `Color.kt` (compiles)
- [x] `UI_RULES.md` with roles and contrast ratios
- [x] Template list from code (`TEMPLATES.md`, 10 templates), duplicates flagged
- [x] `DECISIONS.md` started

## Part A: apply the look to the app's screens (not started)
Each group is one subagent, all using `AuraDockUi`. Before screenshots first (default font, 1.3x, with and without "Remove animations"), then restyle the stateless `XScreen` composables only, then after screenshots. Keep the `@Preview`s up to date and don't touch ViewModel wiring in `ui/routes/Routes.kt`.
- [ ] Home / gallery (`ui/screens/dashboard/*`, the templates gallery)
- [ ] Settings (Focus settings, Setup, Photos albums)
- [ ] Onboarding (`ui/onboarding/*`)
- [ ] Tasks and focus setup (task sheet, Timer and Focus sheets)
- [ ] Sheets and dialogs (`ui/components/AuraSheet`, permission sheet, widget add and edit sheets)
- [ ] The notification strip's in-app preview
- [ ] A shared `FrostedSurface` composable (translucent fill, hairline, 28 dp radius; blur on API 31+, `FrostedFillNoBlur` below) and a `ScreenBackground` (static blurred layer plus one low-intensity `AuraGlow`), used by all groups
- [ ] API 26 to 30 fallback screenshots (an older emulator image, or force the no-blur path)
- [ ] R8 release build still passes; grep for `0xFF121212` and old card colours outside `ui/theme/`

## Part B: template screenshots (not started)
- [ ] For each of the 10 templates: landscape screenshot on emulator-5554 (default, plus day/night and colour variants) as `docs/specs/0.4.3/templates/NN-name.png`. Setup that works: seed weather in `auradock_weather.xml`, set the face in `auradock_prefs.xml` (`dock_face`, `dock_face_wired`, `dock_page=CLOCKS`), set an alarm with `am start -a android.intent.action.SET_ALARM`.
- [ ] `CONTACT_SHEET.png` (grid of all, numbered)
- [ ] Fill the Screenshot column and notes in `TEMPLATES.md`

## Finish
- [ ] Bump to 0.4.3 (20), release notes, full tests, lint, signed bundle
- [ ] Final report: per-screen changes with token names, contrast ratios (already in `UI_RULES.md`), template list and duplicates, decisions needed from Albin
