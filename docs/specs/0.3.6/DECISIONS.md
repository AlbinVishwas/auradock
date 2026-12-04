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
