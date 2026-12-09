# 0.3.4 overview

Release 0.3.4 (versionCode 14): tick tasks on the dock (01), the long-press dock menu (02), the "Coming soon" demand test (03), the release (04).
Every path below is under `app/src/main/java/com/auradock/` unless it starts with `app/` or `docs/`. Line numbers are from `main` at `b7d1ef2`.
The inventory of every double-tap and Undo focus mention is in [double-tap-mentions.md](double-tap-mentions.md).

## How it works today

### Dock touch handling
- `dock/DockTouch.kt:15` `data class DockTouch(onSingleTap, onDoubleTap)`; `:22` `Modifier.dockTouch(touch, onLongPress)` runs one
  `detectTapGestures(onTap, onDoubleTap, onLongPress)` inside `pointerInput(Unit)` (keyed on `Unit` on purpose: the dock recomposes on every
  frame of the burn-in drift, and a restarted detector would never finish a long press; callbacks are read through `rememberUpdatedState`).
  `touch == null` (previews, gallery, dashboard thumbnail) means no touch handling at all.
- `dock/DockContent.kt:79`: every template except Split puts `dockTouch(actions.touch)` on its root `Box`.
- `dock/split/SplitDock.kt:137-160`: Split puts `dockTouch(actions.touch) { pos -> editing = LEFT/RIGHT by pos.x }` (long press = edit that
  half) and a `detectVerticalDragGestures` (swipe a half to change its widget) on one `Box`; both are removed while `editing != null`.
  `NowPlayingWidget` (`dock/split/SplitWidgetsMore.kt:280`) has its own `detectHorizontalDragGestures` (skip track) and a play/pause `clickable` (`:314`).
- Single tap: `dock/UndoFocusRules.kt:13` `tapOnDock(focusOn, undoShowing)` returns `SHOW_UNDO` or `NONE`; double tap exits.
- In-app wiring: `MainActivity.kt:290-301` (`DockScreen(... touch = DockTouch(onSingleTap = standbyViewModel::onDockTapped, onDoubleTap = standbyViewModel::onDockDoubleTapped))`
  plus `UndoFocusPill` at the top), ViewModel `ui/viewmodel/StandbyViewModel.kt:524-558` (`_undoFocusShowing`, `onDockDoubleTapped`, `onDockTapped`,
  `undoFocus`; the pill hides after `AuraDockMotion.UndoFocus` = 4000 ms). Back on the in-app dock: `MainActivity.kt:229` `BackHandler(enabled = dockVisible) { dismissDock() }`.

### The screensaver (DreamService)
- `dock/DockDreamService.kt`: `isInteractive = true` (`:130`), its own Lifecycle and SavedState owners (no `OnBackPressedDispatcherOwner`,
  no ViewModel). Content: `RotatedContent(contentRotationDegrees(...))` (`:144`) wrapping a `Box` with `DockScreen` and an `UndoFocusPill`
  whose 4 s timer is a `remember`/`LaunchedEffect` inside the composable (`:145-151`). Single tap: `tapOnDock` (`:157`); double tap: `finish()` (`:158`);
  Undo: `dockFocus.undoFocus()` directly (`:163`), so **the dream never logs `focus_undone`** (the app does, `StandbyViewModel.kt:556`).
- `dock/RotatedContent.kt`: lays the dock out landscape (`requiredSize(longSide, shortSide)`) and turns it with `graphicsLayer.rotationZ`, so anything
  placed inside it with `Alignment.BottomCenter` is at the dock's own bottom in every orientation. (Its KDoc line 23 "Touches never reach the content"
  is stale since 0.3.0.)
- Back in the dream: Android's `DreamService.dispatchKeyEvent` wakes up / ends the dream on `KEYCODE_BACK` when interactive, before Compose sees it.
- The dock is shown on `GateDecision.Show` (`:212`), which also calls `dockFocus.setActive(DREAM, true)`; `onDreamingStopped` (`:246`) sets it false.

### Burn-in drift
`ui/components/BurnInProtection.kt:50`: two infinite tweens (+-4 dp) read during composition, applied as `Modifier.offset` to the whole `DockContent`
(`dock/DockRoute.kt:104-121`). Because it is a layout offset, the content's touch targets move with what is drawn. Anything placed outside that lambda does not drift.

### Task ticking, alarms, session counts
- Data: `tasks/TaskRepository.kt:47` `setDone(id, done)` writes `done`, `completedAt` (null when un-ticked), `touchedAt`; then
  `alarms.schedule(updated)` (done -> `AlarmPlan.None` -> `TaskAlarmScheduler.cancel(id)`, `tasks/reminders/TaskAlarmScheduler.kt:61`, exact and inexact alike);
  logs `task_done` on tick only. An already-posted reminder notification is not removed (`TaskNotifier` has no cancel).
- Dock path: `dock/DockData.kt:79` `suspend fun setTaskDone(id, done)`; `DockRoute.kt:116` calls it as `scope.launch { dockData.setTaskDone(id, true) }`
  with `rememberCoroutineScope()` (cancelled when the dock leaves composition, for example a dream that finishes).
- What the dock lists: `tasks/TaskRules.kt:56` `priorityOrder` (unfinished only) and `:66` `topTask`. Productivity (`DockContent.kt:281`, up to 4 rows,
  `TaskLine` at `:348` is an unclickable 14 dp ring), Focus (`:180`, one `FocusLine("Task", ...)`, no ring), Split `TasksWidget`
  (`SplitWidgetsMore.kt:192`, up to `AuraDockSplit.TaskRows` = 4, a 28 dp ring that is **already clickable** and ticks via `env.actions.onTaskDone`,
  with no strike, no haptic, and the row vanishes at once).
