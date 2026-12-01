# 01 Tick tasks on the dock

Paths are under `app/src/main/java/com/auradock/` unless they start with `app/` or `docs/`. Read [00-overview.md](00-overview.md) first.

## 1. Goal and what done looks like
- [ ] Every task row on the dock has a circle checkbox: Productivity (up to 4 rows), Focus (the one "Task" line), Split's Tasks widget (up to 4 rows).
- [ ] Each checkbox has a touch target of at least 48 dp (`AuraDockSizes.touchTarget`), even where the visible circle is smaller.
- [ ] Ticking: the circle fills (`AuraDockMotion.Check`, 120 ms), the title strikes through and fades to `Tertiary` (`StrikeText`, `Strike` 220 ms),
      a light haptic tick (`rememberTick()`), and the row stays in place, struck, for `AuraDockMotion.TaskSink` (600 ms); then it leaves the dock list
      (the dock lists only unfinished tasks; that does not change).
- [ ] The task is saved done (`TaskRepository.setDone`), its alarm is cancelled, `task_done` is logged, and it counts in the session's "tasks done".
- [ ] A tap on the checkbox of a task that is still settling (ticked less than 600 ms ago) un-ticks it, as the in-app list does (fixed rule: the in-app list
      toggles, `Routes.kt:105`; on the dock a done task is only on screen during those 600 ms).
- [ ] Works the same in the in-app dock and the screensaver.
- [ ] A tap on a checkbox does only that: no Undo focus pill (until item 02 removes it), no menu, no exit, no swipe.
- [ ] Thumbnails (gallery, dashboard, onboarding preview) show the circles but they are not tappable.

## 2. How it works today
See 00-overview, "Task ticking". Specifically:
- `dock/DockContent.kt:348` `TaskLine(title, due, overdue)`: a 14 dp ring (`AuraDockDockLayout.taskRing`, stroke `strokeRing`), no click. Rows from
  `priorityOrder(state.tasks, now).take(PRODUCTIVITY_TASKS)` (`:284-285`).
- `DockContent.kt:217-225` Focus: `topTask(...)` drawn as `FocusLine(label = "Task"/"Overdue", text = title + due)`; no ring.
- `dock/split/SplitWidgetsMore.kt:192-222` `TasksWidget`: `open = priorityOrder(...)`; ring `AuraDockSplit.CheckSize` (28 dp) with
  `.clickable { env.actions.onTaskDone(task.id) }` (`:212`); row padding `AuraDockSplit.TaskRowPad` (16 dp) top and bottom, so rows are about 60 dp.
- `dock/DockContent.kt:156-164` `DockActions.onTaskDone: (Long) -> Unit = {}`; `dock/DockRoute.kt:116` wires it with a composition-scoped coroutine.
- `dock/DockData.kt:79` `suspend fun setTaskDone(id, done)`.
- The in-app look: `ui/tasks/TaskCard.kt:222` private `CheckCircle` (ring `Outline`, overdue ring `Overdue`, done = `DoneCircle` fill + white `Icons.Rounded.Check`).

## 3. Files to touch

### `tasks/TaskRules.kt`
Add one pure function (the dock order with settling tasks kept in their place):
```kotlin
/** The dock's task order: unfinished tasks by [priorityOrder], with tasks in [settling] (ticked under 600 ms ago) kept where they were. */
fun dockTaskOrder(tasks: List<TaskEntity>, nowMillis: Long, settling: Set<Long>): List<TaskEntity>
```
Implementation: `priorityOrder(tasks.map { if (it.id in settling) it.copy(done = false) else it }, nowMillis)` then map each back to the real entity
(so `done` is true for the settling ones and the row draws struck). `topTask` stays as it is; Focus uses `dockTaskOrder(...).firstOrNull()`.

