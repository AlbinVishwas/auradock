# Brief for a Phase 6 screen group

Read first: `PROMPT.md` (the owner's request; your section plus "DO NOT", Phase 5 and Phase 7's text rules), `PROGRESS.md`, `DECISIONS.md`, the repo `CLAUDE.md`, `docs/design/DESIGN.md`, and the matching mockup in `docs/design/screens/` (file names differ from the prompt's; the prompt wins on sizes, colours and text).

Rules
- Use only the Phase 5 components (`ui/components/Glass.kt`, `GlassControls.kt`, `GlassCard`, `GlassSheet`, `GlassTextField`, `PrimaryButton`, `SecondaryButton`, `AuraSwitch`, `AuraCheckbox`, `BackArrow`) and tokens (`AuraDockUi`, `AuraDockUiType`, `AuraDockUiDims`, `AuraDockMotion`). No colour, size or duration literals outside `ui/theme/`; add a token there if the prompt gives a value that has none.
- `ScreenBackground` is already drawn in MainActivity; screens draw no background of their own.
- Do not touch dock faces, templates, dock text or red night mode. Delete no feature code; hide behind a flag where told. Keep `@Preview`s current. Keep `XScreen` composables stateless; new wiring goes in `ui/routes/Routes.kt`.
- Analytics and Sentry rules in CLAUDE.md apply: never send anything the user typed (a first name included).
- Tests: `./gradlew testDebugUnitTest` must pass. Update tests that assert old UI; do not weaken them.
- Emulator only: `~/Library/Android/sdk/platform-tools/adb -s emulator-5554`. Build with `./gradlew assembleDebug` then `adb -s emulator-5554 install -r app/build/outputs/apk/debug/app-debug.apk`. **Never `installDebug`.** Never kill the emulator. Restore any device setting you change (font_scale 1.0).
- Screenshots in `docs/specs/0.4.4/ui/after/`: `<screen>.png`, `<screen>-font13.png` (`settings put system font_scale 1.3`), and for Home, Templates and Focus `<screen>-noblur.png` (`am broadcast -n com.auradock/com.auradock.debug.TestMediaReceiver -a com.auradock.TEST_MEDIA --es cmd no_blur`). Look at every screenshot and fix clipping before you finish.
- Do not commit, push or switch branches. Do not start other agents.
- Finish by adding your group to `PROGRESS.md` (what changed per screen, proof paths, what is not done) and your choices to `DECISIONS.md` (including anything that differs from the mockup, and why). Report back in under 200 words.
- `ScreenBackground` now draws the dot-matrix image behind Home and Focus and the aurora image (bg_aurora) elsewhere (see DECISIONS.md "Backgrounds"). Do not change that mapping.
