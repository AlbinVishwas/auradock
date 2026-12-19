# 0.5.0 progress

Proof for each item. Images are in `docs/specs/0.5.0/ui/`. Emulator: Medium_Phone_API_36.1 (emulator-5554). The Galaxy A55 was not connected.

## Setup
- [x] `app/google-services.json` git-ignored (the repo is public). Google services plugin 4.6.0, Firebase BoM 35.3.0, `firebase-ai`,
  `firebase-appcheck-playintegrity`, `firebase-appcheck-debug` (debug only). No analytics or other Firebase products. Commit `058a7fc`.

## Phase 1: dock fixes
- [x] 1.1 Exit dock and Timer in one glass group, 24 dp clear of the bars, fades after 4 s.
  `ui/dock-controls-3button.jpg` (3-button navigation) and `ui/dock-controls-bold-punchhole.jpg` (gesture navigation, punch-hole). Measured about 49 dp
  from the bottom edge. Tests: `DockControlsTest`, `DockMenuTimerTest`.
- [x] 1.2 Colour option removed from the long-press menu (`DockEditModeTest`).
- [x] 1.3 Bold edge lines: root cause and fix in DECISIONS.md. Before `ui/edges-before-bold-20x9.jpg` and
  `ui/edges-before-bold-corner-bl-x4-bright.jpg`; after `ui/edges-after-r20x9.jpg`, `ui/edges-after-r16x9.jpg`, `ui/edges-after-punch.jpg`
  (corner contact sheets of all eight templates, brightness x6). Edge ring (3 px) of every template is 0,0,0 on all three screens; Solar's sky colour is
  the same on all four edges.
  **Not done:** Galaxy A55 (not connected), reverse landscape (the emulator cannot rotate that way).
- [x] 1.4 Bold has no alarm; the other templates keep theirs (`ClockFacesRenderTest`).

## Phase 2: flows and quick timer
Taps from the app's Home (a long press counts as a tap):

| Flow | Before | After |
|---|---|---|
| Dock | 2 (Dock now, Just dock) | 2 |
| Start Focus | 2 (Focus tab, Start Focus) | 2 |
| Set a timer, from Home | 4 (Focus tab, Timer segment, chip, Start timer) | **2** (Timer, chip) |
| Set a timer, on the dock | 3 (hold, Timer, preset) | 3 (tap, Timer, chip) |
| Add a task | 3 (Tasks tab, Add task, Save; plus typing) | 3 |
| Tick a task | 1 | 1 |
| Change template | 3 (Templates tab, card, Use this template) | 3 |
| End Focus | 2 (hold, End Focus) | 2 |
| Exit dock | 2 (hold, Exit) | 2 (tap, Exit dock), or 1 with Back |

No flow is above 3 taps. Proof: `ui/home-quick-timer.jpg` (Home, Timer, "10 min" started a 10 minute timer on the dock: 2 taps).
Tests: `QuickTimerTest`, `DashboardTimerTest`, `TimerMachineTest`, `DockMenuTimerTest`.

## Phase 3: templates page
- [x] Cards are the snapshot and the name only; the description is on the template page. All eight cards are the same size at font scale 1.0 and 1.3,
  display size default and largest: `ui/templates-grid-four-settings.jpg` (left to right: 1.0 default, 1.3 default, 1.0 largest, 1.3 largest);
  singles `ui/templates-font*-display-*.jpg`. Description on the page: `ui/template-detail-description.jpg`.

## Phase 4: call screen
- [x] 4.1 Cause written in DECISIONS.md. Honest status: the in-app dock answers and declines on the emulator; the screensaver path and the Galaxy A55 could not be tried.
- [x] 4.2 Notification actions first, `TelecomManager` fallback with `ANSWER_PHONE_CALLS` asked once with a reason. Emulator (`adb emu gsm call 5551234`): incoming call
  answered and declined through the intent; with the intents switched off (debug command) the permission note, Android's prompt, then Answer and End call through
  `TelecomManager`. Tests: `CallActionRunnerTest` (7). **Not done:** the A55.
- [x] 4.3 Incoming design: `ui/call-incoming.jpg`, permission note `ui/call-permission-note.jpg`.
- [~] 4.4 In-call controls: `ui/call-in-call.jpg`. Mute works on the emulator; Speaker hides itself there (no earpiece); Keypad opens the phone app's call screen instead of
  `showInCallScreen` (needs `READ_PHONE_STATE`); Add call not offered (default-dialer role). **Mute and speaker not verified on the A55.**

## Phase 5: dock without charging
- [x] Setting "Dock when idle" (Off, 1, 2, 5 min; default Off): `ui/settings-dock-when-idle.jpg`.
- [x] Emulator: unplugged (`dumpsys battery unplug`, level 60), accelerometer set sideways (`emu sensor set acceleration 9.8:0:0`), After 1 min: the dock opened by itself after about a
  minute and shows the battery level: `ui/idle-dock-battery.jpg`. Battery set to 15 %: the dock closed and the app went back to portrait on its own, and did not reopen.
- [x] Tests: `IdleDockRulesTest` (6). The "cannot start from other apps or the lock screen" limit is in DECISIONS.md.
- Not checked: a real phone's screen timeout after the dock closes at 20 % (the emulator showed the app in the foreground; the window flag is cleared, the phone then follows its own timeout).
