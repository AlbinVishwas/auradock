# 0.4.4 decisions

## Phase 1
- 0.4.3 was already committed locally (f154fbe, not pushed), so it was amended to the requested message rather than adding a second commit.
- `docs/design/screens/` (the mockups) is committed too, so `git status` is clean. Their file names differ from the prompt's (00-home.png is "Frosted Glass Blue Wave Dashboard.png", and so on).
- 0.4.4 work is on a new branch, `release/0.4.4`; `main` is untouched.

## Phase 2
- **Minimal was not restored.** It was removed on Albin's instruction before this prompt, and the prompt forbids removing templates but does not ask to bring one back. Needs Albin only if he wants it back.
- **Analog:** the sun-based night branch hid the second hand and drew the hub white, so no accent was left. The second hand and hub now show at all hours (this drops the StandBy rule "no second hand at night"; red night mode still turns the whole dock red).
- **Solar:** it never used the accent, day or night. A *picked* accent now tints the time and the sun/moon; with none picked it stays near-white as before. A pink accent over the dusk sky is low-contrast.
- No clock change was needed: the emulator was already in the evening. Screenshots set the template and accent by editing the debug app's preferences with `run-as`, then started MainActivity with `com.auradock.extra.DOCK_NOW`.

## Phase 6
- The prompt says "subagents for the screen groups in Phase 5"; the screen groups are Phase 6, so that is where they are used, one at a time because they share one checkout.

## Phase 3
- Added `AuraDockUi.Error`; renamed `AccentCoral*` to `Accent*`. The dock's coral, the onboarding drawing of the Bold dock and its default accents are dock colours and stay.
- The splash background and the floating dock pill moved to the blue tokens.
- **Needs Albin:** the specified primary button (light label on #3781FC to #1951FC) is about 4.2:1, just under AA. Darkening the top stop to #1951FC would pass.

## Phase 4
- The notification small icon is the existing vector: it is already the monochrome shape, which did not change with the blue set.
- The feature-graphic generator now points at the coral foreground, so it still builds what is in `docs/store/assets/` until the graphic is redone.
- `./gradlew installDebug` is not used (it installs on every device); builds are installed with `adb -s emulator-5554`.

## Phase 5
- Haze 1.7.2 (works with minSdk 26). Not 2.x: its API and modules changed recently. On API 26 to 30 the app draws its own translucent fill instead of Haze.
- Only the still background is blurred. The nav and sheets float over scrolling content, so they are nearly opaque (92%) instead of blurred.
- One `ScreenBackground` sits under all app screens in MainActivity (sweep for onboarding); screen transitions move content over it.
- The old names were replaced: `AuraSheet` → `GlassSheet`, `AuraTextField` → `GlassTextField`, `PrimaryPill` → `PrimaryButton`, `GreyTextButton` → `SecondaryButton`, `frosted()` → `glass()`.
- Icons are Material's outlined set at 22 dp (no thinner line set was added).
- 0.4.3's "glow off with battery saver or Remove animations" rule is gone: the background never moves.

## Phase 6, group A (Home, nav, Dock now)
- **Moved off Home, still reachable:** the timer and "Start focus / End focus" are rows at the top of the Focus page until group C rebuilds it; the weekly focus line went with them (group C puts it behind FEATURE_RITUALS). Setup is the Settings tab, templates the Templates tab. The morning intention row now shows on Tasks only.
- **Kept on Home:** the screensaver note (only when there is something to say) and the card after a focus session.
- **Weather left the Home header** (the prompt gives greeting and date only). It is still in the dock preview; location is allowed from Settings.
- Late night says "Good evening" (the prompt lists morning, afternoon, evening).
- Events show the start time only: the app does not read end times (the mockup shows a range).
- The template name is the template's own ("Bold", not the mockup's "Bold clock"): no renames.
- First name: `profile/UserProfile.kt`, in `auradock_profile`, which is not backed up and never reaches analytics or Sentry.
- **"Just dock" means no Do Not Disturb for that dock,** even with "Focus while docked" on (it uses the same hold-off as "Undo focus"). Docking by charger or screensaver is unchanged. **Needs Albin** if "Focus while docked" should instead still apply.
- "Always focus" and the question apply to the Dock now button only; docking from a timer does not ask.
- With a session started from the sheet but no Do Not Disturb access yet, the existing permission card shows, the dock opens, and the session starts on the way back from Android's settings.
- "Don't ask again" saves the button you then press. Default length 50 min, then the last one started.
- Home uses the empty-state texts from 6h now. "All tasks done." is new (6h has no line for it).
- The nav and sheets went from 92% to 96% opaque: text behind the sheet was readable through it.
- Removed the old empty-day layout (`DashboardLayout.kt` and its test), tiles and calendar card. No new analytics events.
- The back arrows on Focus, Templates and Settings stay for now (they go Home); the later groups drop them with their rebuilds.