### `dock/DockData.kt`
- Add `private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)` (same pattern as `IntentionRepository.kt:31`).
- Replace `suspend fun setTaskDone(id, done)` with `fun setTaskDone(id: Long, done: Boolean) { scope.launch { tasks.setDone(id, done) } }` so a tick
  is written even if the dock or the dream goes away straight after it.

### `dock/DockContent.kt`
- `DockActions`: replace `onTaskDone: (Long) -> Unit = {}` with `onTaskToggle: ((id: Long, done: Boolean) -> Unit)? = null`. Null = not tappable
  (all thumbnails pass the default). Update the KDoc.
- In `DockContent`: `val settling = rememberSettlingDone(state.tasks)` (from `ui/tasks/SettlingDone.kt`, purely visual state, allowed in an `XScreen`)
  and pass it to the three layouts.
- `ProductivityLayout`: rows from `dockTaskOrder(state.tasks, now, settling).take(PRODUCTIVITY_TASKS)`; `moreTasks` still counts unfinished only.
  `TaskLine(title, due, overdue, done, onToggle: (() -> Unit)?)`: ring replaced by `DockTaskCheck` (below); title becomes `StrikeText(... style = DockTask,
  color = DockText, maxLines = 1)`.
- `FocusLayout`: `val top = dockTaskOrder(state.tasks, now, settling).firstOrNull()`; the task `FocusLine` gets a `DockTaskCheck` before its text and the
  text becomes `StrikeText(... style = DockBody, maxLines = 1)`. The ring sits in front of the text line, not the label.
- Pass `actions.onTaskToggle` and `rememberTick()` down; the click lambda is `{ if (!task.done) tick(); onToggle(task.id, !task.done) }`.

### `dock/split/SplitWidgetsMore.kt` `TasksWidget`
Same as Productivity: `open = dockTaskOrder(...)` for rows; "N left" and "All done" still count `priorityOrder(...)` (unfinished); ring replaced by
`DockTaskCheck(size = AuraDockSplit.CheckSize, stroke = AuraDockSplit.CheckStroke, ...)`; title becomes `StrikeText(style = SplitTask, color = env.tones.primary, maxLines = 1)`.
Keep the `semantics { contentDescription = "Mark ... as done" }` (accessibility text stays on the phone; it is not logged).

### New `ui/components/TaskCheck.kt`
```kotlin
/** The task tick circle on the dock: empty ring, overdue ring, or filled with a check; a 48 dp tap area around it whatever its size. Null [onClick]: not tappable. */
@Composable
fun DockTaskCheck(done: Boolean, overdue: Boolean, size: Dp, stroke: Dp, overdueColor: Color, onClick: (() -> Unit)?, modifier: Modifier = Modifier)
```
Look copies `TaskCard.kt:222` `CheckCircle`: ring `Outline` (or `overdueColor`: `DockOverdue` in Productivity/Focus, `Coral` in Split, as today), done =
`DoneCircle` fill and `Icons.Rounded.Check` in `OnBackground` fading in over `AuraDockMotion.Check` (see open question Q1 on `Accent`). Do not change
`TaskCard.kt`. Tap target: see Q2; default implementation is a `Box(Modifier.size(AuraDockSizes.touchTarget), contentAlignment = Center)` with the
`clickable(role = Role.Checkbox)` on that box, the visible circle inside it. Where that would grow a row, use Q2's answer.

### `dock/DockRoute.kt`
`onTaskToggle = dockData::setTaskDone` (no `scope.launch`).

### `ui/theme/Dimens.kt`
Only if the Focus line needs its own ring size: `AuraDockDockLayout.focusTaskRing` (recommend reusing `taskRing`, 14 dp; no new token). The check icon inside a
14 dp ring needs a size: add `AuraDockDockLayout.taskRingCheck: Dp = 10.dp` ("the check inside the dock's small task ring") and
`AuraDockSplit.CheckIcon: Dp = 18.dp` ("the check inside the Split Tasks ring").

