# AuraDock × StandBy: the build plan (UI and motion per build)

Tracker: "AuraDock vs iPhone StandBy" sheet (Build column). Motion source: `docs/design/MOTION_STUDY.md`.
Every build follows these shared rules unless it says otherwise.

## Shared rules for every build

**Stage**
- Pure black (#000000) background.
- Dock text in the new near-white tones (primary #F2F1EA, secondary #E4E3DC, tertiary #D2D1CA; at night #C4C3BC, #AEADA6, #9A9993).
- One loud accent per face, chosen by the user.

**Type**
- Fredoka for rounded display digits.
- Host Grotesk for other display text.
- Mona Sans / Inter for small labels.
- Labels in small caps with wide tracking.

**Shapes**
- Cards and widgets: corner radius 28dp.
- Pill buttons: fully round.
- Gap between cards: 6% of card height.

**Page dots**
- Vertical dots on the outer edge, 5dp.
- The current dot is near-white; the others sit at 35%.
- They show only while touching and fade out 1 s after.

**Motion tokens (`Motion.kt`)**

| Token | Value |
|---|---|
| `pageSpring` | damping 1, stiffness 400 |
| `MinuteRoll` | 320 ms, `EasingStandBy` (0.42, 0, 0.58, 1) |
| `EditScale` | 0.72 |
| `EditExit` | 130 ms |
| `PickerIn` | 130 ms |
| `ColourSwap` | 80 ms |
| `PageScaleAway` | 0.8 |
| `PageDimMin` | 0.3 |
| `PageCornerMax` | 24dp |

**Motion behaviour**
- No bounce anywhere.
- Gestures follow the finger 1:1.
- Opacity follows position, never time.
- Animate through `graphicsLayer`, with no recomposition per frame.
- Everything works in the screensaver and in rotated content.

**Burn-in**
- Content keeps drifting.
- Large static fills (Solar, the timer bar, photos) shift by the same drift.

---

## Build 1: Foundation (sheet rows 4, 5, 6, 11, 12, 32–36)
Already written as one prompt: Play prep (A1–A5), then B0–B11. Part C (store assets) moves to Build 9.

**Navigation**
- Two horizontal pages now: Widgets ↔ Clocks. Photos joins in Build 3, between them.
- Clocks page: vertical faces in gallery order.

**Edit mode UI**
- The face shrinks to a centred card (radius 28dp) on a lifted surface (#121212).
- **Cancel** and **Done** pills in the top corners: #2A2A2A fill, near-white text.
- The face name above the card in small caps, e.g. "BOLD".
- Under the card:
  - a row of 11 colour dots, 22dp each, 14dp apart
  - the selected dot gets a 2dp near-white ring with a 3dp gap
- Actions (Exit dock, Undo focus) are small text buttons under the dots.

**Animation**

| What | How it moves | Timing |
|---|---|---|
| Minute roll | The changed digit leaves up and out of the screen; the new one rises from below | `MinuteRoll` |
| Face swipe | Pages as cards with rounded corners and a gap. The incoming page starts at 40% brightness and reaches 100% at rest. | `pageSpring` |
| Page swipe | The outgoing page shrinks, rounds and dims. The incoming page comes from 15% of the width, brightening. | `pageSpring` |
| Enter edit | The face scales to `EditScale` while the background lifts; labels fade in during the last 30% | spring, ~270 ms |
| Leave edit | The reverse | `EditExit` |
| Colour picker | The dot row slides up 16dp and fades in | `PickerIn` |
| Picking a colour | A crossfade of the digits | `ColourSwap` |
| Ring on the picked dot | Scales from 0.8 to 1 | `PickerIn` |

---

## Build 2: Clock faces (rows 6, 7, 8, 10, 12)

**Digital (new face)**
- Tall, thin, condensed digits filling about 75% of the height, left-aligned, in the accent colour.
- Right column, top to bottom:
  - weekday in the accent + day number ("THU 8")
  - temperature, near-white
  - alarm icon in the accent + next alarm, bold ("8:00 AM")
- Font: a condensed open-source family (Barlow Condensed or Oswald). Chosen: Oswald Light (bundled; see 0.3.6 DECISIONS, Build 2).

**Analog (new face)**
- A full-height dial, centred.
- 60 fine minute ticks (hour ticks longer), numerals 1–12 in Fredoka.
- Near-white hour and minute hands with rounded ends.
- A thin second hand in the accent colour with a small hub.
- At night: no second hand.

**Solar (new face)**
- A full-screen soft gradient that follows the sun's elevation at your location:
  - dawn: peach to lilac
  - day: lime to cyan
  - dusk: coral to violet
  - night: deep blue to black
- The time is huge, thin and centred, near-white at 70% opacity.
- A small sun or moon glyph at the top centre.

**Float (Bold)**
- The next alarm in the accent colour at the bottom right, under the last digit, with an alarm icon. Shown only when an alarm is within 12 hours.

**Accent colour**
- The edit-mode colour dots work on every face.
- Each face remembers its own colour.

**Animation**

| What | How it moves | Timing |
|---|---|---|
| Digital digits | Same roll as Float | `MinuteRoll` |
| Analog second hand | Sweeps smoothly; hour and minute hands step with a 200 ms ease | — |
| Solar gradient | Changes continuously, imperceptibly; on opening, fades in from black | 600 ms |
| Alarm line | Fades in and out | `ColourSwap` |

---

## Build 3: Photos (rows 13, 24)

**Photos page** (between Widgets and Clocks)
- A full-bleed photo with a soft 20% black gradient at the bottom for legibility.
- Time at the top left: Host Grotesk Light, about 18% of the height, near-white.
- Date at the bottom left, small caps. The place name only if the photo carries it and the user allows it.
- Swipe up and down to switch albums (pickable sets of photos).

**Photo widget**
- One photo in a rounded square, 28dp radius, centre-cropped.

**Picking photos**
- With the Android photo picker. Nothing leaves the phone.
- An empty state with one "Choose photos" button.

**Animation**

| What | How it moves | Timing |
|---|---|---|
| Shuffle | Every 30 s, the next photo crossfades in while the current one slowly zooms 1.00 → 1.04 (a Ken Burns effect) | 800 ms crossfade, zoom over 30 s |
| Album swipe | Same as the face swipe | — |
| Photo widget | Crossfades to a new photo | every 5 min |

---

## Build 4: Live Activities (rows 25, 26, 27)

**Timer, full screen**
- The left part of the screen is filled with the accent colour (yellow by default). The fill shrinks from right to left as time runs out.
- On the right, on black:
  - a small "Timer" label
  - the remaining time, huge, in Fredoka
- Inside the fill: round pause/play and cancel buttons (44dp, a 20% black circle with a near-white icon).
- Start a timer from edit mode ("Timer") or from the app, with presets 5, 15, 25 and 50 minutes.

**Focus session as a live activity**
- The same layout. The fill uses the session colour, and the label reads "Focus".

**Now playing, full screen**
- The background is the album art, blurred (radius 60) and darkened 40%.
- On the left, the art as a rounded square, 70% of the height.
- On the right:
  - title (Host Grotesk Bold) and artist (secondary)
  - big previous / play-pause / next controls
- Opens when music starts while docked, if the user turns that on.

**Running-activity icon**
- When a timer, session or music runs and you're on another page, a 28dp pill sits at the top centre: a coloured dot and a tiny label.
- Tapping it brings the activity to full screen.

**Animation**

| What | How it moves | Timing |
|---|---|---|
| Timer bar | Shrinks continuously and linearly | real time |
| Last 10 s | The bar pulses gently, opacity 1 → 0.85 → 1 | 1 s |
| Finishing | The bar flashes 3 times, then the alarm | — |
| Opening full screen | Grows from the pill or widget, a container transform, settling with `pageSpring` | — |
| Closing | Back into the pill | `EditExit` |
| Album art change | Crossfade | 300 ms |
| Background colour | Follows the art | 600 ms |

---

## Build 5: Smart widgets (rows 3, 16, 17)

**Smart Rotate**
- Rules, in priority order:
  - an event within 15 minutes → Up next
  - music playing → Now playing
  - before 10:00 → Weather
  - unfinished tasks after 18:00 → Tasks
- A user's manual swipe pauses rotation for 30 minutes.
- A small "Smart" mark shows on the stack's dots.

**Launch confirm**
- Tapping a widget that opens an app shows a small pill over the widget: the app icon + "Open". It disappears after 3 s.
- Tapping the pill opens the app and leaves the dock.

**Other apps' widgets**
- Added from the Add widget sheet, under an "Apps" section.
- Drawn inside AuraDock's rounded card (28dp clip), on the dock tones.
- If they can't run inside the screensaver, a quiet placeholder shows there, and they work in the app dock only.

**Animation**

| What | How it moves | Timing |
|---|---|---|
| A rotate | Same card motion as a manual swipe, but slower | spring with stiffness 200 |
| Launch pill | Scales 0.9 → 1 and fades in | `PickerIn`; fades out in 200 ms |

---

## Build 6: Notifications and calls (rows 29, 30). Waits for Albin's references.

**Notification strip:** redesigned from the references. Must keep:
- the held/through counts
- Focus rules
- the privacy rule: no message text unless the user allowed it

**Arrival**
- The sender's photo pops up in the centre: a 96dp circle with the app's badge at its bottom right.
- Under it: the name (Host Grotesk Bold) and the app name (secondary).
- Everything else dims to 30%.
- After 4 s it shrinks into the strip.
- Tap to see details (if allowed).

**Incoming call (while docked)**
- A full-screen warm gradient made from the caller's photo (or the accent colour if there's no photo).
- A round photo on the left, 40% of the height.
- "Calling mobile…" small, and the caller name huge (Host Grotesk Bold).
- Round buttons: Decline (red #FF453A) and Answer (green #30D158), using the phone app's own call-notification actions.

**Animation**

| What | How it moves | Timing |
|---|---|---|
| Avatar pop | Scales 0.6 → 1 with opacity 0 → 1 | `pageSpring` |
| Name | Rises 8dp | 60 ms after the avatar |
| Collapse into the strip | Container transform | `EditExit` × 2 |
| Call screen in | The gradient fades in, the photo scales 0.9 → 1 | 300 ms |
| Ringing | The photo has a slow breathing ring, scale 1 → 1.06 | 1.2 s cycle |

---

## Build 7: Night and memory (rows 2, 31)

**Red night mode**
- Turns on when the light sensor reads under 3 lux for 10 s, and off above 10 lux for 10 s.
- Every face, widget and caption is drawn in one deep red (#FF2D1A), at brightness steps of 100%, 60% and 35% for primary, secondary and tertiary.
- Photos are hidden and the Clocks page shows instead.
- The screen brightness drops to the system minimum.
- A toggle in settings: Auto, Always, Off.

**Per-charger memory**
- The last page and face are remembered separately for wired and wireless charging.

**Animation**
- Into and out of red: the whole screen fades through a colour filter (2 s). It's slow on purpose so it never startles.

---

## Build 8: Voice (row 28). Decision needed first.
- **(a) Recommended for launch:** a mic button in edit mode opens the phone's assistant (Google or Gemini) over the dock. While it's listening, a Siri-style orb sits at the bottom centre: an animated gradient blob, 64dp, slowly morphing.
- **(b) Later:** "Ask AuraDock", with speech-to-text, an AI model and answer cards. Needs a backend and API costs.

---

## Build 9: Release
- Store screenshots of the finished app (6 landscape) and a feature graphic.
- Listing update.
- Privacy policy and Data safety updates (photos, calls, light sensor, other apps' widgets).
- A full A55 regression with the checklist.
- The final signed bundle.
