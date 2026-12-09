# 0.4.4 progress (the full request is in PROMPT.md; work is on branch release/0.4.4)

## Phase 1: done
- `git log --oneline -1` → `b09f9cc 0.4.3: frosted app UI (coral), template inventory`; `git status --short` was empty right after.

## Phase 2: done
- Analog and Solar with Green and Pink, evening (device time 20:37 IST): `templates/analog-green.jpg`, `analog-pink.jpg`, `solar-green.jpg`, `solar-pink.jpg`.
- `./gradlew testDebugUnitTest assembleDebug` passed.
- Minimal red-night: nothing to do, the template was removed before this request (see DECISIONS.md).

## Phase 3: done
- `grep -rnE 'Color\(0x|0xFF121212|#121212|#FF5A4E|#FF8F86|#0E0D0C|#1C1A17|#F0D0B0|#26211D|IconPeach|IconFrost|AccentCoral' app/src/main/java app/src/main/res | grep -v '/ui/theme/'` → no output.
- `./gradlew assembleDebug` passed. Ratios: docs/specs/0.4.3/UI_RULES.md.

## Phase 4: done
- Layers and legacy icons regenerated from `docs/design/icon/blue/`; old files moved to `docs/design/icon/coral/`; Play icon copied to `docs/store/assets/`.
- `icon/launcher.jpg`, `icon/launcher-themed.jpg`, `icon/splash.jpg`.
- `icon/reminder.jpg` (shade: a real task reminder) and `icon/reminder-statusbar.jpg` (the new small icon in the status bar), taken with group D.

## Phase 5: done
- `ui/components/Glass.kt` (`ScreenBackground`, `glass()`), `GlassControls.kt` (`GlassNav`, `Chip`, `ListRow`, `EmptyState`), `GlassCard`, `GlassSheet`, `GlassTextField`, `PrimaryButton`, `SecondaryButton`; tokens in `ui/theme/UiTokens.kt`.
- `ui/components.jpg` (blur) and `ui/components-noblur.jpg`. Open it with `am start -n com.auradock/.MainActivity --ez components true` (debug only); no-blur: debug receiver `--es cmd no_blur`.
- `./gradlew testDebugUnitTest` passed.

## Phase 6: groups, in order (see AGENT_BRIEF.md)
A Home, nav and Dock now sheet; B Templates; C Focus and rituals flag; D Tasks; E Onboarding and permissions; F empty states and Settings.

### Group A (Home, nav, Dock now sheet): done
- **Home:** greeting (with the stored first name) and date; dock card with the live preview flush and fading, "YOUR DOCK", name, Change, Dock now; Today card (next 2 events, top task, See all, empty and no-calendar states). Tiles and rows are gone.
- **Nav:** `GlassNav` in MainActivity on Home, Templates, Focus (and Photos), Tasks, Settings; hidden behind sheets and the app picker; `LocalNavSpace` adds the bottom padding through `fromScreenBottom`.
- **Dock now sheet:** `ui/screens/dashboard/DockNowSheet.kt`, rules in `focus/DockNow.kt`. Focus page has "When I dock: Ask / Always focus / Just dock".
- **Tasks:** new `ui/tasks/TasksScreen.kt` (title and the existing task card and sheet).
- Proof: `./gradlew testDebugUnitTest assembleDebug` passed (`DockNowFlowTest` covers one session, never two). On emulator-5554: Start focus docked with Do Not Disturb on; Dock now again docked at once with the same end time; End focus on the Focus page turned it off.
- Screenshots in `ui/after/`: `home.jpg`, `home-font13.jpg` ("Alexandria", long task title), `home-noblur.jpg`, `dock-sheet.jpg`, `dock-sheet-font13.jpg`, `tasks.jpg`, `focus.jpg`.
- Not done: "Just dock" with "Focus while docked" on, the Do Not Disturb permission path from the sheet, and Home with events or without calendar access were not run on the emulator (previews and code only). Weather "Updated <time>" is left to group F.

