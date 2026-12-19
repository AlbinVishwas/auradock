# 0.5.0 decisions

Every call made during 0.5.0 that the brief did not spell out. Newest phase last.

## Phase 1: dock fixes

**Bold template left thin lines at the left and bottom (root cause).**
The dock's burn-in protection moved the whole dock with `offset(+x, -y)`. Moving the content layer right and up exposed a strip of the app's own
`ScreenBackground` (blue-black `#03060F`) on the left and bottom edges. On top of that, `ScreenBackground` paints a status-bar fade scrim, and it was
drawn over the dock's top edge (a ~32 px navy band). Bold is the template with a pure black background, so the leak showed most there. Measured before the fix
(Bold, 20:9, drift pinned to its maximum): left edge avg RGB (4, 16, 47), bottom (4, 15, 43), top (3, 6, 15). After: 0, 0, 0 on every edge.

**Fix at the source, no padding.**
- `BurnInProtection` now lays the drifting layer out 4 dp (`AuraDockMotion.BurnInRangeDp`) larger than the screen on every side and moves it inside that
  bleed, so the drift can never expose what is behind the dock.
- `ScreenBackground(statusScrim = false)` while the dock is on screen (`MainActivity`), so the scrim stays on the app's own screens only.
- `DockDreamService` sets `layoutInDisplayCutoutMode = SHORT_EDGES` so the screensaver also runs under a cut-out.

**Exit dock and Timer moved out of the long-press menu into one tap control group.**
A tap on the dock shows a small glass group ("Exit dock" and "Timer") at the bottom centre, 24 dp above the system bars and display cut-out
(`DockControls.kt`); it fades after 4 s (`AuraDockMotion.DockControlsShown`) and any touch on it keeps it up. A long press keeps End or Start Focus,
Edit widgets, the mic, Cancel and Done. The old `EXIT` action is no longer in the menu list (the enum value stays; the control group uses it).

**Colour option removed from the long-press menu.** The colours are still chosen on the template's own page in Templates.

**Bold shows no alarm.** Removed the floating alarm from Bold only; Digital (and every other template that shows one) keeps its alarm. Because Bold no
longer shows it, its page in Templates no longer has a "Next alarm" tile either (the tile would have been untrue).

**Hosts that could not be checked.** The Galaxy A55 (RZCY40Q6A6A) was not connected, so the "every template fills the screen on the A55" check was not run
there. Checked on the emulator at 20:9 (2400x1080), at 16:9 (1920x1080) and with the punch-hole cut-out overlay instead (see PROGRESS.md). The emulator can
only reach one landscape direction (ROTATION_90), so reverse landscape was not checked.

## Phase 2: user flow and quick timer

- Home had no entry for a timer at all (the timer lived on the Focus tab behind a Timer segment). Home now has a quick row with a "Timer" button
  (and "Show timer" while one runs). The slot beside it is for Ben (Phase 6).
- The quick timer presets changed from 5/15/25/50 to **5/10/15/25/45** minutes as the brief says; Custom opens the wheel (max 24 h, as before).
- The last-used duration is shown first and selected. It is kept in its own prefs file (`auradock_quick_timer`), a number only.
- A chip starts the timer at once. No Start button on the chips; the Custom wheel keeps its own "Start timer".
- On the dock a tap on a timer chip needs 3 taps (tap the dock, Timer, chip). The brief's 2-tap target is met from Home (Timer, chip).
- No flow is above 3 taps (see the table in PROGRESS.md), so there is nothing to propose under 2.3.

## Phase 3: templates page

- Grid cards show the snapshot and the name only; the one-line description is gone. A card is the snapshot at a fixed aspect ratio plus one line
  (`maxLines = 1`), so every card is the same size.
- The description is on the template's own page (it already was; kept).
- Coming-soon cards show only the title; the "Thanks for your interest." reply moved into the badge so nothing is lost.
- Spotted, not changed (outside this phase): at font scale 1.3 with display size Largest the bottom bar's "Templates" label is cut to "Templat".

