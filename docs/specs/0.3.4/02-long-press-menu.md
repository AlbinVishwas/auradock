# 02 Long-press dock menu

Paths are under `app/src/main/java/com/auradock/` unless they start with `app/` or `docs/`. Read [00-overview.md](00-overview.md) and
[double-tap-mentions.md](double-tap-mentions.md) first. Item 01 must be on `main` before this starts.

## 1. Goal and what done looks like
- [ ] A long press (system long-press timeout) anywhere on the dock that is not consumed by a control opens the menu, with one light haptic (`rememberTick()`).
- [ ] The menu: a compact sheet, horizontally centred at the dock's bottom edge (its own landscape coordinates: both landscapes, and the dream's rotated
      portrait), as wide as its content plus padding up to `AuraDockDockLayout.menuMaxWidth`, colour `AuraDockColors.SurfaceRaised` (#1C1C1E), 28 dp top
      corners (`AuraDockRadii.sheet`), the 32 x 4 handle (`AuraDockSizes.handleWidth/handleHeight`, `SheetHandle`) at the top, decorative, not draggable.
- [ ] One row of 56 dp pills (`AuraDockSizes.pill`), leading edge first: **Exit dock** (fill `Accent`, text `OnAccent`), **Undo focus** (fill `QuietPill`, text
      `OnBackground`) only while `focusOn` is true, **Edit widgets** (`QuietPill`) only on the Split template. Labels in `AuraDockTypography.Button`. No title,
      icons or other copy. With one action the row is just Exit dock, centred.
- [ ] Motion in: scrim fades to `AuraDockColors.Scrim` (60%) over `AuraDockMotion.Slow`; the sheet rises from below the bottom edge on
      `AuraDockMotion.softSpring()` while blurring 12 to 0 dp and fading 0 to 1 (Blur-to-focus: `BlurToFocusRadiusDp`, `BlurToFocus` 260 ms,
      `EasingEmphasized`). Out: the reverse. Flat opaque sheet; never a blurred-glass background. Below API 31 no blur (Compose `Modifier.blur` is a no-op there).
- [ ] Dismiss: tap on the scrim, Back (app and dream), or `AuraDockMotion.DockMenuIdle` (5 s) with no touch on the sheet; any touch on the sheet restarts the 5 s.
- [ ] Choosing an action closes the sheet first; the action runs when the close animation ends. A long press while open does nothing.
- [ ] Exit dock: in the app, `dismissDock()`; in the dream, `finish()`. Undo focus: `DockFocusController.undoFocus()` and `focus_undone` logged (app and dream).
      Edit widgets: opens Split's edit mode for the half the long press was on.
- [ ] Double tap to exit and the single-tap Undo focus pill are gone. A plain tap on the dock does nothing except operate controls (task checkboxes,
      intention tick, Now playing, the intention prompt).
- [ ] Split's long press no longer enters edit mode directly; Split swipes (vertical per half) and Now playing's horizontal drag work as before.
- [ ] The burn-in drift moves neither the sheet nor its touch targets.
- [ ] One-time hint "Press and hold for options." on the first dock (see section 3, hint).
- [ ] No new analytics events, breadcrumbs or logs carrying content.

## 2. How it works today
- Gestures: `dock/DockTouch.kt:22-33` (one `detectTapGestures` with tap, double tap, long press, keyed `pointerInput(Unit)`); applied at `dock/DockContent.kt:79`
  (non-Split) and `dock/split/SplitDock.kt:137-141` (Split, long press = `editing = side by x`, `draft = stacks.of(side)`), next to
  `detectVerticalDragGestures` (`SplitDock.kt:142-160`). Both are dropped while `editing != null` (`:137`).
- Split edit state is local to `SplitDock`: `editing`, `draft`, `adding` (`:101-103`), reported up through `onEditing` (`:104`, used by `DockContent.kt:82,131`
  to hide the quiet lines). Back: two `androidx.activity.compose.BackHandler`s (`:106-107`), composed unconditionally.
- Undo pill and double tap: app `MainActivity.kt:289-301` + `StandbyViewModel.kt:524-558`; dream `DockDreamService.kt:145-166`; pill `dock/UndoFocusPill.kt`;
  rule `dock/UndoFocusRules.kt`; token `AuraDockMotion.UndoFocus` (`ui/theme/Motion.kt:43`); preview `dock/DockPreviews.kt:105-112`.
- App Back: `MainActivity.kt:229` closes the dock. Dream Back: Android's `DreamService.dispatchKeyEvent` ends the dream on `KEYCODE_BACK` (interactive dreams
  included) before the window sees it; `DockDreamService` does not override it.
