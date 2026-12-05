# 0.4.1 (18): decisions

Decisions made while building 0.4.1 (app icon and release cleanup) without asking, so they can be reviewed later. Each says what was decided and why.

## 1. App icon
- **Icon sources committed first** (`docs/design/icon/`, 3c290cd), on main, so the worktree subagents could see them. `icon_preview.png` is committed too, as a reference.
- **Layers in `mipmap-*dpi`**, not `drawable`, as lossless WebP at 108dp per density (108, 162, 216, 324, 432 px). Each is a plain resize of the whole 1024 canvas, so the symbol keeps the position and size it has in the source.
- **Legacy (pre-26) icons** are still generated, because minSdk is 26 and the `ic_launcher.xml` adaptive icon covers 26+. They are made from `playstore_512.png` (square and circle-masked) for launchers that ask for the plain mipmap.
- **Splash** uses `androidx.core:core-splashscreen` 1.2.0 (one theme, `Theme.AuraDock.Starting`, from API 26), not platform-only attributes. The icon is a 1024 `drawable-nodpi` copy of the foreground so it stays sharp. Background `#0E0D0C` lives in `colors.xml` only, because no Kotlin code uses it. Checked on the emulator: the symbol is not clipped by the mask.
- **Notification icon**: a 24dp vector, stroked at 1.5 (screen, two hands, stand), replacing the old `ic_stat_auradock`. It is used by the two places that post notifications: task reminders and the "Dock from anywhere" service. The timer and calls post no notification of their own, so there was nothing else to change.
- **No in-app logo** existed to replace (onboarding and About use none). The old mark in `docs/brand/` is kept for history and marked unused in DESIGN.md.
- **Site**: `logo.png` at 256 px, `favicon-32.png` and `apple-touch-icon.png` (180) from `playstore_512.png`. No `.ico` was made, because there wasn't one before.
- **Play Store icon** copied to `docs/store/assets/playstore-icon-512.png`. The old `docs/brand/play-store-icon-512.png` is left in place (tracked, unused).

## 2. Feature graphic
- Rendered from HTML with headless Chrome and flattened with a small CoreGraphics script, all kept in `docs/store/tools/` so it can be rerun. Tagline: "A calm standby dock." with "Stand your phone sideways while it charges." from the listing's short description.

## 3. Fonts
- **Nunito removed**: nothing drew it after the Fredoka switch. Removed the font file, its family in Type.kt and its license text.
- **DESIGN.md type section** rewritten to list the five families the app ships (Fredoka, Host Grotesk, Mona Sans, Inter, Oswald) and point to Type.kt for the styles, instead of a stale copy of the old Nunito table.
- The HTML design handoffs still link Nunito from Google Fonts. They are references, not app code, and were left as they are.

## 4. Loose files
- Your original icon images moved from `docs/brand/` to `docs/design/icon/source/`, renamed without spaces: `bg_app_icon.png` and `phone_app_icon.png`.
- `docs/specs/0.3.4/screenshots/` is **gitignored**, not committed. No doc references it, and it is about 34 MB of raw captures.
- The icon screenshots for this release are committed in `docs/specs/0.4.1/screenshots/` (3.4 MB), because this file and the report reference them.

## 5. CI
- The CI run for a787eed **passed** (run 47490533136), so there was nothing to fix. The separate Pages run for the same push failed (see 7).

## 6. Play declarations
- The merged manifest has the same 14 permissions as 0.3.5. Builds 2–8 added none. Recorded as rules to keep:
  - no `QUERY_ALL_PACKAGES`;
  - no media, phone, audio or `USE_EXACT_ALARM` permission.
- **Photo places now round the position to 2 decimals** (about 1 km) before Android's Geocoder, as the weather does. The review found it sent the photo's exact position. A place name needs no more, and it matches what the privacy policy implies.
- Both documents were updated to say so, and the stale analytics count was corrected (19 → 24 events).

## 7. Privacy page
- The live page still shows **version 1.1** (12 November 2026). The repo has 1.2. The Pages run for a787eed failed at `actions/deploy-pages` with "Deployment failed, try again later." That looks like a GitHub-side error, not a problem in the workflow. Not re-run, as asked: re-run that workflow (or push again) to publish 1.2.

## Release
- Version **0.4.1 (18)**. No product behaviour changed except the photo-places rounding and the new icon and splash.

## Found, not changed (needs a product decision)
- **The timer cannot ring if Android kills the app.** It is an in-app countdown, not an `AlarmManager` alarm or a foreground service. That's fine while the dock is on screen, but a timer started and left in the background can be lost. Making it reliable means an alarm or a short foreground service, and Play may then ask about it. Not done here.
- **A task saved with a time that has already passed gets no reminder.** It shows as "Overdue" right away. This is probably intended, but it surprised me while testing.
