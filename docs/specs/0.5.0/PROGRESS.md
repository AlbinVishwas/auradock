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


## Phase 6: Ben
- [x] Ben on Gemini through Firebase AI Logic, no key in the app. `BenConfig.MODEL`, rate limit 20 a minute noted in DECISIONS.md. App Check: debug provider in debug builds, Play Integrity in release. Setup: `BEN_SETUP.md`.
- [~] **Live Gemini answer not verified.** The emulator's App Check debug token is not registered yet, so the real call answers "permission denied" and Ben shows "I am not available on this phone right now" (checked). Register the token (steps in `BEN_SETUP.md`) and ask again.
- [x] Six functions, validated by the app: `BenCommandsTest` (parse), `FuzzyMatchTest`, `BenControllerTest` (confirm, undo, choose, rate limit, voice close). Emulator with the debug fake brain:
  start timer (Undo card): `ui/ben-undo-card.jpg`; call (confirm card, then the system dialer opened, no call placed): `ui/ben-call-confirm.jpg`.
- [x] Sheet from Home in one tap: `ui/ben-sheet-home.jpg`. On the dock in two taps: controls `ui/dock-controls-ben.jpg`, sheet `ui/ben-sheet-dock.jpg` (night red shown).
- [x] Previews: full, empty, permission missing, confirm (`ui/ben/BenPreviews.kt`).
- [x] "Hey Ben": Vosk, setting off by default `ui/settings-hey-ben.jpg`. Emulator: turning it on asked for the microphone, downloaded and unpacked the model (row went from "Getting the speech files, 40 MB..." to "Listening while the dock is on..."), entering the dock started the microphone service
  (`isForeground=true`, type microphone, 16 kHz VOICE_RECOGNITION capture), Exit dock stopped both. Tests: `WakeWordTest` (rules, phrase match, grammar, status, safe unzip).
- [ ] **Not done:** hearing "Hey Ben" spoken (the emulator has no real microphone input here), the microphone in the screensaver, and the A55. Mic button and SpeechRecognizer not tried on the emulator.
- [x] Docs: `BEN_WALKTHROUGH.md`, `BEN_SETUP.md`, `THIRD_PARTY_ADDENDUM.md`.

**Privacy lines changed (Phase 6):**
- `PRIVACY.md` (now version 1.4) and `site/privacy/index.html`: the short version (exception: what you type or say to Ben), the paragraph above the table (Gemini, Vosk files), table rows: Microphone, Listen for "Hey Ben", Alarms in your clock app, Dialer; the Contacts row (also used to find who to call, names stay on the phone);
  "Voice" row reworded (the mic button on the dock still hands off to the phone's assistant); new "What we send" rows: Gemini through Firebase AI Logic, Vosk speech files; "Never collect": assistant wording, "Audio of any kind", and task and contact exceptions for words said to Ben.
- `docs/store/DATA_SAFETY.md`: 0.5.0 addendum (new calls 6 to 8, form impact, what to tick). `docs/privacy/PLAY_DECLARATIONS.md`: 0.5.0 addendum (new permissions, microphone foreground service declaration).
- Onboarding: the last page offers "Listen for Hey Ben" with the true line (microphone, one-time 40 MB download).
- 20 December, after the finish: free-tier section added to `PRIVACY.md` and the site page (effective date now 20 December 2026). The onboarding line did not mention Gemini or stored audio (the brief asked for both); it does now.
- **To decide:** the Gemini tier. Google's terms do not allow the unpaid tier for users in the EEA, Switzerland or the UK, and require 18 or older (the policy's Children section says 13). See `BEN_SETUP.md`.

## Finish
- [x] Version 0.5.0, versionCode 27 (`app/build.gradle.kts`).
- [x] Unit tests: `:app:testDebugUnitTest`, **859 tests, 0 failures, 0 errors, 0 skipped**.
- [x] Lint: `:app:lintDebug`, **0 errors, 0 fatal**, 101 warnings.
- [x] Signed release bundle: `app/build/outputs/bundle/release/app-release.aab`, 23.9 MB (8.7 MB before; the Vosk native library is about 10 MB per ABI, see DECISIONS.md). `jarsigner -verify`: "jar verified." Sentry: R8 mapping uploaded (`339fa1af-5211-312c-80e1-1265af21a808`).
- [x] Merged release manifest: 17 permissions (see `docs/privacy/PLAY_DECLARATIONS.md`, 0.5.0 addendum).
- [x] Fixed on the way: the perf build did not see the release source set (App Check with Play Integrity), so it did not compile; `app/build.gradle.kts` now adds `src/release/java` to the perf source sets.
- [x] Perf build (release with R8) on the emulator, `dumpsys gfxinfo`, reset before each pass:

| | janky frames | 90th percentile |
|---|---|---|
| Templates scrolling, 4 passes (0.5.0) | 2.6 to 2.9% | 18 ms |
| Templates scrolling, 0.4.6 first run | 2.4 to 11.4% | 18 to 36 ms |
| Templates scrolling, 0.4.6 second run | 8.0 to 10.0% | 32 to 34 ms |
| Templates scrolling, 0.4.6 before the fix | 18.2 to 36.1% | 48 to 73 ms |
| Entering the dock and 4 s on it, 3 passes (0.5.0) | 0.8 to 1.2% | 17 ms |

  Same or better than 0.4.6 on Templates. The emulator is for comparison, not an absolute (as in `AURA_CHECK.md`). Not measured: the A55.
- Nothing was committed or pushed, as asked. All of 0.5.0 phases 3 to 6 are uncommitted changes in the working tree.