## Phase 4: call screen

**Why Answer and Decline could not be tapped (cause).** Two findings; the first is confirmed on the emulator, the second is the best-supported cause for the
reported behaviour and could not be reproduced here.
1. *The send was silent.* `DockData.sendPendingIntent` swallowed every failure (`runCatching { ... }.isSuccess`, the result thrown away). When the phone
   app gave no answer or decline intent, or Android refused the send, the button did nothing and nothing said so.
2. *The screensaver has no visible activity.* The Answer and Decline buttons start the phone app's call screen (an activity) from a `PendingIntent`.
   In the in-app dock that is allowed (the dock is an activity). In the screensaver (a `DreamService`) AuraDock has no visible activity, so Android 14+ may
   refuse the activity start, and the failure is the silent one above. On the emulator the in-app dock answers and declines fine through the intent (checked),
   but a dream cannot be started there (`cmd dreams` needs root), and the Galaxy A55 was not connected, so the screensaver path is **not reproduced**.
Also found and fixed on the way: a tap on the dock while the phone was ringing brought up the Exit dock / Timer group over the call screen. A dock tap is now
ignored while a call screen is up.

**Fix.** `CallActionRunner` (`dock/notify/CallControl.kt`, unit-tested in `CallActionRunnerTest`): the phone app's intent first, as asked. If there is none, if
the send fails, or if the call is still ringing 1.2 s after a successful send, `TelecomManager.acceptRingingCall()` / `endCall()` take over, but only with
`ANSWER_PHONE_CALLS` (declared in the manifest, asked once on the call screen with a reason). Checked on the emulator with the intents switched off by a debug command
(`call_no_intents`): the note "Allow AuraDock to answer calls so these buttons work here." appears, Allow shows Android's prompt, then Answer answers through
`TelecomManager` with the dock staying on screen, and End call ends it.
- The permission is asked only in the in-app dock. The screensaver has no activity to show Android's prompt from, so there the note is not shown and the fallback
  works only if the permission was already granted from the dock. This is a real gap for a first call that arrives while the phone is on the screensaver.
- After Allow the user taps Answer again (the first tap is not replayed).

