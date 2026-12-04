# 0.3.6 motion check against the reel (B8)

**How it was measured**
- Recorded on `emulator-5554` (Medium Phone API 36.1) with `adb shell screenrecord --size 1200x540` from the signed 0.3.6 release build.
- Frames were sampled at 30 fps: one frame is 33 ms, the same as the reel.
- ffmpeg is not installed, and installing it would have meant a download that was not asked for. The same extraction was done with macOS AVFoundation (a small Swift tool kept in the session's scratchpad, not the repo): frames at exact 1/30 s steps, the per-frame change, and stills of chosen frames.
- A frame counts as moving when its mean pixel change from the previous frame is above 0.3 (on a 0–255 grey scale).
- Swipes were driven with `adb shell input swipe` with a 400 ms finger. The settle is counted from the frame where the finger lifted, 12 frames after the first moving frame, to the last moving frame.

**Limits**
- The emulator's recorder skips frames it cannot encode in time. Every count is ±1–2 frames, and the recorder adds load: jank numbers were taken separately, without it (see the B6 table in the final report).
- The reel's per-frame positions (§1) could not be compared point by point. The change measure is a proxy, not a position, so positions were judged from stills: frames 80, 83, 85 and 89 of the Bold roll.

| Animation | Reel (MOTION_STUDY) | AuraDock 0.3.6 | Difference |
|---|---|---|---|
| Minute roll, Bold, 7:23 → 7:24 (§1) | 9–10 frames (~320 ms) | 8 frames (81–88) | −1 to −2 frames, within the recorder's error. Token: 320 ms. |
| Minute roll, Productivity, 7:19 → 7:20 (§1, in its own line) | 9–10 frames | 9 frames (77–85) | 0 |
| Face swipe settle after release (§2) | ~8 frames (~270 ms) | ~9 frames (47–55 after a 12-frame drag) | +1 |
| Page swipe settle after release (§3) | ~10 frames (~330 ms) | ~9 frames (49–57) | −1 |
| Edit mode in (§5) | ~8 frames (~270 ms) | 6 frames of face movement (53–58), then labels to frame 62 (≈10 in all) | Face −2. The labels end about 2 frames later than in the reel. Token: `EditEnter` 270 ms. |
| Edit mode out (§5) | ~4 frames (~130 ms) | 5 frames (108–112) | +1. Token: `EditExit` 130 ms. |
| Split stack settle (§4) | 6–7 frames (~220 ms) | not measured | Both stacks on the emulator hold one widget, so there was nothing to swipe. Covered by B4's Robolectric tests only. |
| Colour picker in, colour swap (§6) | 4 frames; 1–2 frames | not measured separately | The dots ride in with edit mode's labels. |

## What the stills show (Bold roll, 7:23 → 7:24)

- Only the last digit moves.
  - Frame 83: the old 3 has moved up and is cut off by the top edge of the screen, and the new 4 is coming up from below the bottom edge.
  - The 7, the colon and the 2 stay in place: in the stills their position matches frame 80 to the pixel at this scale.
- Nothing fades or scales. The translucent overlap between digits looks the same at rest (frame 89) as before the change (frame 80).
- The clip is the screen's edge, not the digit's box, as §1 asks.