- In-app list: `ui/tasks/TaskCard.kt:195` `CheckCircle(... onClick = { if (!task.done) tick(); onToggle() })`; the route toggles
  (`ui/routes/Routes.kt:105` `setTaskDone(it, !it.done)`), so **a tap on a done task un-ticks it**. `ui/tasks/SettlingDone.kt:21` `rememberSettlingDone`
  keeps a fresh tick in place for `AuraDockMotion.TaskSink` (600 ms). `ui/components/StrikeText.kt` draws the strike (`Strike` 220 ms),
  `ui/components/Haptics.kt:10` `rememberTick()`. Done circle fill is `DoneCircle` (#333333) with a white check, not `Accent`.
- Sessions: `sessions/SessionTracker.kt:176,199` count `tasks.countCompletedBetween(start, end)` (`tasks/TaskDao.kt:35`) when the session closes, so
  any tick with `completedAt` inside the session counts, from any screen; an un-tick removes it.

### Focus / DND
`focus/DockFocusController.kt`: `setActive(source, isActive)` (`:79`), `undoFocus()` (`:66`, sets `undone` until 3 s after the last dock closes, then `refresh()`),
`focusOn: StateFlow<Boolean>` (`:46`, true only while our DND is applied). `refresh()` is idempotent; calling `undoFocus()` when Focus is already off is harmless.

### Template gallery
`ui/screens/TemplateGalleryScreen.kt:80` `TemplateGalleryScreen(state, onApply, ..., footer, onPickPalette, onPickCities)`: a `HorizontalPager` over
`state.templates` (`DockTemplate.available`), each `TemplateCard` a scaled `DockContent`; name, `Badge`, description, facts card and "Use this dock" below.
Used by the gallery (`Routes.kt:144` `TemplateGalleryRoute`) and by onboarding's "Pick your dock" (`ui/onboarding/OnboardingScreen.kt:130`, with `footer`).
There is no transient-message (toast/snackbar) pattern anywhere in the app.

### Analytics
`analytics/EventLog.kt:21` `log(name, detail)` writes a local row and calls `Analytics.capture(name, AnalyticsScrubber.fromLocalEvent(name, detail))`.
`analytics/AnalyticsScrubber.kt`: `CODES` per property key (`:30`), `EVENT_PROPERTIES` per event (`:48`), `clean` (`:82`), `fromLocalEvent` (`:95`).
`AnalyticsScrubberTest` pins `CODES["template"]` to exactly `DockTemplate.entries` (test `the template and widget codes are exactly the app's enums`).
`SentCounter.kt` and the "flush sent, events=N" line in `Analytics.kt` are being added by another engineer: treat them as existing, do not change them.

## Recommended order

1. **03 demand test** (Sonnet only). Isolated (gallery, scrubber, docs), no dock code; lands first and cannot conflict.
2. **01 tick tasks** (Sonnet, small Opus review). Adds the dock's only tappable controls and changes `DockActions`; item 2's gesture rules must be
   written against those controls, not the other way round.
3. **02 long-press menu** (Opus first, then Sonnet). Rewrites `DockTouch`, the dream's content and key handling, Split edit entry and the hint.
4. **04 release** after all three are on `main`.

01 and 02 must not run in parallel: both edit `DockContent.kt`, `DockRoute.kt`, `DockUiState.kt` and `DockPreviews.kt`.

## Files touched by more than one item

| File | Items |
|---|---|
| `dock/DockContent.kt` (`DockContent`, `DockActions`, `ProductivityLayout`, `FocusLayout`) | 01, 02 |
| `dock/DockRoute.kt` (`DockScreen`) | 01, 02 |
| `dock/DockUiState.kt` | 01, 02 |
| `dock/DockPreviews.kt` | 01, 02 |
| `dock/split/SplitWidgetsMore.kt` (`TasksWidget`) / `dock/split/SplitDock.kt` | 01 / 02 |
| `ui/theme/Motion.kt` | 02, 03 |
| `ui/theme/Dimens.kt` | 01, 02 |
| `ui/viewmodel/StandbyViewModel.kt` | 02, 03 |
| `docs/engineering/A55_TEST_CHECKLIST.md` | 02, 04 |
| `app/build.gradle.kts` | 04 (version), and 01/02 only if the Compose test dependency is approved (02 open question Q10) |

## Rules that bind every implementer
- No colour, font, size, spacing or duration literals outside `ui/theme/` (`Color.kt`, `Type.kt`, `Dimens.kt`, `Motion.kt`). New tokens are named in each spec.
  (Some dock files already contain literals, for example `SplitDock.kt:191,200,215`, `SplitWidgetsMore.kt:197-216`; do not add more, do not "fix" them in these commits.)
- Restyle only stateless `XScreen` composables; ViewModel wiring stays in `ui/routes/Routes.kt`. No logic in `XScreen`. Keep the `@Preview`s (full, empty,
  permission-missing) up to date.
- No WebView or HTML. Nothing under "Out of V1" in `docs/product/V1_SPEC.md`.
- No personal content (task titles etc.) in logs, Sentry or PostHog. New analytics events go through `AnalyticsScrubber`'s allow-list with a test.
- Install and test only on `emulator-5554` (`adb -s emulator-5554`). Never `./gradlew installDebug` (it installs on every attached device). Never print or commit keys.
- One commit per item, with unit tests. Commit messages end with: `Co-Authored-By: Claude <noreply@anthropic.com>`