### `dock/DockPreviews.kt`
Add `ProductivityTicking` (one task done, i.e. settling) and `SplitTasks` (Split with Tasks on one side, PreviewData full) landscape previews. The full/empty previews stay.

## 4. Who writes what
Everything here is **Sonnet**. It touches no gesture detector, no burn-in, no dream code, no focus/DND state.
- **Sonnet part A** (one commit, item 01): all files above, tests below.
- **Opus review** (no code): before merge, an Opus engineer checks that the 48 dp boxes do not change the Productivity layout height (Q2) and that
  `dockTouch`'s long press is not broken by the new clickables on Split (item 02 builds on this).
Order: A, then review, then item 02.

## 5. Edge cases
- **Tick during the strike animation (un-tick):** a second tap within 600 ms calls `setDone(id, false)`; `rememberSettlingDone` drops the id
  (`SettlingDone.kt:39`), the row stays (now unfinished), strike reverses via `StrikeText`'s animation. `completedAt` goes back to null, so the session no longer counts it.
- **Two quick ticks on different rows:** each has its own settle job (`SettlingDone.kt:34`); positions are held by `dockTaskOrder`.
- **The same task in two widgets:** impossible on one dock: Split allows one Tasks widget (`availableToAdd`, `SplitModel.kt:73` excludes the other side's
  widgets), Productivity and Focus are separate templates. The in-app dock and the dream never show at once.
- **Ticked in the dream while the app's state differs:** the dream runs in the app process; `DockData`, `TaskRepository` are singletons and Room re-emits to
  every collector, so the dashboard (`StandbyViewModel.tasks`, `WhileSubscribed(5_000)`) shows it done on return.
- **Dock closes right after a tick** (exit, dream finished, unplug): the write runs in `DockData`'s own scope, so it completes.
- **Exact-alarm cancellation:** done -> `alarmPlan` returns `None` -> `cancel(id)` finds the `PendingIntent` with `FLAG_NO_CREATE` and cancels it, for exact
  and inexact alarms alike. Un-ticking a task whose time is still ahead schedules it again (`TaskRepository.kt:51`). A reminder notification already shown
  stays in the shade (see Q3).
- **Overdue task ticked:** it leaves the overdue sort position only after settling; the ring was `DockOverdue`/`Coral`, the fill is `DoneCircle`.
- **Midnight:** a task ticked at 23:59 has `completedAt` yesterday; it is hidden at midnight by `isVisibleToday` as today.
- **"+N more" in Productivity:** counts unfinished only, so it drops by one at the tick, before the row leaves (acceptable; it is the true count).
- **Minimal, Bold, World, Classic:** show no tasks; nothing changes.
- **Gallery/onboarding thumbnails:** `onTaskToggle == null`, no clickable, so taps reach the pager and the card.
- **Split widget scaled by `fit` < 1** (`SplitDock.kt:117`, very small windows): the 48 dp box scales with it; on phones `fit` is 1.
- **API 26 to 36:** nothing API-specific. Haptic: `HapticFeedbackType.TextHandleMove` works on all; it follows the system touch-feedback setting.

## 6. Tests
New, plain JVM, `app/src/test/java/com/auradock/tasks/TaskRulesTest.kt` (add to the existing class):
- `dockTaskOrder keeps a settling task where it was`
- `dockTaskOrder drops a done task that is not settling`
- `dockTaskOrder puts an overdue task first and keeps it first while it settles`
- `dockTaskOrder with nothing settling equals priorityOrder`
New Robolectric `app/src/test/java/com/auradock/robolectric/DockTickTest.kt` (`@Config(application = Application::class, sdk = [35])`, an in-memory
`AuraDockDatabase`, a real `TaskRepository` with a `TaskAlarmScheduler` on the Robolectric `AlarmManager`):
- `ticking from the dock saves done and completedAt`
- `ticking cancels the pending alarm` (assert via `shadowOf(alarmManager).scheduledAlarms` before and after)
- `un-ticking clears completedAt and sets the alarm again when the time is ahead`
- `a tick inside the session is counted by countCompletedBetween`
- `setTaskDone completes after the caller's scope is cancelled` (call `DockData.setTaskDone`-equivalent via the repository scope; if `DockData` is too heavy to
  build, test a small extracted `TaskTicker(scope, repository)` instead and have `DockData` delegate to it)
