# Double-tap, Undo focus and leave-the-dock mentions

Search: `git grep -n -I -i -E` over all tracked files (build/ and .gradle/ excluded; binary files skipped). Patterns, case-insensitive: double tap / double-tap / doubletap / double_tap / onDoubleTap / detectTapGestures / tap twice / tap two times / twice to; Undo focus / UndoFocus / undo_focus; to exit / to leave / exit the dock / exit dock / close the dock. All search groups ran; none failed.

## App code

47 matches.

| File | Line | Matching line | Label |
|---|---|---|---|
| app/src/main/java/com/auradock/MainActivity.kt | 77 | import com.auradock.dock.UndoFocusPill | Undo focus pill |
| app/src/main/java/com/auradock/MainActivity.kt | 289 | // One tap shows "Undo focus" (Focus on), two taps leave; swipes and a long press belong to the Split template. | code comment |
| app/src/main/java/com/auradock/MainActivity.kt | 293 | touch = DockTouch(onSingleTap = { standbyViewModel.onDockTapped() }, onDoubleTap = { standbyViewModel.onDockDoubleTapped() }) | implements double tap |
| app/src/main/java/com/auradock/MainActivity.kt | 295 | val undoShowing by standbyViewModel.undoFocusShowing.collectAsState() | Undo focus pill |
| app/src/main/java/com/auradock/MainActivity.kt | 296 | UndoFocusPill( | Undo focus pill |
| app/src/main/java/com/auradock/MainActivity.kt | 298 | onUndo = { standbyViewModel.undoFocus() }, | Undo focus pill |
| app/src/main/java/com/auradock/dock/DockDreamService.kt | 130 | isInteractive = true  // touches reach the dock: one tap shows "Undo focus", two leave, swipes and a long press work on the Split dock | code comment |
| app/src/main/java/com/auradock/dock/DockDreamService.kt | 148 | delay(AuraDockMotion.UndoFocus.toLong()) | Undo focus pill |
| app/src/main/java/com/auradock/dock/DockDreamService.kt | 158 | onDoubleTap = { finish() } | implements double tap |
| app/src/main/java/com/auradock/dock/DockDreamService.kt | 161 | UndoFocusPill( | Undo focus pill |
| app/src/main/java/com/auradock/dock/DockDreamService.kt | 163 | onUndo = { dockFocus.undoFocus(); undoShowing = false }, | Undo focus pill |
| app/src/main/java/com/auradock/dock/DockPreviews.kt | 105 | /** The dock after a touch, with Focus on: the "Undo focus" control shows for four seconds. */ | code comment |
| app/src/main/java/com/auradock/dock/DockPreviews.kt | 108 | private fun DockUndoFocus() = com.auradock.ui.theme.AuraDockTheme { | Undo focus pill |
| app/src/main/java/com/auradock/dock/DockPreviews.kt | 111 | UndoFocusPill(visible = true, onUndo = {}, modifier = androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.TopCenter).padding(top = com.auradock.... | Undo focus pill |
| app/src/main/java/com/auradock/dock/DockTouch.kt | 3 | import androidx.compose.foundation.gestures.detectTapGestures | implements double tap |
| app/src/main/java/com/auradock/dock/DockTouch.kt | 12 | * What touching the dock does, the same in the app and in the screensaver: a single tap only shows "Undo focus" (when Focus is on), a | code comment |
| app/src/main/java/com/auradock/dock/DockTouch.kt | 13 | * double tap leaves the dock. Swipe (change widget) and long press (edit) belong to the Split template. | code comment |
| app/src/main/java/com/auradock/dock/DockTouch.kt | 15 | data class DockTouch(val onSingleTap: () -> Unit = {}, val onDoubleTap: () -> Unit = {}) | implements double tap |
| app/src/main/java/com/auradock/dock/DockTouch.kt | 27 | detectTapGestures( | implements double tap |
| app/src/main/java/com/auradock/dock/DockTouch.kt | 29 | onDoubleTap = { latestTouch.onDoubleTap() }, | implements double tap |
| app/src/main/java/com/auradock/dock/UndoFocusPill.kt | 26 | * A small "Undo focus" control that fades in on the dock after a touch and goes by itself ([visible] is driven for a few seconds by the | code comment |
| app/src/main/java/com/auradock/dock/UndoFocusPill.kt | 31 | fun UndoFocusPill(visible: Boolean, onUndo: () -> Unit, modifier: Modifier = Modifier) { | Undo focus pill |
| app/src/main/java/com/auradock/dock/UndoFocusRules.kt | 5 | /** Show the small "Undo focus" control for a few seconds (Focus is on and not already showing the control). */ | code comment |
| app/src/main/java/com/auradock/dock/UndoFocusRules.kt | 8 | /** Nothing: a single tap never leaves the dock (a double tap does). */ | code comment |
| app/src/main/java/com/auradock/dock/UndoFocusRules.kt | 12 | /** A single tap only shows "Undo focus", and only when there is a Focus to undo and the control is not already showing. */ | code comment |
| app/src/main/java/com/auradock/dock/split/SplitDock.kt | 72 | * One tap shows "Undo focus", two leave, a long press edits that half's stack. At least one half always shows the time; if neither does the | code comment |
| app/src/main/java/com/auradock/focus/DockFocusController.kt | 42 | private var undone = false // "Undo focus" was used: no Focus for the rest of this dock session | code comment |
| app/src/main/java/com/auradock/focus/DockFocusController.kt | 45 | /** True while we have Focus (Do Not Disturb) switched on for the dock. The dock offers "Undo focus" only then. */ | code comment |
| app/src/main/java/com/auradock/focus/DockFocusController.kt | 62 | * "Undo focus": puts Do Not Disturb (and any loaned Favourite marks) back to the user's own state now, without ending the dock. Focus | code comment |
| app/src/main/java/com/auradock/focus/DockFocusController.kt | 66 | fun undoFocus() { | Undo focus pill |
| app/src/main/java/com/auradock/ui/theme/Motion.kt | 42 | /** How long "Undo focus" stays on the dock after a touch: four seconds. */ | code comment |
| app/src/main/java/com/auradock/ui/theme/Motion.kt | 43 | const val UndoFocus = 4000 | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 524 | private val _undoFocusShowing = MutableStateFlow(false) | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 526 | /** True for a few seconds after a touch on the dock while Focus is on: the "Undo focus" control shows. */ | code comment |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 527 | val undoFocusShowing: StateFlow<Boolean> = _undoFocusShowing.asStateFlow() | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 530 | /** A touch on the in-app dock: the first shows "Undo focus" (if there is Focus to undo), the next closes the dock. */ | code comment |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 531 | /** A double tap leaves the dock (a single tap never does). */ | code comment |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 532 | fun onDockDoubleTapped() { | implements double tap |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 534 | _undoFocusShowing.value = false | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 539 | when (tapOnDock(dockFocus.focusOn.value, _undoFocusShowing.value)) { | implements double tap |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 541 | _undoFocusShowing.value = true | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 544 | kotlinx.coroutines.delay(AuraDockMotion.UndoFocus.toLong()) | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 545 | _undoFocusShowing.value = false | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 552 | /** "Undo focus": Do Not Disturb goes back to how it was, for this dock session; the dock stays open. */ | code comment |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 553 | fun undoFocus() { | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 555 | _undoFocusShowing.value = false | Undo focus pill |
| app/src/main/java/com/auradock/ui/viewmodel/StandbyViewModel.kt | 557 | dockFocus.undoFocus() | Undo focus pill |

## User-facing strings and onboarding text

1 matches.

| File | Line | Matching line | Label |
|---|---|---|---|
| app/src/main/java/com/auradock/dock/UndoFocusPill.kt | 46 | ) { Text(text = "Undo focus", style = AuraDockTypography.SmallAction, color = AuraDockColors.OnBackground) } | text shown to the user |

## Tests

2 matches.

| File | Line | Matching line | Label |
|---|---|---|---|
| app/src/test/java/com/auradock/dock/UndoFocusRulesTest.kt | 6 | class UndoFocusRulesTest { | test |
| app/src/test/java/com/auradock/dock/UndoFocusRulesTest.kt | 7 | @Test fun `the first touch with Focus on shows Undo focus`() { | test |

## Docs (including docs/engineering/A55_TEST_CHECKLIST.md)

11 matches.

| File | Line | Matching line | Label |
|---|---|---|---|
| docs/engineering/A55_TEST_CHECKLIST.md | 81 | - [ ] **Bumping or picking up while docked does not close the dock.** | unrelated match |
| docs/engineering/A55_TEST_CHECKLIST.md | 119 | - [ ] **Touch and Back close the dock.** | doc |
| docs/engineering/A55_TEST_CHECKLIST.md | 343 | - [ ] **Already docked.** With the dock or the screensaver showing, no pill. Close the dock by touch while on the stand: | doc |
| docs/engineering/A55_TEST_CHECKLIST.md | 366 | - [ ] **Summary appears on a real undock.** Dock for at least two minutes, then touch the screen to close the dock (try it after "Dock now", | doc |
| docs/engineering/A55_TEST_CHECKLIST.md | 379 | "0 tasks done". A task ticked while the app is open during a session counts: close the dock, tick a task within three seconds and | unrelated match |
| docs/engineering/A55_TEST_CHECKLIST.md | 455 | - [ ] **Undo focus.** Dock (Focus on, Do Not Disturb access allowed). Touch the screen once. Pass: a small "Undo focus" pill fades in at the top for 4 seconds | doc |
| docs/engineering/A55_TEST_CHECKLIST.md | 457 | stays open. (Changed in 0.3.0: a single tap never closes the dock, with Focus on or off; double tap closes it. See the World and Split section.) | doc |
| docs/engineering/A55_TEST_CHECKLIST.md | 473 | - [ ] **Touch rules, app and screensaver.** Dock (Focus on). One tap: only "Undo focus" shows (nothing else, never closes). Double tap: the dock closes. Do t... | doc |
| docs/engineering/A55_TEST_CHECKLIST.md | 474 | with the screensaver running on the stand (touch is now on in the dream). With Focus off a single tap does nothing, a double tap still leaves. | doc |
| docs/engineering/A55_TEST_CHECKLIST.md | 477 | swipe starting on the left must never move the right. No accidental double-tap exit while swiping. | doc |
| docs/privacy/ANALYTICS.md | 38 | \| `focus_undone` \| none \| "Undo focus" used on the dock \| | doc |

## Other

0 matches.

No matches.

## Totals

- App code: 47
- User-facing strings and onboarding text: 1
- Tests: 2
- Docs (including docs/engineering/A55_TEST_CHECKLIST.md): 11
- Other: 0
- Total: 61
