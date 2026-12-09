# 0.3.4 decisions by the principal

These settle the "Open questions" in specs 01 to 04. Where a spec and this file disagree, this file wins. Implementers who find that a decision
does not fit the code stop and report; they do not improvise.

Order of work: 03, then 01, then 02, then 04. Items 01 and 02 never run at the same time.

## 01 Tick tasks
- **Q1 Done colour:** follow the existing task row: `DoneCircle` fill with the white check, not `Accent`. Empty ring in `Outline`.
- **Q2 Productivity targets:** the whole row (ring and title) is the tap target, with a real minimum height of 48 dp (`AuraDockSizes.touchTarget`), not 44.
  Show 4 tasks if the emulator screenshot with the notification strip and caption shows no clipping; otherwise 3, and the existing "+N more" line
  carries the rest. No overlapping invisible hit boxes. A long press on a row must still open the menu once item 02 lands (the row takes taps only).
- **Q3 Posted reminder:** yes. `TaskNotifier.cancel(id)` from `TaskRepository.setDone(done = true)`, with the Robolectric test, in the item 01 commit.
- **Q4 Split:** the 48 dp box is around the ring only; the title is not a target.
- The Split Tasks widget's existing tick is brought up to the same behaviour: strike, haptic, and the row stays for the "Task tick" motion before it goes.

## 02 Long-press menu
- **Q1:** Exit in the screensaver stays `finish()`.
- **Q2:** Opus first checks on the emulator whether Split runs in the screensaver in 0.3.3 and reports the result. The dream gets a back dispatcher owner
  either way. Edit widgets stays available in the screensaver.
- **Q3:** the screensaver logs the existing `focus_undone` event too. No new event, no new property.
- **Q4:** the session line is hidden while the hint is visible. Hint at `padding(bottom = AuraDockDockLayout.safeVertical)`.
- **Q5:** people upgrading from 0.3.3 see the hint once as well.
- **Q6:** a new `DockMenuSheet` built from the same tokens. `AuraSheet` is not changed.
- **Q7:** the hint flag lives in its own preferences file and is not backed up.
- **Q8:** Edit widgets edits the half under the long press.
- **Q9:** the menu may open over the intention prompt; the keyboard closes when it does.
- **Q10:** approved: add `ui-test-junit4` (testImplementation) and `ui-test-manifest` (debugImplementation) for the four `DockGestureTest` cases. If they
  cannot be made reliable under Robolectric, say so and move those four checks to the emulator script in 04; do not ship flaky tests.
- A long press that starts on a control which takes the touch does not open the menu. That is accepted.

## 03 Demand test
- **Q1:** the card shows only the title, centred, `Section` type in `OnSurfaceVariant` on the black card. Badge and description below, as for every card.
- **Q2:** the thank-you line replaces the description for 3 seconds (a Motion token), timed in the ViewModel. No Android `Toast`.
- **Q3:** on a Coming soon page the bottom pill does not say "Use this dock". It stays in place (no layout jump) as a quiet pill (`QuietPill`) labelled
  "Coming soon". A tap on the card or on that pill does the same thing: the message and the event.
- **Q4:** the property stays `template`, with the per-event code list (`EVENT_CODES`), so `github` and `claude_usage` are valid only for
  `template_interest` and never for `template_changed`. The existing test that pins the template codes keeps passing unchanged.

## 04 Release
- **Q1:** create `docs/release/RELEASE_NOTES.md` with 0.3.4 only. No README link.
- **Q2:** the emulator already has the signed 0.3.3 (13); use it as the baseline.
- **Q3:** try the Somnambulator route first, then Settings "Start now".
- The smoke test also checks the `flush sent, events=N` line in logcat after leaving the dock.

## Later decisions (Opus as principal, 2026-12-01)
- Fable was unavailable from item 03's review on; Opus is the principal, writes the gesture and dream code and reviews every diff.
- 01: a tick is recorded at the tap (`DockTicks`), not when the database re-emits, so the ticked row never vanishes for a frame.
- 02 Q2 answered on the emulator: **the Split template crashed the screensaver in 0.3.3** (`IllegalStateException: No NavigationEventDispatcherOwner ...
  no OnBackPressedDispatcherOwner`, from Split's two `BackHandler`s). The dream's own `OnBackPressedDispatcher` fixes it; verified (Split runs, Back
  closes the menu, a second Back ends the dream).
- 02: a tap on the real screensaver does not end it (Android 16 emulator). Settings' screensaver *preview* does end on any touch; do not use it for tests.
  The emulator swaps in SystemUI's low-light clock when its light sensor reads dark: set `emu sensor set light 1000` before testing.
- 02: `DockMenuController` handles Edit widgets itself; Exit and Undo focus go to the owner. Undo focus runs only if Focus is still on when the sheet has gone.
  The hint is not marked shown if the dock closes while it is on screen. `DockHintStore` was written by Opus (needed to compile the owners).
