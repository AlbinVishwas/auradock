# Motion study: iPhone StandBy (reference reel)

Source: a 49 s StandBy tutorial reel (@goodmondayspaper), 720×1280 at 30 fps, studied frame by frame.
One frame = 33 ms, so every timing below is ±1 frame. Frame sheets are in `docs/design/reference/` (not committed: someone else's footage).

## The character of the motion

- **Nothing bounces.** Every movement lands without overshoot (critically damped).
- **Short.** 130–330 ms for everything. Long-press is the only thing that makes you wait.
- **Depth, not flat slides.** Pages that leave shrink, round their corners and dim; pages that arrive brighten as they land.
- **Opacity follows position, not time.** A page is dim while it is moving and fully bright only at rest.
- **Gestures are 1:1.** Content sticks to the finger; the animation is only the settle after release, and it carries the flick's speed.

## 1. Minute change (the hero animation)

Measured twice (13:53→13:54, 14:02→14:03): 9–10 frames, **about 320 ms**.

- Only the digit that changes moves. The others stay perfectly still.
- The old digit moves straight **up** and off the **top of the screen**. The new digit rises from **below the bottom of the screen**. They move together, like one strip moving up one slot.
- The travel is the full screen height: the digit is clipped by the screen edge, not by its own box.
- No fade, no blur, no scale, no rotation, no overshoot. Colours and the translucent overlaps stay exactly as they are while moving.
- Easing: the old digit's position per frame (0, .03, .12, .25, .45, .60, .75, .88, .96, 1) matches the standard ease-in-out curve **cubic-bezier(0.42, 0, 0.58, 1)** within about 3% at every frame. Slow start, fast middle, soft landing.

AuraDock today: `BoldClock` and `ClockWidget` crossfade the minute over 300 ms.

## 2. Swiping between clock faces (vertical)

- Follows the finger 1:1. After release it settles in about 8 frames (~270 ms), decelerating, no overshoot.
- Pages behave like cards: as the old one leaves you see its rounded bottom corners and a dark gap before the next one.
- The incoming page starts at about 40% brightness and reaches 100% only when it stops. The outgoing page dims as it goes.

AuraDock today: no face swipe on the dock (templates change in the gallery). Post-launch feature.

## 3. Swiping between pages (horizontal: clock → photos → widgets)

About 10 frames (~330 ms) after release.

- The outgoing page shrinks to about 0.8 scale, gains rounded corners, slides in the swipe direction and dims to about 30%.
- The incoming page starts about 15% of the screen width away and around 20% brightness, and slides into place while brightening.
- No overshoot.

AuraDock today: no page swipe on the dock. Post-launch.

## 4. Widget stack swipe (AuraDock's Split dock)

- Rounded cards with a gap of about 6% of the card height between them; the neighbour card is visible during the drag.
- The card follows the finger 1:1; after release it settles in 6–7 frames (~220 ms), decelerating, no overshoot.
- Page dots on the outer edge show while touching and fade after.

AuraDock today: dots and card pitch already match. The settle is a fixed 250 ms `FastOutSlowIn` tween that ignores how fast you flicked, and a flick only counts if it passed `CommitShare` distance. That is why it feels less fluid than the reel.

## 5. Long-press into edit mode

- After the hold, over about 8 frames (~270 ms): the face scales to about 0.72 into a centred rounded card, the background lifts from black to dark grey, and the labels (name above, style below) and side dots fade in at the end. The colour button appears last.
- Leaving (tap): the reverse, faster, about 4 frames (~130 ms).

AuraDock today: the long-press opens the dock menu sheet instead. Different design; not changing for launch.

## 6. Colour picker

- The row of colour dots slides up from the bottom edge with a fade in about 4 frames (~130 ms).
- Picking a colour swaps it almost instantly: a 1–2 frame crossfade (~50–80 ms).

## Tokens for `Motion.kt`

| Token | Value | From |
|---|---|---|
| `MinuteRoll` | 320 ms | §1 |
| `EasingStandBy` | `CubicBezierEasing(0.42f, 0f, 0.58f, 1f)` | §1 |
| `pageSpring()` | `spring(dampingRatio = 1f, stiffness = 400f)`, tune 300–500 on the A55 | §2–4 settles |
| `PageDimMin` | 0.3f | §2–3 |
| `PageScaleAway` | 0.8f | §3 |
| `PageCornerMax` | 24.dp | §2–3 |
| `EditScale` | 0.72f | §5 |
| `EditExit` | 130 ms | §5 |
| `PickerIn` | 130 ms | §6 |
| `ColourSwap` | 80 ms | §6 |
