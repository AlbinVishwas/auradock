# 0.3.6 StandBy redesign: plan

Sources: `docs/design/MOTION_STUDY.md` (motion), `docs/design/STYLE_GUIDE.md` (colour, type, spacing). Tokens: `ui/theme/Motion.kt`
("StandBy motion" block, added in the groundwork commit). The one commit rule for every swipe is `motion/SwipeCommit.kt` (`swipeCommit`):
a release past `CommitShare` (30% of a page) or a flick of at least `FlickVelocityDp` (600 dp/s) switches; a flick wins over distance.

## 1. Navigation model (B1)

```
            Widgets page  ⟷  Clocks page
            (Split dock)      ↑↓ faces in gallery order:
                              Bold, Classic, Focus, Minimal, Productivity, World (only while `world_template` is on)
```

- Two horizontal pages, Widgets on the left and Clocks on the right (StandBy puts widgets to the left of the clock).
- The dock opens on the last page used. Default: Clocks. On Clocks it shows the last face used. Default: Bold.
- Clock faces are `DockTemplate.available` (which already drops World when the flag is off) minus `SPLIT`, in the gallery's order.
  Coming soon cards are not templates and never appear. The face list does not wrap: swiping past Bold or the last face settles back.
- Where it is kept: `TemplateRepository` (the same prefs file) gains `page` (`WIDGETS` / `CLOCKS`) and `face` (a clock template).
  `selected`, which the rest of the app already reads (the gallery's "In use", thumbnails, dock brightness, analytics), stays and becomes
  derived: `SPLIT` on the Widgets page, otherwise the face. Migration on first read: a saved `SPLIT` means Widgets page with face Bold;
  any other saved template means Clocks page with that face. The gallery's "Use this dock" sets the page (Split) or the face and the
  Clocks page (any other template), so the gallery and the dock never disagree.
- Analytics: `template_changed` gains `source` = `dock_swipe` or `gallery` (allow-listed in the scrubber with a test). A face swipe
  logs it with `dock_swipe`. A page swipe to Widgets logs `split` with `dock_swipe`, and a page swipe back logs the face. The gallery
  logs `gallery`. The local event log keeps one detail string, so the detail becomes `template:source` (as `widget_added` already does).

### Files

- New `dock/nav/DockNav.kt`: the pure rules: `clockFaces(worldOn)`, `DockPage`, `facesAround(face)`, `pageAfter(...)`, and the drag axis lock.
- New `dock/nav/DockPager.kt`: the two pages and the face stack, drawn with `graphicsLayer` lambdas reading `Animatable`s (no
  recomposition per frame), and the gesture detector.
- `dock/DockRoute.kt`: `DockScreen` draws `DockPager` instead of a single `DockContent`, and applies the edit-mode transform (B2).
- `dock/TemplateRepository.kt`, `dock/DockData.kt`, `ui/viewmodel/StandbyViewModel.kt` (setters plus analytics source),
  `analytics/AnalyticsScrubber.kt`, and `docs/privacy/ANALYTICS.md`.

### Transitions

- **Horizontal (§3).** The page follows the finger 1:1. The outgoing page scales toward `PageScaleAway` (0.8), rounds its corners up to
  `PageCornerMax` (24 dp) and dims to `PageDimMin` (0.3) in step with its position. The incoming page starts `PageEnterOffset` (15%) of
  the width away, at 0.3 brightness, and comes in at scale 1 as it nears rest. The settle is `pageSpring()` started with the release
  velocity. Opacity, scale and corners are functions of position only (not time).
- **Vertical (§2).** Faces are cards one screen high with a `FaceGap` (6% of the height) dark gap and rounded corners (up to
  `PageCornerMax` while moving, 0 at rest). The incoming face starts at `PageDimMin` brightness and reaches 1 only at rest. The outgoing
  face dims as it leaves. The settle is `pageSpring()` with the release velocity.

## 2. How the gestures share the dock

The pager's detector runs on the Main pass at the pager's level, so the controls inside see every event first:

| Gesture | Who takes it | How they stay apart |
|---|---|---|
| Tap | Task circles, task rows, Now playing buttons (children) | A tap never passes touch slop, so the pager never starts. |
| Long press | `DockTouch` (Initial pass, edit mode) | It fires only if the finger stayed within slop for the long-press time, so a drag can never be a long press. Once it fires it consumes the rest of the press, and the pager sees consumed changes and stays out. |
| Horizontal drag | The pager (page change) | The axis is locked at slop, by the larger component. If a child already consumed the movement (Now playing's scrubber), the pager does not start. |
| Vertical drag, Clocks page | The pager (face change) | Same lock. |
| Vertical drag, Widgets page | `SplitDock`'s stack drag, exactly as now | The pager ignores vertical drags on the Widgets page; SplitDock's `detectVerticalDragGestures` (a child) keeps them. |
| Anything while edit mode or Split's widget editor is open | No page or face change | The pager is disabled while either is open. |

- **Burn-in drift** is an offset on the whole dock (`BurnInProtection` in `DockRoute`), outside the pager. Drags use position deltas,
  so the drift never adds to a drag, and pages and faces move inside the drifting frame.
- **Screensaver.** The dream draws the same `DockScreen` inside `RotatedContent`, so pages, faces and edit mode are the same there.
  On the emulator's Android 16, SystemUI's dream overlay takes vertical swipes for itself (up wakes the phone, down opens the shade), as
  found in 0.3.4. Face swipes may therefore not reach the dock in the screensaver; page swipes and long press do. This is the platform,
  not a choice: it goes on the A55 checklist, and it is no reason to remove either gesture.
- **Rotation.** `RotatedContent` turns the dock with a `graphicsLayer` rotation (0/90/180/270). Compose hit-testing maps pointer
  positions through the layer, so a pointer input inside receives the dock's own landscape coordinates: a swipe up on the screen, as
  the user sees the dock, is a swipe up in the dock's coordinates at every rotation. The pure function
  `screenToDock(dx, dy, degrees)` in `DockNav.kt` states the mapping. A Robolectric test drives real swipes through `RotatedContent`
  at 0, 90, 180 and 270 and checks that "up on screen" moves to the next face each time.

## 3. Edit mode (B2), replacing the menu sheet

- `DockMenuController` stays as the state behind it, with its rules, timers, hint, Undo focus rule and 0.3.5 caption. `open` now means
  "edit mode is up". It gains `DONE` (always offered, last) and `editPage` (which page the long press was on). `dockMenuActions` keeps its
  rules: Exit always first, Undo focus only while focus is on and not already undone, Edit widgets only on the Widgets page while Split's
  editor is closed, then Done.
- Bold colour dots show under the card when the face is Bold. Picking one calls the existing `setBoldPalette`, which swaps the colour over
  `ColourSwap`. It does not close edit mode; it restarts the idle timer.
- The transform is in `DockScreen`, one `Animatable` 0..1:
  - Entering: the face scales from 1 to `EditScale` around the centre and rounds its corners to `PageCornerMax`, over `EditEnter`
    (270 ms) with `EasingStandBy`.
  - Behind it, the ground lifts from black to `SurfaceRaised` (#1C1C1E, the style guide's raised surface).
  - The labels (the template name above, the dots, Edit widgets and the action row below) fade in over the last third. The dots also
    slide up over `PickerIn`.
  - Leaving reverses it over `EditExit` (130 ms).
- The layer on top (`DockMenuLayer`, still drawn outside the burn-in drift by the app and the dream) holds the name, dots and action
  pills. A tap anywhere that is not a control, Done, Back, or `DockMenuIdle` with no touch closes it. Actions run when the exit
  animation ends (`onSheetGone`, as now).
- The old sheet (`DockMenuSheet.kt`) and its scrim and blur are deleted. `DockMenuSheetTest` becomes `DockEditModeTest` with the same
  checks, moved to the new UI.

## 4. Minute roll (B3)

- `BoldLayout` plans the whole string. The ink-centred layout can shift every glyph when a digit of a different ink width comes in.
  Approach: plan the old and the new string separately.
  - Changed slots (same index, different character; every slot when the length changes, as in 9:59 → 10:00) draw the old glyph at its
    old place moving from 0 to −H and the new glyph at its new place moving from +H to 0. H is the dock's height, the clip is the dock's
    bounds, and all changed slots move together as one strip.
  - Unchanged slots stay exactly still when their planned position is the same. When ink-centring moves them, they glide from the old
    place to the new one over the same `MinuteRoll`, on the same curve, with no fade (the reel's still digits are fixed-width; ours are
    not).
  - The colon never moves vertically.
  - `MinuteRoll` with `EasingStandBy`. No fade, scale or blur. Colours and the translucent overlaps are drawn the same way as at rest,
    because the same draw code renders each glyph with a translation.
- `changedSlots(old, new)` is a pure function with tests: 13:59 → 14:00 moves slots 1, 3 and 4 (`3`→`4`, `5`→`0`, `9`→`0`; the colon at 2
  and the leading `1` stay). 14:02 → 14:03 moves slot 4 only.
- Other templates: decided per template by the B3 implementer, and listed in `DECISIONS.md` (roll where the minute digits are drawn as
  separable glyphs, crossfade kept where they are not).

## 5. Stack settle (B4), app motion (B5), colours (B10)

- **B4.** `SplitDock.settle()` uses `swipeCommit` and `pageSpring()` started with the release velocity (a `VelocityTracker` in the drag
  detector). `AuraDockSplit.CommitShare` and the unused `FlickVelocity` move to the shared tokens.
- **B5.**
  - App screen transitions (`MainActivity`'s `AnimatedContent`): the outgoing screen dims and recedes slightly, and the incoming one rises
    in. Durations come from tokens.
  - `AuraSheet` uses `pageSpring()`.
  - The gallery pager snaps with `pageSpring()` from the fling velocity, and its neighbours dim with position.
  - Every raw duration or easing outside `ui/theme` moves to `Motion.kt` (except the files B3 and B4 own).
- **B10.** Six named dock text colours in `Color.kt` (primary, secondary and tertiary, by day and by night). `AuraDockSplitTones` and
  every dock text or icon that uses the grey tones switch to them. Unchanged: the Bold digits and palettes, coral, the ring dots, the dim
  "done" and inactive greys (#5C5C5C and darker, which are states, not text tones), and app screens.

## 6. Who builds what, and merge order

| Item | Who | Files (owner) |
|---|---|---|
| B1, B2 | main (Opus) | `dock/nav/*`, `DockRoute`, `DockContent` (touch only), `dock/menu/*`, `TemplateRepository`, `DockData`, `StandbyViewModel`, `MainActivity` (dock branch), `DockDreamService`, scrubber |
| B3 | worktree agent (Opus) | `BoldClock`, `BoldLayout`, `ClockWidget`, the other templates' clocks |
| B4 | worktree agent (Sonnet) | `SplitDock` |
| B5 | worktree agent (Sonnet) | `MainActivity` (transitions only), `AuraSheet`, `TemplateGalleryScreen`, `BurnInProtection` and the rest of section 10 |
| B10 | worktree agent (Haiku) | `Color.kt`, dock text colour uses, `STYLE_GUIDE.md` / `DESIGN.md` colour rows |

The main session merges them one at a time (B10, B4, B3, B5, then B1 and B2) and runs the full suite after each merge.