### Group B (Templates): done
- **Templates tab** (`ui/screens/TemplatesScreen.kt`): title, search, chips All / Clocks / Widgets / Focus / Photos, two-column grid of glass cards (preview, name, one line, "In use"); the two Coming soon cards close the All list and still log interest.
- **Template detail:** back, landscape preview, name and description, the 11 accents (not Split), More cities (World), Shows, Best for, Night mode / Next alarm / Burn-in shift tiles, "Use this template" (applies and goes Home, as before).
- **Grid cost:** only visible cards are composed, they redraw once a minute, and `LocalStillDock` stops Analog's second-hand loop and Solar's opening fade in them. Emulator (debug build), three scrolls down and up: 186 frames, 15.05% janky, 90th percentile 48 ms.
- `TemplateGalleryScreen` is now only onboarding's "Pick your dock" carousel (group E replaces it).
- Proof: `./gradlew testDebugUnitTest assembleDebug` passed (`GalleryPagesTest` covers chips and search). On emulator-5554: opened Bold and World, the city sheet, tapped a Coming soon card.
- Screenshots in `ui/after/`: `templates`, `template-detail`, `templates-no-result` (each also `-font13`), `templates-noblur.jpg`.
- Not done: "Use this template" and picking an accent or a city were not tapped on the emulator (same ViewModel calls as before).

### Group C (Focus tab, running session, rituals flag): done
- **Focus tab** (`ui/focus/FocusScreen.kt`): Focus / Timer switch; ring card with 25 / 50 / 90 / Custom (a wheel sheet, up to 8 h); "Who can reach you" (initials and Add); "Allowed apps · N" (the app picker); "Start focus"; the Do Not Disturb line. Timer: hours and minutes wheel, 5 / 15 / 25 / 50, "Start timer" (or "Show timer" while one is on).
- **Running session:** "Deep work", ring with the time left and "of N min", "Allowed: N people · M apps", "End session". Back leaves it for the tab ("Open session" returns; no second session can start); "..." opens Focus settings.
- **Focus settings** sub-page (the old page): When I dock, Focus while docked, Show on dock, people, message text, Now playing, dock from anywhere, night mode, photos, setup. Reached from the tab's top-right button.
- **FEATURE_RITUALS** (`Features.kt`, off): hides the morning intention (dock question and line, Tasks row), evening shutdown, the resume prompt and the weekly focus line. Code and tests kept.
- Proof: `./gradlew testDebugUnitTest assembleDebug` passed (`FocusTabTest`, updated `DashboardTimerTest`). On emulator-5554: Start focus gave zen_mode 1 and the session view; End session gave zen_mode 0.
- Screenshots in `ui/after/`: `focus`, `timer`, `focus-session` (each also `-font13`), `focus-font13-scrolled`, `focus-noblur`, `focus-running`, `focus-custom`, `focus-settings`.
- Not done: "Start timer", Custom "Set length", adding a person and the app picker were not tapped on the emulator; the Do Not Disturb permission path from the tab was not run. Focus settings keeps its old row styles (group F).

### Group D (Tasks tab, task sheet): done
- **Tasks tab:** "Today" and the date, five-day strip, "Today's plan" card ("N of M done", progress bar, or "No tasks yet. Add one with +."), timeline with round checkboxes (done ones sink; overdue says "Overdue · time"), floating + above the nav.
- **Task sheet:** `GlassTextField`, a Time `ListRow`, the time wheel, "Save", "Delete" in the error colour.
- **All sheets:** glass inside a `GlassSheet` no longer shows the background image through (`NoBackdrop` in `Glass.kt`).
- Proof: `./gradlew testDebugUnitTest assembleDebug` passed (new `TasksTabTest`). On emulator-5554: added a task for 9:15 PM (exact alarm set), the reminder arrived, ticking it removed the notification, "Delete" in the sheet removed it, and swipe removed a second throwaway task. The five earlier test tasks are untouched.
- Screenshots in `ui/after/`: `tasks`, `task-sheet`, `task-sheet-edit`, `tasks-empty` (each also `-font13`).
- Not done: saving an edit and the "Allow exact alarms" link were not tapped on the emulator (same calls as before).