## Phase 6, group B (Templates)
- **Chips:** Clocks = Bold, Digital, Analog, Solar, World. Widgets = Classic (date and weather, no clock), Split. Focus = Focus. Photos has no template, so it shows an empty state saying Split can show a photo widget.
- Chips wrap to a second line instead of scrolling, so none is cut off.
- Grid lines are new short ones (the full descriptions are on the detail page). Names are unchanged.
- Coming soon (GitHub, Claude usage) is listed under All and in search, not under the other chips.
- **Differs from the mockup:** no heart (there are no favourites); no Photos tile (not a per-template setting); the three tiles are read-only; the 11 existing accents instead of 8 blues; "Shows" and "Best for" from the old gallery stay; the name is "Bold", not "Bold clock". The button says "Use this template" as drawn.
- The grid has no back arrow (it is a tab). The detail page hides the nav.
- `LocalStillDock` (in `dock/`) is the one change in the Analog and Solar files: it affects the grid only, not the dock.

## Backgrounds (Albin, 7 December 2026; replaces the Phase 5 background text)
- Dot-matrix blue on Home and Focus; the `r4` image on the other app screens; the sweep on onboarding. Albin will say whether to use dot-matrix more widely.
- **Do not commit anything until Albin has seen the screens and says so** (overrides the commit at the end of Phase 7).
- Images are cropped to cover and darkened (dots 30% to 55%, r4 20% to 72%). The two glows and the hero fade are gone; `bg_hero_blue` is no longer bundled.
- Before any commit, Albin should confirm the rights to `r4` and the dot-matrix image: the built resources (`drawable-nodpi/bg_r4.webp`, `bg_dotmatrix_blue.webp`) ship in the app.
- Proof: `ui/backgrounds/sheet.jpg`. Contrast over these images must be re-measured in Phase 7.
- 7 December, later: Albin made the dot-matrix image with AI, so it can be used. They sent a new aurora image of their own; it replaces the `r4` reference as the hero (`docs/design/backgrounds/auradock_bg_aurora_blue.webp`, bundled as `bg_aurora.webp`). The `r4 bg refernce` jpg is not to be committed or shipped.

## Phase 6, group C (Focus)
- **Differs from the mockup:** no pause button and no sound controls (the app has neither). "..." opens Focus settings. Title and line are the mockup's ("Deep work", "You're doing great.").
- The session view stays on the dot-matrix background (the backgrounds decision replaces "hero").
- Added "left" / "Open session" on the tab while a session runs and its view was left, so Timer stays reachable.
- "Allowed apps" are the dock's "Show on dock" apps (up to 3), so the row says "Shown on your dock, silent in focus". With people added but ring-through off, the card says so instead of promising calls.
- Custom length: up to 8 hours; `FocusSession.start` now takes any length in that range. The Dock now sheet still offers 25 / 50 / 90 and falls back to 50 after a custom one ("Always focus" uses the custom length).
- Timer keeps its presets under the wheel; no people card there (a timer silences nothing).
- Start focus without Do Not Disturb access now starts the session on the way back from Android's settings (before, nothing happened).
- "Session history" means the weekly focus line. The card after a session on Home (one session, not history) stays.
- `FEATURE_RITUALS` is a build-time `var`, not a PostHog flag (those default to on).
- `FocusSheet` and `TimerSheet` are no longer shown; their files stay.
- The tertiary line sits on bright dots: check its contrast in Phase 7.

## Setup page wording (Albin, 7 December)
- Permission descriptions shortened to a few words. The repeated "Nothing leaves this phone." line is now one sentence at the top of the Setup page; only Location keeps its own line. Group F must keep this wording when it restyles the page.
- Group F also: text under the floating nav shows through it and reads as a jumble (see ui/after/setup-wording.jpg). Make the nav opaque enough that nothing behind it is legible.