- Burn-in: `ui/components/BurnInProtection.kt` offsets all of `DockContent` (`DockRoute.kt:104-121`); `BurnInProtection` recomposes every frame.
- Sheet: `ui/components/AuraSheet.kt:50` is full width, draggable, uses `BackHandler` and `LocalView.current.height` for its start offset, `imePadding`,
  `navigationBarsPadding`. It does not fit the menu (compact, not draggable, rotated in the dream, no back dispatcher in the dream): build a new component
  with the same tokens (see Q6).
- Intention prompt: `DockScreen`'s local `prompt` (`DockRoute.kt:68-75`), set only when `interactive` (the in-app dock).
- First-dock flags: `EventLog.logOnce` uses prefs `auradock_events`; there is no dock-hint flag today.

## 3. Files to touch

### New `dock/menu/DockMenuRules.kt` (pure, no Android)
```kotlin
enum class DockMenuAction { EXIT, UNDO_FOCUS, EDIT_WIDGETS }

/** The pills, in order, for a menu opening now. Edit widgets only on Split and only when its edit mode is not already open. */
fun dockMenuActions(focusOn: Boolean, template: DockTemplate, splitEditing: Boolean): List<DockMenuAction>

/** The half a long press at [x] in a dock [width] wide is on (the dock's own landscape coordinates). */
fun sideAt(x: Float, width: Float): SplitSide

/** The one-time hint. */
enum class HintPhase { WAITING, SHOWING, DONE }
fun hintMayStart(alreadyShown: Boolean, dockShowing: Boolean, promptShowing: Boolean, stripShowing: Boolean, menuOpen: Boolean): Boolean
```

### New `dock/menu/DockMenuController.kt` (the state holder; Opus)
One instance per dock, created by its owner: `StandbyViewModel` for the app (with `viewModelScope`), `DockDreamService` for the dream (with a scope
cancelled in `onDetachedFromWindow`). Not a composable; no Compose state inside.
```kotlin
data class DockMenuState(
    val open: Boolean = false,
    val actions: List<DockMenuAction> = emptyList(),   // frozen when it opens (see edge cases)
    val editSide: SplitSide = SplitSide.LEFT,         // where the long press was
    val generation: Int = 0                           // bumps on every touch on the sheet, restarts the idle timer
)
data class DockHintState(val visible: Boolean = false)

class DockMenuController(
    private val scope: CoroutineScope,
    private val focusOn: StateFlow<Boolean>,
    private val hints: HintFlag,            // DockHintStore in the app and the dream
    private val onAction: (DockMenuAction, SplitSide) -> Unit
) {
    val menu: StateFlow<DockMenuState>
    val hint: StateFlow<DockHintState>
    fun onLongPress(x: Float, width: Float, template: DockTemplate, splitEditing: Boolean) // ignored while open; marks the hint shown and hides it
    fun onSheetTouched()            // restarts DockMenuIdle
    fun dismiss()                   // scrim, Back, idle: open = false, pending = null
    fun choose(action: DockMenuAction) // open = false, remembers it as pending
    fun onSheetGone()               // called by the UI when the leave animation ends: runs the pending action via onAction, once
    fun onDockConditions(showing: Boolean, promptShowing: Boolean, stripShowing: Boolean) // drives the hint
    fun onDockHidden()              // dock closed / dream stopping: close, cancel timers, drop pending
}
```
Idle timer: a `Job` restarted on open and on `onSheetTouched`, `delay(AuraDockMotion.DockMenuIdle)` then `dismiss()`.
Hint: when `hintMayStart(...)` has been true continuously for `AuraDockMotion.DockHintDelay`, `hint.visible = true`; after `DockHintShown`, `visible = false` and
`hints.markShown()`. Opening the menu at any point before or during: `hints.markShown()` and `visible = false` at once. If a strip or the prompt appears while
waiting, the delay restarts when it goes; if one appears while showing, the hint stays (it is already on screen) and finishes. Uses `kotlinx.coroutines.delay`
so tests run on `StandardTestDispatcher` virtual time.

