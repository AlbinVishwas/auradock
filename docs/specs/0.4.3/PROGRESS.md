# 0.4.3: where it stands (7 December 2026)

## Done
- [x] Palette, `AuraDockUi` tokens, `UI_RULES.md`
- [x] `ui/components/Frosted.kt` (`frosted()`, `screenBackground()`, `LocalAppUi`); home, gallery, Focus settings, Setup, onboarding, task, Timer and Focus sheets restyled
- [x] Before and after screenshots in `ui/` (default, 1.3x; after also with "Remove animations", and the no-blur path forced)
- [x] Template screenshots, `templates/CONTACT_SHEET.png`, `TEMPLATES.md` filled
- [x] 0.4.3 (20), release notes, unit tests, lint, signed bundle (R8)

## Not checked or not covered
- No screenshots of Photos albums, Screensaver test, the permission sheet, the debug page or onboarding pages 2, 4 and 5 (restyled by the same tokens)
- No real API 26 to 30 device or image: the no-blur fill was forced on API 36
- No daytime template captures (the emulator's clock needs root)
- Not tried on the A55
- The widget add and edit sheets live in `dock/split` and stay black with the dock; there is no in-app notification strip preview to restyle
