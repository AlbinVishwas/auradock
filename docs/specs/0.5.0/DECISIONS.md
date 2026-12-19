# 0.5.0 decisions

Every call made during 0.5.0 that the brief did not spell out. Newest phase last.

## Phase 1: dock fixes

**Bold template left thin lines at the left and bottom (root cause).**
The dock's burn-in protection moved the whole dock with `offset(+x, -y)`. Moving the content layer right and up exposed a strip of the app's own
`ScreenBackground` (blue-black `#03060F`) on the left and bottom edges. On top of that, `ScreenBackground` paints a status-bar fade scrim, and it was
drawn over the dock's top edge (a ~32 px navy band). Bold is the template with a pure black background, so the leak showed most there. Measured before the fix
(Bold, 20:9, drift pinned to its maximum): left edge avg RGB (4, 16, 47), bottom (4, 15, 43), top (3, 6, 15). After: 0, 0, 0 on every edge.

**Fix at the source, no padding.**
- `BurnInProtection` now lays the drifting layer out 4 dp (`AuraDockMotion.BurnInRangeDp`) larger than the screen on every side and moves it inside that
  bleed, so the drift can never expose what is behind the dock.
- `ScreenBackground(statusScrim = false)` while the dock is on screen (`MainActivity`), so the scrim stays on the app's own screens only.
- `DockDreamService` sets `layoutInDisplayCutoutMode = SHORT_EDGES` so the screensaver also runs under a cut-out.

**Exit dock and Timer moved out of the long-press menu into one tap control group.**
A tap on the dock shows a small glass group ("Exit dock" and "Timer") at the bottom centre, 24 dp above the system bars and display cut-out
(`DockControls.kt`); it fades after 4 s (`AuraDockMotion.DockControlsShown`) and any touch on it keeps it up. A long press keeps End or Start Focus,
Edit widgets, the mic, Cancel and Done. The old `EXIT` action is no longer in the menu list (the enum value stays; the control group uses it).

**Colour option removed from the long-press menu.** The colours are still chosen on the template's own page in Templates.

**Bold shows no alarm.** Removed the floating alarm from Bold only; Digital (and every other template that shows one) keeps its alarm. Because Bold no
longer shows it, its page in Templates no longer has a "Next alarm" tile either (the tile would have been untrue).

**Hosts that could not be checked.** The Galaxy A55 (RZCY40Q6A6A) was not connected, so the "every template fills the screen on the A55" check was not run
there. Checked on the emulator at 20:9 (2400x1080), at 16:9 (1920x1080) and with the punch-hole cut-out overlay instead (see PROGRESS.md). The emulator can
only reach one landscape direction (ROTATION_90), so reverse landscape was not checked.

## Phase 2: user flow and quick timer

- Home had no entry for a timer at all (the timer lived on the Focus tab behind a Timer segment). Home now has a quick row with a "Timer" button
  (and "Show timer" while one runs). The slot beside it is for Ben (Phase 6).
- The quick timer presets changed from 5/15/25/50 to **5/10/15/25/45** minutes as the brief says; Custom opens the wheel (max 24 h, as before).
- The last-used duration is shown first and selected. It is kept in its own prefs file (`auradock_quick_timer`), a number only.
- A chip starts the timer at once. No Start button on the chips; the Custom wheel keeps its own "Start timer".
- On the dock a tap on a timer chip needs 3 taps (tap the dock, Timer, chip). The brief's 2-tap target is met from Home (Timer, chip).
- No flow is above 3 taps (see the table in PROGRESS.md), so there is nothing to propose under 2.3.

## Phase 3: templates page

- Grid cards show the snapshot and the name only; the one-line description is gone. A card is the snapshot at a fixed aspect ratio plus one line
  (`maxLines = 1`), so every card is the same size.
- The description is on the template's own page (it already was; kept).
- Coming-soon cards show only the title; the "Thanks for your interest." reply moved into the badge so nothing is lost.
- Spotted, not changed (outside this phase): at font scale 1.3 with display size Largest the bottom bar's "Templates" label is cut to "Templat".