## Phase 6, group D (Tasks)
- (Replaced by "Task dates".) **Other days are always empty.** Tasks have no date and finished ones are removed the next day, so the strip (two days either side of today) shows "<Day>'s plan" with the empty line; + goes back to today. **Needs Albin:** keep the strip, or drop it until tasks have dates.
- **Differs from the mockup:** the title is "Today" at the 26 sp title size (no "Focus on what matters."), no calendar button, no "Completed earlier" line, no durations or subtitles. Done tasks stay at the bottom (the old list's order), not in time order.
- The morning intention (when FEATURE_RITUALS is on) is the first timeline row and counts in "N of M done".
- Overdue: light-accent ring and white "Overdue · time". The error red is kept for Delete.
- The + is an accent circle (new `AddButton`; Phase 5 has no floating button).
- Android 16 shows the app icon in the notification shade; the monochrome small icon appears in the status bar, so both were captured.
- For Phase 7: the struck (done) title and the timeline text sit on the bright part of the aurora; check contrast there.


## Task dates (Albin, 7 December): done
- The user can set a task's **date and time** (this extends V1's "today only"; the day strip stays).
- Plan, no database migration: a dated task stores `showFrom` = start of its day, and `dueAt` = that day plus the time when one is set. The sheet gets a date choice (Today, Tomorrow, pick a date) above the time wheel. The day strip lists each day's tasks; Home, the dock and the Today list keep showing only today's and unfinished earlier ones. Reminders use `dueAt` as now. Unit tests for the day rules, then emulator proof in `ui/after/`.
- Built: chips "Today / Tomorrow / Pick a date" (Material's calendar in the app's colours, today or later). The strip scrolls, from two days back to two weeks ahead or the last dated task. + starts on the day being viewed (a past day means today); saving shows that day.
- A past day lists the tasks that belonged to it, so a carried-over one shows there and under today. Finished ones are still removed the next day, including one ticked ahead of its day.
- Older tasks without a day count under their due day, or the day they were made. Editing one keeps that day unless a chip is picked.
- `docs/product/V1_SPEC.md` still says today only; not edited.

## Albin, 7 December: after all screens are built
- Setup and permissions: the permission cards must be glass like the rest of the app (`PermissionCard` is still a solid `SurfaceRaised` box). Group F.
- Then audit every screen for problems like the pink-on-sunset Home preview (low legibility, leftover test state, show-through, clipping) and fix them.
- Restore the emulator's dock choice once Group E has finished with the preferences: the Phase 2 screenshots left Solar selected with a Pink accent. Remove `accent_SOLAR` and `accent_ANALOG`; faces back to BOLD.

## Group E (onboarding, permissions)
- Mockup differences: no "LESS DISTRACTION..." / "Make room..." extras or arrow in the button; title at the 26 sp type token; four dots for four pages; logo is the monochrome status icon; template names stay as in the app.
- Sheets no longer carry the trust line or privacy-policy link (still in Settings). Where the prompt gave no sheet text (calendar, notification access, location, notifications, contacts), the text is new.
- Location had no first-use request (only Setup); now asked on "Use this template" for faces that use it and on the first dock.
- "Battery" means the user has restricted background use; "Turn on" opens the app's details page.
- A refused calendar keeps Home's "Connect" empty state instead of a second row. Writing contacts keeps its existing VIP confirm sheet. Setup's "Allow" shows the sheet first; overlay and battery are not listed on Setup.
- **Needs Albin:** the required overlay text says "when you plug in", but the button appears when the phone is set sideways and still.
- For Phase 7: onboarding dock labels sit over the bright ring (check contrast). Focus settings still has its old "Allow" rows (Group F).

## Group F (Settings, empty states, nav)
- No mockup for Settings; built from the prompt.
- The old Focus settings page was split: Dock, Focus and Notifications each hold their part. Screensaver test moved from Setup to Dock; the share switches, privacy policy and version moved to About.
- Explanations stay as body text under their row (the 11 sp caption was too small for sentences).
- Weather has no line on Home (Home's header dropped weather), so "Updated <time>" lives in Settings, Dock. It shows once a reading is 30 minutes old, that is, a refresh has not succeeded. The dock is unchanged.
- "No albums yet." and "No app matches." are new texts (6h gives none).
- The widget add sheet keeps its thumbnails, as the trailing part of each row, in two scrolling columns.
- The VIP picker itself is Android's contact picker; the app's list of people is what was restyled.

## Audit and checks (7 December)
- Glass no longer blurs live (Haze removed): each card draws its patch of a copy of the background blurred once. Templates scrolling was about 50% janky with live blur.
- A fade to SurfaceBase sits under the status bar on every app screen, so scrolled content no longer runs through the clock.
- Focus: dot-matrix bottom darkening 0.55 to 0.75, and the "Do Not Disturb" line is secondary text instead of tertiary.
- The images were not darkened further to reach AA: that would change the look Albin is still judging. Numbers in UI_RULES.md.
- Bold's red and pink digits (also on Home's preview) are its default "Coral" accent. It is the dock face, so it was not changed; it can be changed per template in its detail page.
- Albin, 7 December: darken the background images. Done to the levels in UI_RULES.md.
- Albin, 7 December: lighten the aurora (0.81-0.85 to 0.64-0.74). Primary and secondary text stay AA; captions (3.1) and links (3.6) on it do not.