### Group E (Onboarding, permission sheets): done
- **Onboarding** (`ui/onboarding/OnboardingScreen.kt`): Welcome, How it works (optional first name, saved to the profile preference Home reads; never logged or sent), Pick your dock (Bold, Split, World, Focus live), Notifications ("Allow notifications" / "Not now"). Dots, back from page 2. Old pieces kept unshown in `OnboardingLegacy.kt`.
- **Permission sheets** (`PermissionSheet.kt`): a glass sheet before every system prompt or settings page; "Not now" leaves a "Turn on <permission> to use this" row on Home, Tasks, Focus, Timer or Focus settings. No blocking dialog; the waiting action (dock, focus, timer) still runs.
- **Asked on first need:** Do Not Disturb (Dock now, focus), exact alarms and notifications (first timer or reminder), overlay (Dock from anywhere), battery and location (first dock; location also on "Use this template"), calendar ("Connect"), contacts (adding a VIP), notification access (messages, Now playing).
- Proof: `./gradlew testDebugUnitTest assembleDebug` passed (scrubber test covers the new codes). On emulator-5554: ran onboarding, Home greeted with the typed name and showed the picked dock; "Not now" on Do Not Disturb showed the row with zen_mode 0; "Not now" on the timer's two sheets still started it. Preferences, permissions and font scale restored.
- Screenshots in `ui/after/`: `onboarding-1-welcome` to `-4-notifications`, `onboarding-done-home`, `permission-*` sheets and `permission-*-refused` rows (most also `-font13`).
- Not done: "Continue" on the sheets (Android's own prompts), "Allow notifications" and the "Turn on" buttons were not tapped on the emulator.

### Task dates (after Group E): done
- Sheet: day chips and a date picker, for new and existing tasks. Day strip scrolls and lists each day's tasks; Home, the dock and Today are unchanged. No database migration.
- Proof: `./gradlew testDebugUnitTest assembleDebug` passed (`TaskDatesTest`). On emulator-5554: a task for tomorrow 9:45 PM got an exact alarm, showed under Tuesday and not under today; edited to 25 and 31 December and back; deleted (alarm cancelled).
- Screenshots in `ui/after/`: `task-sheet-date`, `task-date-picker`, `tasks-tomorrow` (each also `-font13`), `task-sheet-dated-edit`, `tasks-dated`.
- Not done: a future-dated reminder was not waited for on the emulator.


### Group F (empty states, Settings, nav): done
- **Settings tab:** Dock, Focus, Notifications, Photos, About, and "Setup and permissions" (N of M), as glass sections of rows.
  - Dock: Dock from anywhere, red night mode, Now playing auto-open, screensaver test, last weather ("Updated <time>" when stale; no row without a reading).
  - Focus (also the Focus tab's top-right button; Back returns the way you came): When I dock, Focus while docked, VIPs.
  - Notifications: Show on dock (app picker), message text. Photos: the albums. About: crash reports, analytics, privacy policy, version (7 taps: debug).
  - Setup: the permission cards only, now glass, same wording.
- **App picker, VIP list and confirm sheet, album sheets, widget add sheet:** glass cards and rows.
- **Empty states:** all through `EmptyState` (events, tasks, VIPs, calendar not allowed, albums, app search, app widgets).
- **Floating nav:** opaque, with the page fading out behind it. Sheets are opaque too.
- **Fixed during checks:** the first version of the widget sheet loaded every app widget preview at once and crashed on the emulator (binder buffer full); the list is lazy again.
- `docs/product/V1_SPEC.md`: one line, tasks can have a date and time since 0.4.4.
- Proof: `./gradlew testDebugUnitTest assembleDebug` passed (new `WeatherUpdatedLineTest`, updated `FocusWordingTest`).
- Screenshots in `ui/after/` (each also `-font13`): `settings`, `settings-dock`, `settings-focus`, `settings-notifications`, `settings-photos`, `settings-about` (some also `-scrolled`), `setup`, `app-picker`, `app-picker-picked`, `vip-picker` (test names, removed after), `vip-confirm`, `album-sheet`, `widget-add-sheet`, `home-no-calendar`, `focus`.
- Not done: rename and delete album sheets not captured (same component as New album, and Delete was not tapped); the screensaver test and debug pages are unchanged; "Turn on", "Put back" and adding a person were not tapped. Content scrolled up under the status bar still overlaps it (all screens): for the audit.

## Phase 7: checks (7 December)
- [x] Text at 1.3x with "Good evening, Alexandria" and a 60-character task: no clipping (`ui/checks/home-alexandria-font13.jpg`, `tasks-long-title-font13.jpg`). Home's top task was not the long one; it is capped at 2 lines with an ellipsis in code.
- [ ] Contrast AA on glass: met on dot matrix and sweep; on the aurora only primary and secondary text (Albin chose the lighter look). UI_RULES.md.
- [x] Performance (debug build, emulator): Home with the Dock now sheet 11.2% janky, p90 44 ms (live blur, before the change). Templates scroll after the change: 45 to 49% janky, p90 97 ms (was 117 to 150 ms); with the flat fill 32%, 69 ms. Home does not scroll at default size. Not measured on a release build or a phone.
- [x] Store: only `docs/store/assets/feature-graphic-1024x500.png` shows the coral icon (source `tools/feature-graphic.html`). The six screenshots are dock screens, which did not change.
- [x] 0.4.4 (21), release notes, `./gradlew testDebugUnitTest lintDebug bundleRelease`: BUILD SUCCESSFUL, R8 ran, `jarsigner -verify` ok (the build uploaded the R8 mapping to Sentry).
- [ ] Commit: held until Albin says so. Nothing pushed.
