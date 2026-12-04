# 0.3.6 decisions (Play prep and the StandBy redesign)

One line each, for review. "Main" is the principal session; agents' decisions are marked with their item.

## Process
- The brief says both "carry straight on to Part B" and "wait for my continue". I followed the explicit "don't stop" and went on.
- The 0.3.5 bundle is copied to `dist/AuraDock-0.3.5-15.aab`. `dist/` is gitignored, so B's build cannot overwrite it.
- Your uncommitted `.gitignore` line for `docs/design/reference/` went into the A2 commit. `MOTION_STUDY.md` went into the groundwork commit.
- STYLE_GUIDE's motion section (sheet spring 0.9/380, the 300 ms blur crossfade for dock digits, 88% carousel neighbours) disagrees with MOTION_STUDY. Your brief settles each point (sheets use `pageSpring()`, the minute rolls), so I treated that as your answer rather than a conflict to ask about. STYLE_GUIDE's motion section is updated to match in B9.

## Part A
- A1: renamed the title in code comments too, and in the A55 checklist. PRIVACY.md still says "people who can always reach you" (its wording is part of the published policy, so A4's mismatch list carries it rather than editing the policy).
- A2: release flags were confirmed from the packaged release manifest (versionCode 15, targetSdk 36, no `android:debuggable`) and `build.gradle.kts` (minify and shrink on). `aapt2` cannot read the bundle's proto manifest here and bundletool is not installed.

## Part B: motion tokens
- Added beyond the MOTION_STUDY table, each derived from it:
  - `PageEnterOffset` 0.15 (§3, the 15% start).
  - `FaceGap` 0.06 (§4 pitch, reused for §2's gap).
  - `EditEnter` 270 ms (§5, ~8 frames).
  - `PageStiffness` 400.
- The commit rule is one shared function, `swipeCommit`. The distance threshold is 30%, the existing Split `CommitShare`. The flick threshold is 600 dp/s, the Split `FlickVelocity` (900, never used) lowered so a short flick on a 412 dp-high dock counts. A flick wins over distance, even against the drag.

## Part B: navigation and edit mode (B0 plan)
- Widgets is the left page and Clocks the right, as in StandBy.
- Faces do not wrap around; past either end the face settles back.
- `selected` stays the single "what is in use" value the rest of the app reads. It is derived from the new `page` and `face`.
- `template_changed` detail becomes `template:source` in the local log, the same pattern as `widget_added`.
- Gestures are off while edit mode or Split's widget editor is open: no face or page swipes in edit mode.
- A tap anywhere that is not a control (including on the card itself) closes edit mode, like Done.
- Picking a colour dot keeps edit mode open and restarts its idle timer.
- Face swipes in the screensaver depend on SystemUI not taking vertical swipes. That goes on the A55 checklist; no gesture was removed for it.
- Minute roll: unchanged digits that the ink-centred layout moves glide to their new place in the same 320 ms; slots whose position does not change stay perfectly still.
- B10: the dim "done" and inactive greys (#5C5C5C and darker) are states, not text tones, and are unchanged.

## Part B: as built (main)
- The pages sit side by side and follow the finger 1:1. The page being left shrinks toward 0.8, rounds and dims to 0.3; the page coming in brightens from 0.3. The reel's "starts about 15% away" is where the incoming page typically is at release, so it is not a separate offset. The unused `PageEnterOffset` token was removed.
- Corners reach their full 24 dp a quarter of the way through a move and are square at rest.
- Pages and faces are composed only while on screen, so at rest only one page is composed. The neighbour composes on the first frame of a drag.
- The face list is read once per dock, so a World flag change applies from the next dock.
- Swipes are also off while the morning question is up, so its text field never moves under a drag.
- Done is the close control, not a `DockMenuAction`, so `dockMenuActions` and all its existing tests are unchanged.
- Edit mode's controls sit in one row under the card: the dots on the left, the pills on the right. The pills are 36 dp small pills in 48 dp touch targets. Two rows do not fit in the 14% band under a 0.72 card on a 412 dp-high dock.
- The name above the card is the template's label ("Split" on the Widgets page, as in the gallery).
- Edit mode's frame and the overlay each run their own copy of the same animation, started together. That keeps the face's scale inside the burn-in drift and the controls outside it, as before.
- The labels and dots come in during the last `PickerIn` (130 ms) of the 270 ms entry, sliding up as they fade (§5 and §6).
- Picking a colour crossfades Bold over `ColourSwap` (80 ms, about two frames).
- Performance: opening edit mode first recomposed the whole dock, because `DockScreen` read the menu state, and the Bold layout ran again. The open state is now read only by the frame and by the pager's gesture check. Janky frames fell from 18.8% to 0–2%.
- B1 and B2 share `DockRoute.kt`, so they were committed as two commits from one working tree. The B1 commit holds the pager without the edit frame.
- The 0.3.4 screenshots were swept into a commit by mistake. That local commit was rebuilt without them before anything was pushed, and they stay untracked on disk.
- `HeldCaption` (the "held · through" caption) now uses the tertiary dock text tone, because the brief names that caption. The B10 agent had left it as a state grey.

## Part B: agents' decisions
- B10 (Haiku): the dock-only aliases (`DockText`, `DockSecondary`, `DockLabel`, `StripText`, `DockLine`) were repointed to the day tones. `BoldClock` and `ClockWidget` labels follow them without edits there.
- B10: World's pill and home time use the night tones at night. Other templates without a night flag use the day tones.
- B10: `HeldCaptionDim` (Minimal), `Outline`, `Inactive` and `DimLabel` are unchanged.
- B4 (Sonnet): Split stacks wrap around, as they already did. `canPrev` and `canNext` are true for a stack of two or more and false for a one-widget stack.
- B4: progress is bounded to ±1, so a fast spring cannot pass the neighbour. A cancelled drag releases with zero velocity.
- B4: `AuraDockSplit.CommitShare` and `FlickVelocity` were removed in favour of the shared tokens.
- B3 (Opus): Bold rolls across its whole clock canvas, which is the area above the notification strip when there is one. Bold refits every minute, so unchanged digits and the colon glide to their new place and size in the same 320 ms.
- B3: Minimal, Productivity, Focus, World and Split's digital clock roll inside their digits' own line, because a whole-dock roll would pass over other text. On those clocks the digits travel their own height.
- B3: ClockWidget's hour digits roll on the hour too.
- B3: Split's small corner time still snaps, because `SplitDock.kt` belonged to B4. No template keeps a crossfade. `MinuteSwap` was removed.
- B5 (Sonnet): leaving app screens fade and scale to 0.96 (`ScreenRecedeScale`), on `EasingStandBy`. Incoming screens fade in and rise 16 dp (`ScreenRiseDp`) over 260 ms. Dock transitions are untouched.
- B5: the sheet rises, closes and snaps back on `pageSpring()` with the release velocity. Its dismiss threshold uses `CommitShare`, and its flick threshold uses `FlickVelocityDp` × density, about 10% more sensitive than before.
- B5: the gallery keeps its 0.88 neighbour scale and 0.4 alpha, which already lerped by position, now inside `graphicsLayer`. Snapping uses `pageSpring()` with the fling velocity.
- B5: new tokens `ScrimFade`, `PressScale`, `BurnInPeriod` and `BurnInYShare`.
- B9 and C2 (Haiku): LISTING.md now reads 22, 64 and 3,221 characters (name, short, full). The release notes list the VIP rename under "For release".

## Part B: measurement
- ffmpeg is not installed. Installing it would have been a download nobody asked for, so frames were extracted with macOS AVFoundation (a Swift tool in the scratchpad) at the same 30 fps.
- Janky frames were measured without the screen recorder running. Recording makes the emulator janky by itself (about 20% janky with the recorder on).
- Both Split stacks on the emulator hold one widget, so the stack settle was not measured on screen. B4's Robolectric tests cover it.

## Part C
- The template gallery screenshot is portrait, because the app's screens are portrait-only. The five dock screenshots are landscape, 2400×1080.
- Store screenshots were taken by day (time zone set to New York for the capture, then put back) so they show the warmer day text.
- "A focus session" is shown as the Focus face during a docked session. The session line appears only after two minutes, so it is not in the shot.
- The feature graphic uses the mark from `docs/brand/`, Mona Sans ExtraBold and Inter from `res/font/`, on black, with the style guide's #A3A3A3 for the line.
