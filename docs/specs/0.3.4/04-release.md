# 04 Release 0.3.4 (versionCode 14)

Read [00-overview.md](00-overview.md). Starts only when items 01, 02 and 03 are on `main` with green unit tests.

## 1. Goal and what done looks like
- [ ] `app/build.gradle.kts:62-63`: `versionCode = 14`, `versionName = "0.3.4"`.
- [ ] A signed release APK built from that commit, installed with `adb -s emulator-5554 install -r` over the signed 0.3.3 release, with tasks, sessions,
      template choice, Split stacks, Bold preset and cities intact.
- [ ] The smoke test in section 5 passes on emulator-5554 (ticking in each template; the menu in dock and screensaver; exit; undo focus; edit widgets).
- [ ] `docs/engineering/A55_TEST_CHECKLIST.md` has a "0.3.4" section (section 6) and its stale touch/double-tap items are rewritten (listed in 02, section 3, Docs).
- [ ] `docs/engineering/UPGRADE_CHECK.md` gets a "0.3.3 to 0.3.4 (signed release builds)" table.
- [ ] Release notes written (section 7).
- [ ] One commit for the release, message ending `Co-Authored-By: Claude <noreply@anthropic.com>`.

## 2. How it works today
- Version: `app/build.gradle.kts:62-63` (`13`, `"0.3.3"`). Previous release commits bump only these two lines plus docs (e.g. `76154e3`).
- Signing: `app/build.gradle.kts:11-16,77-86` read `keystore.properties` at the repo root (gitignored; `storeFile`, `storePassword`, `keyAlias`, `keyPassword`)
  and create the `release` signing config only if it exists; without it the release is unsigned. The keystore's location and its passwords are the owner's
  (see the owner's notes); never print, copy or `cat` `keystore.properties`, `~/.auradock-signing/*` or the keystore.
- Sentry and PostHog keys: `~/.auradock-signing/sentry.properties` and `posthog.properties`; a release build prints a warning if the DSN or key is missing
  (`app/build.gradle.kts:47-48`) and still builds.
- Release build: `isMinifyEnabled = true`, `isShrinkResources = true` (R8; the Sentry plugin uploads the mapping when `auth.token`, `org` and `project` are set).
- `*.apk` is gitignored; earlier releases were kept at the repo root as `AuraDock-<version>.apk` (0.3.1 and 0.3.2 are there; 0.3.3's is not).
- `docs/release/RELEASE_NOTES.md` **does not exist**. Release descriptions so far live in the release commit messages.
- Upgrade method: `docs/engineering/UPGRADE_CHECK.md` (install the old build, make data, `install -r` the new one, compare).

## 3. Files to touch
- `app/build.gradle.kts`: the two version lines only.
- `docs/engineering/A55_TEST_CHECKLIST.md`: new section (section 6 below).
- `docs/engineering/UPGRADE_CHECK.md`: new table.
- `docs/release/RELEASE_NOTES.md`: new file (Q1).

## 4. Who writes what
All **Sonnet** (build, install, run the script, write docs). The Opus engineer from item 02 must be available to read the dream and menu screenshots/logs
before the release commit (it is their code). Order: version bump -> build -> upgrade install -> smoke -> docs -> commit.

### Build (no secrets shown)
```bash
cd /Users/albinvishwas/Developer/Projects/Active/AuraDock
test -f keystore.properties && echo "signing config present"          # presence only; never print the file
./gradlew testDebugUnitTest lintDebug                                   # must be green, 0 lint errors
./gradlew assembleRelease                                               # app/build/outputs/apk/release/app-release.apk
"$ANDROID_HOME"/build-tools/*/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk | grep "SHA-256"   # certificate digest only
cp app/build/outputs/apk/release/app-release.apk AuraDock-0.3.4.apk    # gitignored
```
Do not run `installRelease`/`installDebug` (they target every attached device; a Galaxy A55 may be plugged in).

### The 0.3.3 baseline on the emulator
```bash
adb -s emulator-5554 shell dumpsys package com.auradock | grep -E "versionName|versionCode"
```
If it is not the signed 0.3.3 release (versionCode 13): build it from commit `b7d1ef2` (versionCode 13; `76154e3` is the 0.3.3 commit, `b7d1ef2` only adds
build warnings) in a separate worktree (`git worktree add ../AuraDock-0.3.3 b7d1ef2`, copy no secrets: the worktree build reads `keystore.properties` only if
the owner places it; otherwise ask the owner), `adb -s emulator-5554 install -r` it. A debug build on the emulator has a different signature; `install -r` of the
release over it fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`: then uninstalling is a data loss, so stop and ask the owner.

Make data on 0.3.3: two tasks (one with a time 30 minutes ahead), template Split with stacks `L: DIAL, TASKS` `R: WEATHER, MONTH`, Bold preset Violet, one
Dock now session over two minutes. Note the dashboard ("N m focused this week", the tasks).

### Install over it
```bash
adb -s emulator-5554 install -r AuraDock-0.3.4.apk
adb -s emulator-5554 shell dumpsys package com.auradock | grep -E "versionName|versionCode"   # 0.3.4 / 14
```
Open the app: same tasks, same weekly focus line, Split stacks as left, Violet under Bold. (Release builds cannot be opened with `run-as`; the dashboard and the
dock are the comparison, as in `UPGRADE_CHECK.md`.)

## 5. Smoke-test script (emulator-5554)

Setup, once:
```bash
E="adb -s emulator-5554"
$E shell dumpsys battery set ac 1                                 # charging
$E shell cmd notification allow_dnd com.auradock                  # Do Not Disturb access (or Setup -> Allow)
$E shell settings put secure screensaver_enabled 1
$E shell settings put secure screensaver_components com.auradock/.dock.DockDreamService
$E shell settings get global zen_mode                             # 0 = DND off before docking
```
In the app: Focus settings -> "Focus while docked" on. Dashboard: add three tasks ("A" no time, "B" in 20 minutes, "C" 1 minute ago so it is overdue).
Taps and long presses by adb (coordinates from a screenshot): `$E shell input tap X Y`; long press `$E shell input swipe X Y X Y 1000`;
Back `$E shell input keyevent KEYCODE_BACK`; screenshot `$E exec-out screencap -p > step.png`.

1. **First-dock hint.** (Fresh data dir or first dock after the upgrade.) Dock now. Pass: about 1.5 s after the dock shows (after any intention prompt is
   answered or skipped), "Press and hold for options." at the bottom for about 6 s, then it fades. Dock again: no hint.
2. **Tap does nothing.** On Bold, tap the middle once, then twice quickly. Pass: nothing appears, the dock stays (no double-tap exit, no Undo pill).
3. **Menu, Bold, Focus on.** Long press the middle. Pass: light haptic (not visible on the emulator), scrim, the sheet rises with a blur-to-focus from the
   bottom edge, pills Exit dock (cream) and Undo focus (grey). Wait 5 s without touching: it closes by itself. Open again, touch the sheet between pills at 3 s,
   it stays until 5 s after that touch. Open again, Back: it closes, the dock stays.
4. **Undo focus.** Open the menu, Undo focus. Pass: the sheet closes, then `$E shell settings get global zen_mode` returns to the pre-dock value; open the
   menu again: only Exit dock, centred.
5. **Exit.** Menu -> Exit dock. Pass: the sheet closes, then the dock shrinks back to the dashboard.
6. **Productivity ticking.** Template Productivity, Dock now. Tap task A's circle. Pass: circle fills, A strikes and greys, stays about 0.6 s, then leaves;
   no menu. Tap B's circle and within half a second tap it again: B is back, unticked. Tick C (overdue). `$E shell dumpsys alarm | grep -c com.auradock`
   drops by one after ticking B (and comes back after un-ticking it).
7. **Focus template ticking.** Template Focus, Dock now: the Task line has a circle; tick it; the next task takes its place after the settle.
8. **Split.** Template Split, Dock now. Swipe up on the left half (`$E shell input swipe 300 600 300 200 300`): only the left changes, no menu. Long press the
   left half: menu with Exit dock, Undo focus (if Focus on), Edit widgets. Edit widgets: the left half's edit panel opens. Back closes it without saving.
   Open again, add Tasks, Done. Tick a task in the Tasks widget (as in step 6). Long press on the Now playing card (start fake media with
   `$E shell am broadcast -a com.auradock.TEST_MEDIA --es cmd start -n com.auradock/com.auradock.debug.TestMediaReceiver`, debug builds only; skip on the release build).
9. **Both landscapes in the app.** Rotate the emulator (`$E emu rotate`) to the other landscape with the menu open: it stays open at the dock's bottom.
10. **Screensaver.** Give the sensor a landscape reading: `$E emu sensor set acceleration 9.81:0:0`. Start the dream:
    `$E shell am start -n com.android.systemui/.Somnambulator` (the system's "Start now"; if it is missing on this image, use Settings -> Display ->
    Screen saver -> Start now). Pass: the dock appears (log `DockDream ... show LANDSCAPE_...`). Long press: the menu rises from the dock's bottom.
    Back: the menu closes and the screensaver stays. Undo focus: DND back as in step 4. Tick a task (Productivity or Split). Menu -> Exit dock: the dream ends
    (`$E shell dumpsys dreams | grep -i dreaming` shows not dreaming).
11. **Screensaver, other landscape and rotated window.** `$E emu sensor set acceleration -9.81:0:0` and start the dream again; repeat the long press: the sheet
    is upright and at the dock's bottom. With the emulator window in portrait (`$E emu rotate` until portrait) start the dream: the content is turned and the
    sheet still rises from the dock's bottom.
12. **Split in the screensaver.** Template Split, start the dream. Pass: no crash (see 02 Q2); Edit widgets opens the edit panel; Back closes it, the dream stays.
13. **Session count.** Exit after more than two minutes with at least one tick: the undock card counts the ticks.
14. **Gallery.** Templates: swipe to the end: GitHub, Claude usage with "Coming soon"; tap each: the thank-you line; "Use this dock" does not change the template.
15. **Logs clean.** Give the tasks distinctive titles (for example "Zebra7 report"). Pass: `$E logcat -d | grep -F "Zebra7"` prints nothing;
    `Analytics` lines carry only `event <name> [keys]`, `TaskAlarms` lines only ids. (Release builds strip most logs; run this step on a debug build of the same commit.)

Reset afterwards: `$E shell dumpsys battery reset`; `$E emu sensor set acceleration 0:9.81:0`.

## 6. New `docs/engineering/A55_TEST_CHECKLIST.md` entries
Add after "Battery checks (0.3.1)":

```markdown
## Dock menu and ticking (0.3.4)

Install `AuraDock-0.3.4.apk` over 0.3.3 (data stays).

- [ ] **Long press on a stand.** Phone on the stand, Focus on, any template. Press and hold the screen with one finger, as you would reaching over from your chair.
  Pass: after about half a second a light tick and the menu rises from the bottom edge (Exit dock, Undo focus; on Split also Edit widgets). The phone does not slide
  or tip on the stand while you hold. A normal tap anywhere does nothing; two quick taps do nothing.
- [ ] **Menu in the screensaver on the stand.** Let the screensaver start by itself. Long press: the menu opens (the screensaver does not end). Back closes the menu
  only. Exit dock ends the screensaver. Turn the phone to the other landscape and repeat: the menu still comes from the bottom edge, the right way up.
- [ ] **Menu goes by itself.** Open the menu and leave it: it closes after about 5 seconds. Touching the sheet keeps it 5 seconds longer.
- [ ] **Undo focus from the menu.** Pass: Do Not Disturb goes back to how it was (check quick settings) and the dock stays; the menu then offers only Exit dock.
- [ ] **Edit widgets.** Split on the stand: long press the right half, Edit widgets: the right half's edit list opens. Swipes on either half still change widgets
  when the menu is closed; a slow swipe never opens the menu.
- [ ] **Tick targets at arm's length.** Productivity, then Split with Tasks, phone on the stand, you seated at arm's length. Tick each task with one tap of a
  fingertip without looking closely. Pass: every tap on or just beside a circle ticks that task (and only it), never the one above or below; the strike is
  visible before the row leaves; a tap on the task's title does nothing. Count misses out of ten taps (pass: none).
- [ ] **First-dock hint.** After the update, the first dock shows "Press and hold for options." at the bottom for a few seconds, once. Readable from the chair?
- [ ] **Burn-in drift with the menu open.** Leave the dock running 10 minutes, then open the menu: the sheet sits exactly at the bottom centre and its pills
  respond where they are drawn.
```

Also rewrite the old items as listed in `02-long-press-menu.md` section 3, Docs (lines 119, 343, 366, 405, 455-457, 473-478 at `b7d1ef2`): every "touch the screen
to close the dock" becomes "Exit dock in the menu (long press)", and "Long press to edit" becomes "Edit widgets in the menu".

## 7. Release notes
`docs/release/RELEASE_NOTES.md` does not exist (Q1). Recommended new file, newest first:

```markdown
# Release notes

## 0.3.4 (14)
- Tick tasks on the dock: Productivity, Focus and the Split Tasks widget have a tick circle. The task is done, its reminder is cancelled, and it counts toward the session.
- Press and hold the dock for a small menu: Exit dock, Undo focus (when Focus is on) and, on Split, Edit widgets. Works in the screensaver too.
- Double tap no longer leaves the dock, and a tap no longer shows "Undo focus". A one-time hint shows the new gesture.
- Templates: two "Coming soon" ideas (GitHub, Claude usage). Tapping one tells us you'd like it (an anonymous count, nothing else).
```

## 8. Edge cases
- **Signature mismatch** on `install -r`: stop; never uninstall to "fix" it (it deletes the tasks).
- **Missing Sentry/PostHog properties:** the build warns and works with them off; that is a valid test build but not the release to hand out; tell the owner.
- **Lint failures** from the new code: fix before release, never baseline them.
- **Emulator image without Somnambulator:** use the Settings "Start now" route; note which in the evidence.
- **Dream start while unlocked app is in front:** the dream still starts; the gate needs a stable landscape reading within 2 s (`FIRST_READING_TIMEOUT_MS`),
  so set the sensor before starting it.
- **API levels:** the emulator is API 36; the blur cannot be checked below 31 here; note it as untested on 26-30 unless an older AVD exists (do not create one without asking).

## 9. Tests
No new unit tests in this item. Run `./gradlew testDebugUnitTest lintDebug assembleDebug` (what CI runs) and `assembleRelease`; all green.

## 10. What must not change
Signing config, ProGuard rules, Sentry/PostHog wiring, the database version (no schema change in 0.3.4; if one appeared, stop: it needs a migration test per `docs/engineering/TESTING.md`).

## 11. Evidence to bring back
- `versionName`/`versionCode` lines before (0.3.3/13) and after (0.3.4/14) from `dumpsys package`.
- The `apksigner` SHA-256 line for 0.3.4 and for the installed 0.3.3 APK (same digest). Never the keystore path or passwords.
- Dashboard screenshots before and after the upgrade.
- One screenshot per smoke step that names one, and the `zen_mode` and `dumpsys alarm` outputs from steps 4, 6 and 10.
- The test and lint summary lines.

## 12. Open questions (with recommendations)
- **Q1. Release notes file.** `docs/release/RELEASE_NOTES.md` does not exist. *Recommendation:* create it with 0.3.4 only (do not back-fill older versions in this
  commit); link it from `README.md` if the owner wants.
- **Q2. 0.3.3 baseline.** No `AuraDock-0.3.3.apk` is kept in the repo root. *Recommendation:* if the emulator already has the signed 0.3.3 (the 0.3.3 commit says it
  was installed there), use it; otherwise build `b7d1ef2` as above.
- **Q3. Somnambulator.** Not verified on this emulator image from the code. *Recommendation:* try it first; fall back to Settings "Start now".