### New `dock/menu/DockHintStore.kt` (Sonnet)
`@Singleton class DockHintStore @Inject constructor(@ApplicationContext context)`: SharedPreferences `auradock_dock_hints`, `fun shown(): Boolean`,
`fun markShown()` (key `long_press_hint_shown`, `apply()`). One flag for app and dream (same process). Implements `HintFlag` (section 6) so the
controller test can fake it. Not backed up (Q7).

### `dock/DockTouch.kt` (Opus)
- `DockTouch` becomes `data class DockTouch(val onLongPress: (position: Offset, width: Float) -> Unit)`. KDoc: "a long press opens the menu; a tap does nothing".
- `Modifier.dockTouch(touch)` keeps `pointerInput(Unit)` + `rememberUpdatedState`, and uses `detectTapGestures(onLongPress = { latest.onLongPress(it, size.width.toFloat()) })`
  only (no `onTap`, no `onDoubleTap`: with no double-tap handler a tap is not delayed and nothing waits for a second tap). The `onLongPress` parameter is removed.
- Haptic: the caller's `onLongPress` performs `rememberTick()`; `DockTouch` stays free of Compose locals other than the detector.

### `dock/DockContent.kt` (Opus for the touch line, Sonnet for the hint)
- `:79` stays `Modifier.dockTouch(actions.touch)` for non-Split; it now only long-presses.
- Add `DockUiState.hint: Boolean = false` and draw `DockHint(visible = state.hint)` inside `DockContent` (so it is inside the burn-in drift), bottom centre in
  the safe area: `Modifier.align(BottomCenter).padding(bottom = AuraDockDockLayout.safeVertical)`; see Q4 for the session line it would overlap.
- `DockHint` (new private composable, Sonnet): `Text("Press and hold for options.", style = Caption, color = OnSurfaceVariant)`, no background; enters with
  `BlurIn` (`ui/components/Controls.kt:226`), leaves with `fadeOut(AuraDockMotion.tween(AuraDockMotion.Slow))` via `AnimatedVisibility`.
- Split edit hoisting: replace `var splitEditing by remember` (`:82`) with `state.split.editing != null`.

### `dock/split/SplitDock.kt` (Opus)
- Remove the long-press-to-edit lambda (`:138-141`); keep `.dockTouch(actions.touch)` (now the menu) and the vertical drag on the same `Box`, both still dropped
  while editing.
- Hoist `editing` out: `SplitUiState.editing: SplitSide? = null` (in `dock/DockUiState.kt`), `DockActions.onSplitEdit: (SplitSide?) -> Unit = {}`.
  `draft` and `adding` stay local (visual). When `state.split.editing` becomes non-null, `LaunchedEffect(state.split.editing) { draft = stacks.of(it) }`.
  `onDone` calls `actions.onStackChange(side, draft)` then `actions.onSplitEdit(null)`; Back (`BackHandler` at `:107`) calls `actions.onSplitEdit(null)`.
  The `onEditing` parameter is deleted.
- Who holds `editing`: the `DockMenuController` (`val splitEditing: StateFlow<SplitSide?>`, set by `onAction(EDIT_WIDGETS, side)`, cleared by `onSplitEdit(null)`
  and by `onDockHidden()`).
- KDoc `:69-74`: replace "One tap shows Undo focus, two leave, a long press edits that half's stack" with "A long press opens the dock menu; Edit widgets
  edits the half that was pressed."