No existing test changes. Compose UI tests: only if Q10 in 02 is approved (then `DockTaskCheckTest` `a tap 16 dp outside the ring still ticks`).

## 7. What must not change
- The dashboard task list (`TaskCard.kt`, `SettlingDone.kt`), its look and behaviour.
- `TaskRepository.setDone`'s semantics, `task_done` logging, `alarmPlan`, the database schema (no migration in this item).
- Which tasks each template lists and their order (only the 600 ms settling hold is new); `PRODUCTIVITY_TASKS` = 4, `AuraDockSplit.TaskRows` = 4.
- Burn-in drift, the notification strip, the session line, the intention line.

## 8. Evidence to bring back
- `./gradlew testDebugUnitTest` summary, with the new test names passing.
- Screenshots (emulator-5554, `adb -s emulator-5554 exec-out screencap -p`): Productivity before a tick, during (struck), after; Focus the same; Split Tasks
  widget the same; one Productivity screenshot with a notification strip and a session caption showing (layout height unchanged).
- `adb -s emulator-5554 shell dumpsys alarm | grep -A2 com.auradock` before and after ticking a timed task (alarm gone).
- `adb -s emulator-5554 logcat -s TaskAlarms` line `task N: alarm cancelled` (ids only).
- The undock summary card showing the tick counted ("1 task" or as the card words it).

## 9. Open questions (with recommendations)
- **Q1. Done colour.** The brief says "filled in `Accent` when done"; the existing task row (`TaskCard.kt:224,230`) fills with `DoneCircle` #333333 and a
  white check. The style guide lists checkboxes under `Accent`, and `AuraCheckbox` (`Controls.kt:157`, square, used in pickers) uses `Accent`.
  *Recommendation:* follow the existing task row (`DoneCircle`): the brief also says "use the existing task-row checkbox look", and a cream fill is the
  brightest thing on a dark dock (burn-in, night).
- **Q2. 48 dp targets in Productivity.** Productivity rows are about 32 dp (DockTask 24 sp, `AuraDockSizes.line` padding, `spacedBy(xxs)`). Four 48 dp rows plus
  "Today", "+N more", "Up next" and three events need about 350 dp; the safe height on a 411 dp landscape phone with a strip and caption is about 300 dp, so
  the column would overflow. Options: (a) a 48 dp box that overlaps neighbouring rows without changing layout (Compose already extends small pointer targets
  to `ViewConfiguration.minimumTouchTargetSize`, 48 dp, when the touch hits no other target, but the dock root's own detector is hit, so this must be proven);
  (b) make the whole row (ring and title) the tap target, at least 44 dp (`AuraDockSizes` has 44) tall, and show 3 tasks instead of 4.
  *Recommendation:* (b) with the whole row tappable and `heightIn(min = touchTarget)`, `PRODUCTIVITY_TASKS` kept at 4 if the emulator screenshot with strip and
  caption shows no clipping, else 3; Focus and Split already have the room for a 48 dp box.
- **Q3. Reminder already shown.** Ticking does not remove a reminder notification that has already fired (true on the dashboard too). *Recommendation:* add
  `TaskNotifier.cancel(id)` and call it from `TaskRepository.setDone(done = true)`; one line, same commit, with a Robolectric test
  `ticking removes the posted reminder`.
- **Q4. Whole row vs circle in Split.** Today only the 28 dp ring is clickable. *Recommendation:* keep the 48 dp box around the ring only; the title is not a target
  (a long press on the title must reach the menu in item 02).
