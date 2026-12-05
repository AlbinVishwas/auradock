# 0.4.2 (19): decisions

Decisions made while building the timer fix and the aura without asking, so they can be reviewed later.

## 1. Timer survives the app being closed (Sonnet subagent, merged as aadfbb0)
- The end alarm uses wall-clock `RTC_WAKEUP`, like task reminders. The in-app clock converts to and from it. Exact when allowed, otherwise the existing inexact fallback (`alarmPlanAt`, shared with `TaskAlarmScheduler`). No new permissions (the merged manifest still has the same 14).
- The timer's state is saved in `auradock_timer` (not in backups), so it survives the process dying.
- **One ringer.** Whoever notices the end first decides, and it is saved: dock on screen → the dock rings and the "Timer done" notification is a silent note; otherwise the notification rings and the dock stays quiet. So it can never ring twice.
- "Timer done" is insistent and times out after 60 s, matching the dock's alarm. Swiping it away counts as Dismiss.
- After a restart: a running timer with time left is set again; an expired one is cleared silently (no late "done" after the phone was off).
- If the app starts and the alarm was lost but the end was under 60 s ago, it finishes and rings now; older than that it is cleared.
- "May ring a little late" shows in the timer sheet and edit mode's Timer presets when only the inexact alarm is possible.
- No analytics events were added (breadcrumbs only, codes only).
- **Tested on the emulator:** a 1-minute timer, process killed with `kill -9` (the "Dock from anywhere" service had to be stopped first, or it restarts the app at once). The alarm stayed set, the countdown notification stayed, and at zero "Timer done" posted on the alarm channel with an `USAGE_ALARM` sound playing.

## 2. The aura
- **One component, `AuraGlow`** (`ui/aura/`): an AGSL `RuntimeShader` on API 33+ (a slow mesh gradient of four soft blobs: coral, light coral, amber and a cream core, with a gentle warp), and three blurred radial gradients on slow sine paths on API 26–32. Clock, phases and gates are plain Kotlin (`AuraSequence.kt`) so they are unit-tested without a frame.
- **Never recomposes per frame.** The clock is a state read only inside draw lambdas (`drawWithCache`, `graphicsLayer`). The spinner angle comes from the same clock.
- **Tokens:** all durations are `Aura*` in `Motion.kt`; colours and sizes in `ui/theme/AuraTokens.kt` (`AuraDockAura`); the amber `#FFB067` is a new palette colour.
- **Added to the brief's timings** (so the result can be read and the sequence can end): `AuraResultHold` 1200 ms, `AuraExit` 400 ms, `AuraSwirlMaxFocus` 2000 ms, `AuraDimTo` 0.7 (a 70% black scrim, which leaves the content at 30% brightness as in the clip).
- **Backdrop blur** is a `RenderEffect` blur (API 31+); on API 26–30 the backdrop only dims.
- **Reduced motion:** "Remove animations" (animator scale 0) → no glow at all; a success shows only the dot and result line briefly on black, a failure shows nothing.
- **Red night mode and the dark room.** The brief says never in red night mode. Red mode needs 10 s of dark to switch on, so on entering the dock in a dark room it is not red yet. The dock entry therefore waits up to 300 ms for the first light reading and skips the aura if the room is already dark (or the night mode is Always). Found on the emulator, not by tests.
- **Dock entry rules:** not again within 5 minutes of leaving the dock (the screensaver and the app share it); not when switching pages (it is only ever decided on entry). A dock that was up for under 3 s does not count as "left", because the dock composes twice while opening and the first, transient one was blocking the aura for the second (found on the emulator).
- **The dock fades in under the aura's control:** its alpha is 0 until the glow's last phase, then follows it (450 ms), so the clock is fully readable when it ends. If the aura is skipped the dock shows at once.
- **Bugs found only on the emulator:** the shader's colour uniforms need `layout(color)` (it crashed the dock, and the unit tests could not see it); the 5-minute rule and the dark room above.

### Focus start (placement b): a decision for you, answered "Add a Start button"
- The app had no "Start focus" button and no session length; Focus turned on by itself when docking. You chose to add one.
- **Built:** a Focus row on the dashboard (under Timer) opens a sheet with 25, 50 and 90 minutes, or, while a session runs, "Focus on · N min left" with End focus. Without Do Not Disturb access the existing permission card shows instead.
- **How it works** (`focus/FocusSession.kt`): the end time is saved; `DockFocusController` wants Do Not Disturb while a dock shows (with "Focus while docked" on) **or** while a session runs; the end is an alarm on the task-reminder path (exact when allowed, otherwise inexact) with a restore after a restart; "Undo focus" on the dock also ends a session.
- The aura says "Turning on Focus" (swirl 0.8–2 s), then "Focus on · 50 min" with the real length. If Do Not Disturb does not come on, no bloom: the glow fades and the session is not kept.
- "N min left" rounds **down**, because the dashboard's clock ticks once a minute and rounding up showed a fresh 50 min session as 51 (found on the emulator).
- Lengths 25/50/90 are my choice (the brief only said "50 min" as an example). Easy to change in `FocusSessionMinutes`.
- Focus sessions are not recorded in the focus history: that history is for dock sessions. A product question for later.

### Real waits (placement c)
- `AuraWaits` runs the work and shows the aura only if it is still going after 600 ms (`AuraWaitThreshold`); one wait at a time. Photo import goes through it ("Bringing in your photos", then "N photos added"); onboarding's finish goes through it ("Setting up your dock") but is a single saved flag, so it shows nothing in practice.
- The photo-import copy now runs in an app-lifetime scope (it already did since 0.4.0); the aura overlay is drawn by `MainActivity` over everything.
- A debug-only command (`aura_wait`, `aura_wait_fail`) in the existing debug receiver fakes a 2 s wait, so the sequence can be checked without 40 photos.

## 3. Things I did not do
- **No half-resolution glow layer.** The dock-entry aura roughly doubles janky frames on the emulator (see AURA_CHECK.md). I tried drawing only the band the glow can reach and forcing the gradient fallback; neither changed it, so the cost is the full-screen layer in this emulator, not the shader. Rendering at half resolution is the next thing to try if the A55 stutters.
- Haiku wrote the style guide section, the A55 list and the release notes; it left the dim percentage out of the style guide because `AuraDimTo = 0.7` (scrim) reads like "70%". The content is 30% bright. Said here instead.
- The timer's lint warning about KTX `SharedPreferences.edit` was left (a warning).

## Release
- Version **0.4.2 (19)**. No new permissions, no new data, no new analytics events.