### New `dock/menu/DockMenuSheet.kt` (Sonnet, from this spec; stateless)
```kotlin
@Composable
fun DockMenuSheet(state: DockMenuState, onAction: (DockMenuAction) -> Unit, onDismiss: () -> Unit, onTouched: () -> Unit, onGone: () -> Unit, modifier: Modifier = Modifier)
```
- A `Box(fillMaxSize)` placed by the owner **outside** `BurnInProtection` and, in the dream, **inside** `RotatedContent`.
- Scrim: full size, `background(AuraDockColors.Scrim)` with alpha animated 0..1 (`tween(Slow)`), `clickable(indication = null) { onDismiss() }`.
- Sheet: `Modifier.align(BottomCenter).widthIn(max = AuraDockDockLayout.menuMaxWidth).wrapContentWidth()`, `clip(RoundedCornerShape(topStart = AuraDockRadii.sheet, topEnd = AuraDockRadii.sheet))`,
  `background(SurfaceRaised)`, padding `start/end = AuraDockSpacing.lg`, `top = AuraDockSpacing.smd`, `bottom = AuraDockSpacing.lg`; handle, then a gap
  `AuraDockSpacing.mdl`, then `Row(horizontalArrangement = spacedBy(AuraDockSpacing.smd))` of pills. A `pointerInput` on the sheet that observes (does not
  consume) any down in `PointerEventPass.Initial` and calls `onTouched()`; the sheet itself consumes taps that miss a pill so they do not reach the scrim.
- Rise: `Animatable` offset in px from the sheet's measured height (`onSizeChanged`), not `LocalView` (wrong when rotated), 1 to 0 on `softSpring()`;
  `alpha` and `blur` driven by one `Animatable(0f..1f)` on `tween(BlurToFocus, EasingEmphasized)`; leaving reverses both and then calls `onGone()`.
  `AnimatedVisibility` is not required; keep the sheet composed while leaving (`state.open == false` but not yet gone).
- Pill: new `DockMenuPill(text, primary: Boolean, onClick)` in the same file: `height(AuraDockSizes.pill)`, `clip(RoundedCornerShape(AuraDockRadii.pill))`,
  `background(if (primary) Accent else QuietPill)`, `padding(horizontal = AuraDockSpacing.lg)`, `Text(style = Button, color = if (primary) OnAccent else OnBackground, maxLines = 1)`.
  (`PrimaryPill` is `fillMaxWidth` and `QuietPill` is 40 dp with `Caption`, so neither fits as is; do not change them.)
- Labels: EXIT "Exit dock", UNDO_FOCUS "Undo focus", EDIT_WIDGETS "Edit widgets".

### `dock/DockRoute.kt` `DockScreen` (Opus)
New parameter `menu: DockMenuController?` (null: previews). It:
- builds `DockTouch(onLongPress = { pos, width -> tick(); menu.onLongPress(pos.x, width, template, splitEditing) })`;
- reports `menu.onDockConditions(showing = visible, promptShowing = prompt != null, stripShowing = notifications.isNotEmpty())` from a `LaunchedEffect`;
- sets `DockUiState.hint = menu.hint.visible`, `SplitUiState.editing = menu.splitEditing`, and `DockActions.onSplitEdit = menu::setSplitEditing`;
- the `touch` parameter is removed.
The sheet itself is drawn by the owners (below), not in `DockScreen`, so it sits outside the drift.

### `MainActivity.kt` (Opus)
- Replace `:289-301` with: `DockScreen(dockData, window, interactive = true, menu = standbyViewModel.dockMenu)`, then
  `DockMenuSheet(...)` fed from `standbyViewModel.dockMenu.menu.collectAsState()`.
- `BackHandler(enabled = menuOpen) { standbyViewModel.dockMenu.dismiss() }` inside the `"dock"` branch (composed after `:229`, so it wins while the menu is open).
- Remove imports of `UndoFocusPill`, `DockTouch` usage.

