# 0.4.7 (24): decisions

## "When I dock" is "Ask" by default
- Before 0.4.5 the app saved the old "Focus while docked" switch only when the user tapped it, so a saved "on" is an active choice and keeps "Always focus". Nothing saved, or "off", is "Ask".
- 0.4.5 and 0.4.6 merged an untouched switch into "Always focus" and deleted the old value. On those installs the two cannot be told apart, so "Always focus" goes back to "Ask" once.
- Cost: someone who turned the switch on, or picked "Always focus" in 0.4.5 or 0.4.6, is asked again and has to pick it once more. A later choice stays.
- A choice of "Always focus" made in 0.4.4's "When I dock" (before the merge) is kept, as is "Just dock".

## Focus notification
- For timed sessions (started from Home, Focus, the sheet or Dock now). Do Not Disturb that a dock turns on by itself under "Always focus" has no length, so it has no notification; End focus is in the dock menu.
- Its own "Focus" channel, set up like the "Timer" one: low importance, no sound, no vibration. A separate channel lets it be turned off without losing the timer.
- The system draws the countdown. The minutes in the title are redrawn by an alarm that does not wake the phone, so with the screen off they catch up when it wakes. Without exact alarms they can lag by more.
- Minutes are rounded up (a new session reads 50); the Home line rounds down, so the two can differ by one.
- Own notification group. Android still shows AuraDock's silent notifications in one card when "Dock from anywhere" is also on; there "End focus" is two expands away.
- Shown only if notifications are allowed. No new permission prompt was added.
- Android 14 and later let an ongoing notification be swiped away; it comes back at the next minute.
- "End focus" goes through `FocusSessionReceiver` to `FocusSession.end()`, the same `endFocus()` as every other route.

## One label
"End focus" in the dock menu (was "Undo focus"), the running session on the Focus tab (was "End session"), Home's sheet and the notification.

## VIP row
The app count moved to its own line, "Apps · N". Chosen over shortening it on the same line: the circles and "+N" leave no room for it, above all at 1.3x.
