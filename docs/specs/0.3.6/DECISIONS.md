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

## StandBy Build 1 (docs/specs/STANDBY_BUILDS.md; agent)
- Four accents added, two tones each like the others: Red #EB2D3A / #FF6B73, Yellow #FFD60A / #FFE566, Green #5BD13D / #9BE57F, Cyan #22C6E8 / #7ADDF2.
  Fixed order, warm to cool with Mono last: Red, Coral, Amber, Yellow, Green, Mint, Cyan, Blue, Violet, Pink, Mono. Saved by name, so every old choice still reads back; Coral stays the default.
- `editSpring()` is damping 1, stiffness 600: a critically damped spring is within 1% of rest at ωt ≈ 6.6, so 600 settles in about 270 ms (a unit test checks 240–300 ms and no overshoot).
- The name, pills and actions fade in over the last 30% of the entry's travel (position, not time). The dot row starts when they do and rises 16 dp over `PickerIn`.
- Edit mode's rows under the card sit just below it, or higher on a short screen so the actions are never cut off: dots (32 dp row, the ring's size) then the actions (24 dp row). A tap anywhere under the card stays there and does not close.
- Cancel is the only control that reverts: it puts back the colour in use when edit mode opened (through the same `setBoldPalette`, so the digits crossfade back) and closes like Done. The controller is unchanged: Cancel and Done both close through `dismiss()`.
- The colour dots stay on Bold only, as before; every face gets them in Build 2.
- Exit dock is now a plain text action like the others (no accent pill); `DockMenuPill` is replaced by edit mode's own pill and action.
- The gallery's dots show all eleven, smaller (20 dp, 8 dp apart, 28 x 44 dp touch targets), so they fit a 412 dp portrait phone; a narrower phone scrolls the row.
- Face swipes dim to `FaceDimMin` (0.4); pages keep `PageDimMin` (0.3). `PageEnterOffset` (0.15) is back: the incoming page slides in from 15% of the width, underneath, with square corners; only the outgoing page shrinks and rounds.
- Bold's digits are Fredoka Bold. The ink-centred layout, overlap, colon and lean constants are unchanged (the layout measures each glyph's ink, so it follows the new shapes); to be checked on the A55. The onboarding illustration's clock uses the same face.
- Dock labels in caps: Focus and Productivity's "NEXT", "TODAY", "UP NEXT"; Split's "UP NEXT", "TODAY" (now a label in the tertiary tone instead of a 26 sp title) and "FOCUS". `SplitUpNextLabel` and `SplitTasksTitle` were removed.
- Split's page dots show while a finger drags the stack (not for a settle on its own) and fade out 1 s after it lifts. `IndicatorDot` and `IndicatorHoldMillis` moved to `AuraDockStackDots.Dot` and `AuraDockMotion.PageDotsHold`.

## StandBy Build 2: clock faces (agent)
- Gallery and face order: Bold, Digital, Analog, Solar, Classic, Focus, Minimal, Productivity, World, Split. The next face after Bold is now Digital.
- Digital's font is Oswald Light: Barlow Condensed is not bundled and nothing was downloaded. The digits are sized for the widest time of their length ("00:00"), at most 75% of the safe height, and shrink only if they would run under the right column.
- Digital's column: "THU 8" with the weekday in the accent and the day near-white; the temperature only when there is weather; the alarm line only when an alarm is set (any time ahead, not only within 12 h).
- The next alarm is `AlarmManager.getNextAlarmClock()` (no permission), read while a dock shows: on opening, every minute, and on `ACTION_NEXT_ALARM_CLOCK_CHANGED` (receiver registered only while the dock is composed). Only the time is read.
- Float (Bold): the alarm sits at the bottom right of the safe area, under the last digit's side, in Bold's first tone, Mona Sans Bold 18, fading over `ColourSwap`. It shows when the alarm is 0 to 12 h ahead (12 h exactly included).
- Analog: the minute hand steps once a minute and the hour hand moves half a degree a minute; both step over `AnalogStep` (200 ms, `EasingStandBy`), always the short way round. The second hand sweeps from `System.currentTimeMillis()` through `withInfiniteAnimationFrameNanos` into a float state read only while drawing (paused under tests and when animations are off). At night (`dockIsNight`) the second hand goes, its hub turns near-white, and the hands, ticks and numerals use the night tones.
- Solar: the sky is a top-to-bottom pair blended by the sun's height: night at -12° and below, dawn (sun rising) or dusk (setting) at 0°, day at 15° and above. Rising or setting is the sun's height ten minutes on. Near the poles, where the sun never climbs past 15° or sinks below -12°, dawn turns into dusk at noon (or back at midnight) in one step; left as is.
- Solar's sky is drawn behind the whole face (under the notification strip too), inside the burn-in drift; it fades in from black over `SolarFadeIn` (600 ms) every time the face composes (opening the dock, or swiping to it). The glyph is a disc with eight rays, or a crescent cut from the disc, drawn near-white at 70% like the time. The time rolls inside its own line, like the other clocks.
- Accents: one of the eleven `BoldPalette` colours per face, saved as `accent_<TEMPLATE>`. Bold reads `accent_BOLD`, falling back to the old `bold_palette`, and a Bold pick writes both keys so a downgrade keeps it. Split takes none (no dots in edit mode or the gallery).
- Faces with a coral accent today use the face's accent there, Coral by default: Classic's weekday, Focus's digits, World's home dot and label. Minimal and Productivity had no coral: their colon takes the accent only once one is picked for them (Minimal's at 30%), so they look as before until then. Overdue marks stay coral: they are a state, not the accent.
- A new accent on a face other than Bold swaps over `ColourSwap` with an animated colour (a crossfade would restart Analog's hands and Solar's fade-in).
- The gallery's dots show under every face's card except Split (and the Coming soon cards), setting that face's accent; the row keeps its place, hidden, on the others.
- Edit mode's Cancel puts back the accent the edited face had when edit mode opened (Build 1's rule, now per face).