### `ui/viewmodel/StandbyViewModel.kt` (Opus)
- Delete `_undoFocusShowing`, `undoFocusShowing`, `undoHideJob`, `onDockDoubleTapped`, `onDockTapped` (`:524-550`). Keep `undoFocus()` minus the pill lines.
- Add `val dockMenu = DockMenuController(viewModelScope, dockFocus.focusOn, dockHints) { action, _ -> when (action) { EXIT -> dismissDock(); UNDO_FOCUS -> undoFocus(); EDIT_WIDGETS -> Unit } }`
  (EDIT_WIDGETS is handled inside the controller by setting `splitEditing`). Inject `DockHintStore`.
- `viewModelScope.launch { dockVisible.collect { if (!it) dockMenu.onDockHidden() } }` in `init`.

### `dock/DockDreamService.kt` (Opus)
- Inject `DockHintStore` and `EventLog`. Create `menu = DockMenuController(dreamScope, dockFocus.focusOn, hints) { action, _ -> when (action) { EXIT -> finish(); UNDO_FOCUS -> { events.log(FOCUS_UNDONE); dockFocus.undoFocus() }; EDIT_WIDGETS -> Unit } }`
  where `dreamScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)` cancelled in `onDetachedFromWindow`.
- Content (`:144-167`): `RotatedContent { Box { DockScreen(dockData, window, menu = menu); DockMenuSheet(...) } }`; delete the undo pill state and `UndoFocusPill`.
- Back: implement `OnBackPressedDispatcherOwner` on the service (an `OnBackPressedDispatcher` field, `setViewTreeOnBackPressedDispatcherOwner(this)` on the
  `ComposeView` next to the lifecycle owner, `:136-137`) and override
  `dispatchKeyEvent(event)`: if `event.keyCode == KEYCODE_BACK && dispatcher.hasEnabledCallbacks()`, call `dispatcher.onBackPressed()` on `ACTION_UP`, return true
  for both down and up; otherwise `super.dispatchKeyEvent(event)` (Back with nothing open still ends the dream, as today). The menu registers its Back through
  a Compose `BackHandler(enabled = menuOpen)` placed next to the sheet in both owners, so Split's edit and Add-widget sheet get Back in the dream too.
- `onDreamingStopped()`: `menu.onDockHidden()`.
- Comment `:130`: "touches reach the dock: a long press opens the menu; swipes work on the Split dock; controls take taps".

### Delete
`dock/UndoFocusPill.kt`, `dock/UndoFocusRules.kt`, `app/src/test/java/com/auradock/dock/UndoFocusRulesTest.kt`, `AuraDockMotion.UndoFocus` (`Motion.kt:42-43`),
the `DockUndoFocus` preview (`DockPreviews.kt:105-112`).

### `ui/theme/Motion.kt` (Sonnet)
```kotlin
/** How long the dock menu stays open with no touch on it: five seconds. */
const val DockMenuIdle = 5000
/** The first-dock hint: how long after the dock is showing (and no prompt is up) it appears. */
const val DockHintDelay = 1500
/** The first-dock hint: how long it stays before it fades out. */
const val DockHintShown = 6000
```

### `ui/theme/Dimens.kt` (Sonnet)
`AuraDockDockLayout.menuMaxWidth: Dp = 560.dp` ("the dock menu sheet's maximum width; it is as wide as its pills otherwise"). (Three pills at Button 18 sp with
24 dp padding are about 470 dp wide including gaps and sheet padding; 560 dp leaves room for larger font scales on a 914 dp-wide landscape.)

### `dock/DockPreviews.kt` (Sonnet)
Add `DockMenuThreeActions` (Split, Focus on), `DockMenuExitOnly` (Bold), `DockMenuRotated` (inside `RotatedContent(90)` in a portrait preview), `BoldHint`
(`dockFull.copy(hint = true)`). Remove `DockUndoFocus`.

### Docs (Sonnet)
`docs/engineering/A55_TEST_CHECKLIST.md`: rewrite the items at lines 119, 343, 366, 405 ("touch to close") to "Exit dock in the menu"; replace 455-457 (Undo focus) and
473-474 (Touch rules), 477 (double-tap while swiping), 478 (Long press to edit) with the 0.3.4 items in `04-release.md` section 5. `docs/privacy/ANALYTICS.md` row
`focus_undone`: "'Undo focus' in the dock menu (app and screensaver)". Onboarding: no text mentions double tap (see the mentions file); nothing to change.