**Design.** Two 72 dp glass circles (fill, hairline edge) tinted Answer green and Decline red (#FF5A4E) at 45 %, white phone glyph (Decline turned 135°), label 11 sp under
each, press scale 0.96 over 130 ms with the dock's easing, no bounce. All values are tokens in `AuraDockNotify`. Caller name large, subtitle under it, as before.

**In-call controls** (glass, 64 dp, labels): Mute, Speaker, Keypad, End call (red, 72 dp, as Decline).
- *Mute*: `AudioManager.isMicrophoneMute`, with its state shown ("Unmute"). Works on the emulator (the system mic-off icon appears).
- *Speaker*: `setCommunicationDevice` (Android 12+), `setSpeakerphoneOn` below. The state is read back; a phone that ignores the change loses the button until the app
  restarts. On the emulator the button disappeared on first tap because it has a speaker and no earpiece, so it cannot leave the speaker. **Mute and speaker are not
  verified on the Galaxy A55** (not connected). Not stored between runs on purpose: a read-back that lags would hide a working button for good.
- *Keypad*: the brief says `TelecomManager.showInCallScreen(true)`. On Android 16 that call needs `READ_PHONE_STATE` (it threw on the emulator), a permission this
  release does not take. The button instead opens the phone app's own call screen through the call notification's tap intent; the keypad is there, one tap away.
- *Add call*: not offered. Adding or merging a call needs the default-dialer role, which AuraDock does not take, and `showInCallScreen(false)` would only repeat
  what Keypad does. Not offered rather than a second button doing the same thing.
- *End call*: the phone app's hang-up intent, then `TelecomManager.endCall()` (API 28+, needs `ANSWER_PHONE_CALLS`).

**Privacy.** Manifest gains `ANSWER_PHONE_CALLS` (runtime) and `MODIFY_AUDIO_SETTINGS` (normal, nothing asked). Updated to match: `PRIVACY.md`, `site/privacy/index.html`,
`docs/store/DATA_SAFETY.md`, `docs/privacy/PLAY_DECLARATIONS.md` (the lines that said "no phone permission" and "never touches the telephony stack").

## Phase 5: dock without charging

- **Setting.** Focus settings, a new card "Dock when idle" under "Focus when docked" (the card that holds the "When I dock" choice): Off (default), After 1 min, After 2 min,
  After 5 min. Saved in `auradock_focus_settings` (`idle_dock`). A caption says when it works.
- **Rules** (`dock/idle/IdleDock.kt`, tested in `IdleDockRulesTest`): the dock opens by itself only if the setting is on, the app is open (resumed), the phone is held sideways, no
  charger is in, the battery is at least 20 %, nothing has touched the app for the chosen time, and the dock is not already showing. The watcher checks every 5 s.
- **"Landscape".** The app's own screen is locked to portrait, so the window cannot tell. "Held sideways" is read from the accelerometer with the same classifier and
  stabiliser the screensaver uses (`classifyOrientation`, `OrientationStabilizer`), listened to only while the setting is on and no charger is in.
- **Idle time** is the elapsed time since the last touch or key (`Activity.onUserInteraction`), or since the app came to the front. Nothing about the touch is read.
- **Entering** uses `enterDock("idle_dock")` directly, not the "Dock now" path, so it never opens permission prompts by itself. Focus follows the user's "Focus when docked" choice as
  for any dock, because the in-app dock turns it on the same way.
- **Battery.** While an idle dock runs on battery the level ("60%") shows in the top right corner, inside the burn-in drift, in the dock's text colour (red in night mode). Below 20 % on battery
  the dock closes (`shouldLeave`), the screen's keep-on flag goes with it and the phone sleeps on its own timeout. It is not opened below 20 % either. With a charger in, the label
  goes and nothing closes.
- **What Android does not allow (so it is not built).** Android starts the dock from other apps or the lock screen only through the system's screensaver, and only while charging
  (or docked). An app cannot start itself over another app or the lock screen without a charger, so "Dock when idle" works only while AuraDock is open. Charging and the screensaver are unchanged.
- **Privacy.** A row in `PRIVACY.md` and `site/privacy/index.html`: the motion sensor and battery level are read on the phone, nothing is stored or sent. No analytics event was added
  (the scrubber's `source` list does not include "idle_dock", so the Sentry dock-start trace name is the only place it appears, as a code).


## Phase 6: Ben

- **Model and limits.** One constant, `BenConfig.MODEL = "gemini-3.5-flash-lite"`. The per-user rate limit of 20 requests a minute is set by the owner in the Firebase console; the app also keeps its own sliding
  window of 20 a minute so a runaway loop cannot spend the quota. Replies are capped at 160 tokens, temperature 0.2, 20 s timeout.
- **Gemini only picks.** The app validates (`BenCommands.parse`) and runs everything, and writes every sentence on screen. Results are never sent back to Gemini, so each ask is one question and one answer (no memory,
  nothing to leak between asks). Sent: the typed or said text (400 characters at most) and the phone's local time. Not sent: tasks, contacts, calendar, notifications, any audio.
- **Reminders are tasks with a time.** `createReminder` adds a task due at that time through the existing task, reminder and exact-alarm code, so it appears in Tasks and rings like any other. It also gets Undo.
- **Alarms.** `ACTION_SET_ALARM` with `EXTRA_SKIP_UI` (permission `SET_ALARM`, a normal permission). Android does not say whether the clock app kept it, so the card says "Alarm sent to your clock app", not "Alarm set".
- **Calls.** Contacts are read on the phone and matched in memory (`ACTION_DIAL` only, no `CALL_PHONE`). The existing `READ_CONTACTS` is asked in words first ("Ben needs to read your contacts..."), then by Android.
- **Taps to reach Ben.** Home: one tap ("Ask Ben"). Dock: two taps (tap the dock to show the controls, then Ben). The brief said one tap from both; on the dock the first tap is the one that already brings up every control (Exit dock, Timer),
  and a permanent Ben button would sit on a clock face we were told not to change. "Hey Ben" is the zero-tap way on the dock.
- **Failures.** Offline, too slow, busy, blocked (App Check or the API not enabled) and anything else each have one calm line.
- **Debug fake brain.** Debug builds can answer with a chosen function (`ben_pick`, `ben_say`, `ben_live`), so the cards can be tested with no network and no key. It does not exist in release (`BuildConfig.DEBUG`).
- **Wake word: Porcupine rejected.** Picovoice's own FAQ says it is "a B2B company" with "no dedicated free or paid plans for personal or non-commercial use", and its engine and models are proprietary (only the SDK wrappers are
  Apache 2.0). A free app that may become paid is not something its terms promise to allow, so it is not used. **openWakeWord rejected:** the ready-made models are CC BY-NC-SA (non-commercial), and "hey ben" would need our own training.
  **Chosen: Vosk** (Apache 2.0, `com.alphacephei:vosk-android` 0.3.75, model `vosk-model-small-en-us-0.15`, also Apache 2.0). The recogniser is given the grammar `["hey ben", "[unk]"]`, so it can only answer that phrase or "unknown".
- **Speech files are downloaded once, not bundled.** The model is about 40 MB (68 MB unpacked). Bundling would take the app from 8.7 MB to about 50 MB for everyone, including people who never turn this on, and the repo is public.
  `WakeWordModel` fetches it when the user turns "Listen for Hey Ben" on, checks the SHA-256 (`30f26242...942498`), refuses any archive entry that would write outside its folder, and keeps it in the app's private, not-backed-up storage.
  After that listening works offline. **Decision for you:** if you would rather bundle it (offline from the first second, 50 MB app) or ship it as a Play Asset Delivery pack, tell me; the hook is `WakeWordModel`.
- **Listening only while a dock is on screen.** `WakeWordRules`: setting on, microphone allowed, speech files present, a dock showing (the app's or the screensaver) and Ben's sheet closed. A foreground service of type `microphone` holds the mic
  (Android's rule for background recording; the screensaver is not an activity) with a visible "Listening" notification, and stops when any condition stops being true. Verified on the emulator (service foreground with the mic, 16 kHz capture open while
  the dock shows; both gone after Exit dock).
- **After "Hey Ben".** A soft tone, Ben's sheet opens and starts listening (`SpeechRecognizer`), and a sheet opened by voice closes itself 10 s after the answer unless a card is waiting. The recogniser and the wake word never share the mic: the wake word lets go
  while the sheet is open.
- **Setting.** Settings, Dock: "Listen for Hey Ben", off by default; turning it on asks for the microphone and fetches the files; the row says what is happening. Offered once in onboarding on the last page, off unless turned on.
- **Not verified, needs the A55:** the microphone inside the screensaver (DreamService) on real hardware, background-start limits on Samsung, whether the real mic hears "Hey Ben".
- **Licences:** `docs/licenses/THIRD_PARTY_ADDENDUM.md`.
- **App size.** The signed release bundle grew from 8.7 MB to 23.9 MB. About 10 MB per ABI is Vosk's native library (`libvosk.so`: arm64-v8a 10.0 MB, armeabi-v7a 9.0 MB, x86 and x86_64 about 10.3 MB each); Play delivers one ABI per device, so a phone downloads roughly 10 MB more, not 15. Firebase AI Logic and App Check account for the rest.
  The speech model is not in this number (downloaded when "Hey Ben" is turned on). **Decision for you:** if you want the app back near 9 MB for everyone, the library could also be an on-demand Play feature module; I did not build that (bigger change, needs Play delivery to test).