## 4. Who writes what
**Opus part (lands first, one engineer):** `DockMenuRules.kt`, `DockMenuController.kt`, `DockTouch.kt`, the touch lines of `DockContent.kt`, `SplitDock.kt`
(long press removal and edit hoisting), `DockRoute.kt`, `MainActivity.kt`, `StandbyViewModel.kt`, `DockDreamService.kt` (menu, Back dispatcher, finish, focus),
the deletions, and the controller and rules tests. Until Sonnet lands, the Opus engineer uses a throwaway placeholder sheet only on a local branch, never committed;
or, better, Opus lands with `DockMenuSheet` stubbed as an empty composable with the final signature, and Sonnet fills it in.
**Sonnet part (after Opus):** `DockMenuSheet.kt` and `DockMenuPill`, `DockHint`, `DockHintStore.kt`, the `Motion.kt` and `Dimens.kt` tokens (Opus may add the
three Motion constants itself if it needs them first; then Sonnet does not), previews, docs, the Robolectric hint-store test.
Both parts are one commit for item 02 (squash or commit together); the Opus engineer reviews the Sonnet part for touch routing.

## 5. Edge cases
- **Rotation:** in-app dock is window-landscape (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE`, `MainActivity.kt:345`); turning between landscapes recreates the
  Activity but the controller lives in the ViewModel, so the menu stays open with its timer. In the dream, content is turned by `RotatedContent`; the sheet is
  inside it, so it rises from the dock's bottom in 0/90/180/270. A rotation change while open re-lays the sheet; no dismissal.
- **Notification strip:** the menu draws above it (later in the `Box`); the hint waits for the strip to clear before it starts.
- **Intention prompt (in-app first dock of the day):** long press on empty space opens the menu over the prompt; opening the menu clears focus
  (`LocalFocusManager.clearFocus()` in the owner when `open` turns true) so the keyboard goes; the hint waits for the prompt to go.
- **Long press on a control:** task checkbox, play/pause, intention ring: their `clickable` consumes the down, so the root detector does not see it and no menu
  opens (accepted per the decisions). A tap on them never opens anything. Long press on a checkbox's title (not a target) opens the menu.
- **Swipes:** a vertical move past touch slop is consumed by `detectVerticalDragGestures`, which cancels the pending long press (same as today's long-press-to-edit).
  Now playing's horizontal drag consumes too.
- **Burn-in:** the sheet is outside `BurnInProtection`, so it never drifts; the dock under the scrim keeps drifting (fine; it is covered). The detector stays
  keyed on `Unit` so the drift's per-frame recomposition never restarts it.
- **Session ending while open:** app: unplug ends an auto dock -> `dockVisible` false -> `onDockHidden()`; the pending action is dropped. Dream: the system
  stops the dream -> `onDreamingStopped` -> `onDockHidden()`.
- **Menu when Focus was already undone:** `focusOn` is false, so Undo focus is not offered. If Focus turns off while the menu is open (the user changes DND,
  `DndAction.Forget`), the frozen pill stays; choosing it calls `undoFocus()` only if `focusOn.value` is still true (otherwise just closes). No layout jump.
- **Choose then Back during the leave animation:** `open` is already false; Back is not enabled; the pending action runs once at `onSheetGone()`.
- **Exit in the dream:** `finish()` after the leave animation. `onDreamingStopped` sets `DREAM` inactive, DND restores after its 3 s grace as today.
- **Back in the dream:** menu open -> closes the menu; Split edit open -> closes edit (Add sheet first); nothing open -> ends the dream (unchanged).
- **Edit widgets in the dream:** reachable in code today (the dream passes a `DockTouch` and Split's long press set `editing`); whether it works on a device is
  not verified, see Q2. Back inside edit mode in the dream ends the dream today; fixed by the dispatcher above.
- **Edit widgets when edit mode is already open:** not offered (`dockMenuActions(splitEditing = true)`); the long press detector is off while editing anyway.
- **Template changed while open** (gallery cannot be open at the same time; another process could not): actions are frozen; Edit widgets on a non-Split dock is ignored.
- **Hint and the onboarding preview:** the preview (`OnboardingScreen.kt:181`) draws `DockContent` without `DockScreen`/menu, so no hint there; the first real dock gets it.
- **Process death while the hint shows:** the flag is written only after the 6 s or on menu open, so it shows again next time (acceptable).
- **API 26 to 36:** `Modifier.blur` needs API 31 (no-op below, so fade and rise only, as decided). `OnBackPressedDispatcher` and `setViewTreeOnBackPressedDispatcherOwner`
  are AndroidX, all levels. `DreamService.finish()` all levels. Long-press timeout from `ViewConfiguration` via Compose, all levels. Predictive back (API 34+) is not
  involved in a dream window.

## 6. Tests
New, plain JVM, `app/src/test/java/com/auradock/dock/menu/DockMenuRulesTest.kt`:
- `exit is always first`
- `undo focus only while focus is on`
- `edit widgets only on Split and not while editing`
- `one action is just exit`
- `the half is chosen by the press position`
- `the hint may start only when nothing else is on screen and it was never shown`
New, JVM with `kotlinx-coroutines-test` (`StandardTestDispatcher`, `advanceTimeBy`), `app/src/test/java/com/auradock/dock/menu/DockMenuControllerTest.kt`
(a fake `DockHintStore` behind an interface `HintFlag { fun shown(): Boolean; fun markShown() }`):
- `a long press opens the menu with the actions frozen`
- `a long press while open does nothing`
- `the menu closes after five seconds with no touch`
- `a touch on the sheet restarts the five seconds`
- `choosing an action closes first and runs it once when the sheet is gone`
- `dismissing drops the pending action`
- `the dock hiding closes the menu and drops the pending action`
- `undo focus does nothing if focus went off while open`
- `edit widgets sets the split editing side and closing edit clears it`
- `the hint shows after 1.5 s and hides after 6 s, then is marked shown`
- `the hint waits for the prompt and the strip`
- `opening the menu before the hint marks it shown and it never appears`
- `the hint never shows when already shown`
New Robolectric `app/src/test/java/com/auradock/robolectric/DockHintStoreTest.kt`: `the flag starts false and stays true once marked`.
Delete `app/src/test/java/com/auradock/dock/UndoFocusRulesTest.kt` (3 tests). No other existing test references the removed code (checked: only that file).

## 7. What must not change
- Split swipes per half and their look; Now playing drag and play/pause; Split's edit panel and Add widget sheet themselves (only how they are opened and closed).
- `DockFocusController` (its logic, timing, persistence); `undoFocus()` semantics; DND restore after the 3 s grace; sessions.
- The orientation gate, `RotatedContent`'s rotation maths, the in-app dock's window orientation and system-bar handling.
- Burn-in drift range and period; the dock's look under the menu; the intention prompt.
- `AuraSheet` (used by the app's other sheets), `PrimaryPill`, `QuietPill`.
- Analytics events and the scrubber (item 02 adds none). The dream now logs `focus_undone` like the app (Q3).

## 8. Evidence to bring back
- Test summary with every test name in section 6.
- Screenshots (`adb -s emulator-5554 exec-out screencap -p`): menu open on Bold (Exit only), on Split with Focus on (three pills), in the dream in both
  landscapes (`adb -s emulator-5554 emu sensor set acceleration 9.81:0:0` and `-9.81:0:0`), one mid-rise frame if possible; the hint on the first dock.
- A short screen recording (`adb -s emulator-5554 shell screenrecord --time-limit 15 /sdcard/menu.mp4`) of open, 5 s idle dismiss, and Exit.
- `adb -s emulator-5554 logcat -s DockFocus DockDream` lines for Undo focus from the menu in the app and in the dream (`Focus off, restored ...`) and the dream ending on Exit.
- `adb -s emulator-5554 shell settings get global zen_mode` before and after Undo focus.
- Confirmation that the literal check in `docs/design/DESIGN.md` ("Adding a token") prints nothing for the new files.

## 9. Open questions (with recommendations)
- **Q1. Exit in the dream: `finish()` or `wakeUp()`?** The brief says "finishes the dream"; today's double tap calls `finish()`. `finish()` lets the phone
  fall asleep unless there was recent user activity (there was: the tap), so it usually lands on the lock screen; `wakeUp()` (public from API 29) is Android's
  "leave the screensaver to use the phone". *Recommendation:* keep `finish()` for parity with 0.3.3; revisit if A55 testing shows the screen going dark.
- **Q2. Does Split (and so Edit widgets) work in the dream today?** `SplitDock` composes two `BackHandler`s unconditionally (`SplitDock.kt:106-107`);
  activity-compose 1.13 throws if neither a `NavigationEventDispatcherOwner` nor an `OnBackPressedDispatcherOwner` is found, and `DockDreamService` provides
  neither. Whether Compose UI provides a default navigation-event owner could not be determined from the code. If it does not, the Split template already
  crashes in the screensaver in 0.3.3. *Recommendation:* Opus checks this first on the emulator (Split template, start the dream); the dispatcher owner in
  section 3 is needed for Back anyway and fixes that crash if it exists, so keep Edit widgets in the dream.
- **Q3. `focus_undone` from the dream.** The dream never logged it. *Recommendation:* log it (existing event, no new property), so the event means "used on the dock" everywhere.
- **Q4. Hint placement vs the session line.** Every live dock has a session, and `SessionLine` sits at bottom centre (`DockContent.kt:139-145`,
  `sessionLineBottom` 12 dp); the hint at the safe-area bottom (24 dp) would overlap it on most templates. *Recommendation:* hide the session line while the
  hint is visible (6 s), hint at `padding(bottom = AuraDockDockLayout.safeVertical)`.
- **Q5. Upgraders and the hint.** "First dock session ever" would skip everyone upgrading from 0.3.3, who are exactly the people who lose double tap.
  The new flag is absent on upgrade, so by default they see it once. *Recommendation:* keep that (show once to upgraders too).
- **Q6. AuraSheet.** The decision mentions the style-guide sheet; `AuraSheet` is full width, draggable, uses `BackHandler` and the window height. *Recommendation:*
  new `DockMenuSheet` with the same tokens; do not change `AuraSheet`.
- **Q7. Backup of the hint flag.** `res/xml/backup_rules.xml` and `data_extraction_rules.xml` are include-only (`auradock.db`, `auradock_prefs.xml`,
  `auradock_focus_settings.xml`, `auradock_split.xml`), so a new `auradock_dock_hints.xml` is not backed up. *Recommendation:* leave it so; a restored phone
  shows the hint once more, which is harmless. Do not put the flag in `auradock_prefs.xml`.
- **Q8. Which half "Edit widgets" edits.** Not in the brief. *Recommendation:* the half under the long press (stored on open), as the old long press did.
- **Q9. Menu during the intention prompt.** *Recommendation:* allowed (it is the only way out besides Back); keyboard dismissed on open.
- **Q10. Compose UI tests.** The project has no `ui-test-junit4`; gesture routing (tap on checkbox does not open the menu, long press does, swipe still works)
  can only be checked on the emulator. *Recommendation:* add `androidx.compose.ui:ui-test-junit4` (testImplementation) and `ui-test-manifest`
  (debugImplementation) and Robolectric Compose tests `DockGestureTest`: `a tap on the dock opens nothing`, `a long press opens the menu`,
  `a tap on a task checkbox only ticks`, `a vertical swipe on Split changes the half and opens no menu`. If not approved, those four become emulator steps in 04.
- **Q11. Style guide "nothing bouncy".** `softSpring()` has damping 0.9 (a hair of overshoot), which `DESIGN.md` calls "a little overshoot". It is the guide's own
  sheet spring, so no conflict; noted only.
