# Galaxy A55 test checklist

Things that can only be properly checked on real Samsung hardware. Run the whole list on the A55
(latest Android / One UI) before V1 rollout. Each item says what to do and what "pass" looks like.
Items marked *(not built yet)* are known needs for planned steps; the feature must exist first.

Emulator notes that explain some of these items are in the "Why" lines.

## How to install the APK

For testers. AuraDock is not on the Play Store yet, so it is installed from a file (`AuraDock-0.1.2.apk`). Menu names
vary a little between One UI versions; the idea is the same.

1. **Get the file onto the phone.** Download it from the link you were sent (Chrome saves it to Downloads), or copy it
   over USB. Open the **My Files** app and tap the APK, or tap "Open" on Chrome's download notification.
2. **Allow installs from that app (first time only).** Samsung shows "For your security, your phone is not allowed to
   install unknown apps from this source". Tap **Settings**, switch on **Allow from this source** (for Chrome or My Files,
   whichever you opened the file with), press back, and tap **Install**. The same switch is under
   Settings > Apps > (the app) > Install unknown apps, or Settings > Security and privacy > More security settings >
   Install unknown apps.
3. **If the install is blocked by Auto Blocker.** Newer One UI turns on Auto Blocker, which stops installs from
   outside the stores. Go to Settings > Security and privacy > **Auto Blocker** and switch it off (or switch off only
   "Block installation of apps from unauthorized sources" if you see that option), then try again. You can switch it
   back on afterwards.
4. **If Google Play Protect asks.** A "Scan app?" or "App blocked" box can appear. Choose **More details > Install
   anyway** (or **Scan app** and then install). The app is signed by us but is not on Play, so Play Protect does not
   recognise it.
5. **Open AuraDock** and follow the setup. Every permission can be skipped and allowed later from the dashboard's
   **Setup** button.
6. **Keep it running.** Settings > Battery > Background usage limits: make sure AuraDock is not in "Sleeping apps" or
   "Deep sleeping apps" (add it to **Never sleeping apps**). Otherwise task reminders can arrive late or not at all.
7. **Updating.** Install the new APK over the old one: your tasks and settings stay. It only works because every build
   is signed with the same key; if the install says "App not installed", uninstall first (that deletes your tasks) and
   report it.
8. **Report** the version shown by Settings > Apps > AuraDock (it starts with 0.1.2) with anything you find.

## Screensaver (DockDreamService)

- [ ] **Onboarding "Dock it, and AuraDock appears" step.** The 3-frame animation loops; "Choose AuraDock as
  screensaver" opens the screensaver page and "Set screen timeout" opens Display settings. After choosing AuraDock
  and coming back, the first button turns into "✓ AuraDock is your screensaver" (if Samsung keeps the choice
  elsewhere the check just does not show; note it). The same explanation is on the Setup page.
- [ ] **AuraDock appears in the screensaver picker.**
  Settings > Display > Screen saver. Pass: "AuraDock" is listed and can be selected; the start option
  offered is "while charging".
  *Why: confirmed by the owner that third-party savers (Google Photos) are listed; AuraDock must too.*
- [ ] **Starts by itself while charging.**
  Select AuraDock, plug in a charger, leave the phone alone past the screen timeout. Pass: AuraDock's dock
  screen appears (not Samsung's clock or a black screen) within a few seconds of the timeout.
- [ ] **"Stay awake" does not hide the saver.**
  Check Developer options > Stay awake is off (it is on in the emulator). Pass: with it off, the saver starts;
  note in the results if it was on and the saver never started (expected: it never starts).
- [ ] **Exit dock in the menu.**
  With the dock showing, long press and choose Exit dock. Pass: the menu closes, then the screensaver ends and the phone is awake. A plain tap does nothing.
- [ ] **Live clock.**
  Leave the dock showing across a minute change. Pass: the time updates at the start of the minute.
- [ ] **Dark room does not swap AuraDock for another clock.**
  The emulator replaced AuraDock with the system's "low light clock" when its light sensor read dark.
  Run the dock in a dark room. Pass: AuraDock stays; if the phone shows its own clock instead, record it.
- [ ] **Does not start when not charging.**
  Unplug and let the screen time out. Pass: normal sleep, no dock.

## Orientation gate (accelerometer)

- [ ] **Landscape on a real stand.**
  Put the phone on your actual stand, both landscape directions, and let the saver start. Pass: dock shows
  upright, not sideways or upside-down, in both directions.
- [ ] **Real stand tilt.**
  Note the tilt of your stand. Pass: the dock still shows. Fail example: the dock closes because the phone
  leans back too far (see the 53-degree limit in `OrientationGate.kt`; record the stand's tilt if it fails).
- [ ] **Auto-rotate locked to portrait.**
  Quick settings: set "Portrait" (rotation locked). Put the phone in landscape and let the saver start.
  Pass: dock still shows upright (AuraDock rotates the content itself), left and right.
- [ ] **Auto-rotate on.**
  Same with Auto rotate on. Pass: dock shows upright, content is not rotated twice.
- [ ] **Portrait and flat close the saver.**
  Start the saver with the phone upright, then lying flat on a table. Pass: each closes within about a second
  and the phone sleeps normally.
- [ ] **First reading is not slow.**
  Pass: the screen is black for no more than about a second before the dock appears.
- [ ] **Bumping or picking up while docked does not close the dock.**
  With the dock showing, nudge the phone, tilt it toward portrait, or lay it flat. Pass: the dock stays until you
  use Exit dock in the menu (long press) or Back (only those close it).
- [ ] **Flipping the stand while docked.**
  While the dock shows, turn the phone from left-landscape to right-landscape. Pass: content turns upright
  again without closing.

## Templates and display

- [ ] **Minimal is visibly dim on the AMOLED.**
  Pick Minimal, dock the phone in a dark room, in the screensaver and in the app. Pass: the screen is very dim
  (window brightness is set to 5%; the emulator only logs it), the digits are soft gray, and nothing looks
  pure white. Also check the time is still readable in a dim room.
- [ ] **Samsung honors the screensaver's brightness request.**
  Same check, screensaver only. Pass: Minimal is dimmer than Classic. If Samsung ignores window brightness
  inside a screensaver, record it (the fix would be a different dimming method).
- [ ] **Classic looks the same in the screensaver and in the app.**
  Dock via the screensaver, then via the app (charging + landscape). Pass: same layout, same clock, same card.
- [ ] **Burn-in drift is invisible but real.**
  Leave the dock for 10+ minutes. Pass: you do not see it move, but a marker on the screen edge shows the
  content has shifted a few millimeters after several minutes.
- [ ] **Chosen template survives a reboot.**
  Pick Minimal, reboot, dock. Pass: Minimal is still selected in the Templates screen and used by the dock.
- [ ] **Weather shows a dash, not fake data.**
  Pass: Classic shows "—" under the date (until step 8 adds real weather).

## Dock now and the in-app dock

- [ ] **"Dock now" forces landscape.**
  Hold the phone upright (portrait, auto-rotate off or on), open AuraDock, tap "Dock now". Pass: the screen turns
  to landscape and shows the dock; turning the phone upside down flips it with the sensor (either landscape).
- [ ] **One-time "Viewing full screen" notice.**
  The first time the dock hides the system bars, Android shows a "Viewing full screen / Got it" dialog. Pass:
  it appears once, "Got it" dismisses it, and it does not block the dock afterwards. (It appeared on the
  emulator; Samsung may word it differently or not show it.)
- [ ] **System bars and gestures.**
  In the dock, the status bar and navigation bar are hidden. Pass: swiping from the screen edge shows them for a
  moment and they hide again; the dock is not left with a bar stuck on screen.
- [ ] **Exit dock in the menu and Back close the dock.**
  Pass: a long press then Exit dock closes it; the Back gesture (menu closed) closes it; either way the dashboard comes back in portrait
  (not stuck in landscape) and the screen can sleep normally again.
- [ ] **Automatic dock does not re-open after a touch.**
  Charge the phone in landscape (on the stand) with the app open; the dock shows. Tap to close. Pass: the
  dashboard stays (no instant re-open); lift the phone to portrait and put it back in landscape: the dock shows
  again.
- [ ] **Dock now when not charging.**
  Unplug and tap "Dock now". Pass: dock shows and the screen stays on while it is visible; it stops staying on
  after you close it.

## Weather and location

- [ ] **Location permission prompt on Samsung.**
  Tap "Allow location for weather" on the dashboard. Pass: Samsung shows the prompt for *approximate* location only
  (no "Precise" switch), "While using the app" works, and the weather line appears within ~10 seconds.
- [ ] **Deny, then the quiet fallback.**
  Deny the prompt. Pass: the dashboard and the Classic dock show "—" (no error text, no fake numbers) and the link
  "Allow location for weather" stays. Deny twice: the link changes to "Allow location in Settings for weather" and opens
  AuraDock's app settings.
- [ ] **Location services switched off.**
  Turn the phone's Location toggle off (quick settings) with permission granted. Pass: "—", no crash. Turn it back on and
  reopen the app: weather returns (allow the 1-minute retry pause).
- [ ] **Real location, real numbers.**
  Compare with a weather app at your real location. Pass: city name and temperature within a degree or two; condition
  matches (clear / cloudy / rain).
- [ ] **City name from Samsung's Geocoder.**
  Pass: the city shows next to the condition. If the phone has no geocoder the city is simply left out (note which).
- [ ] **Units.**
  Pass: °C on an Indian/UK/EU region setting. Change Settings > General management > Language > Region to the United
  States: after reopening, the same weather shows in °F.
- [ ] **Offline.**
  Turn Wi-Fi and mobile data off with no saved weather (clear the app's storage): "—". With recent weather saved (under
  30 minutes old) it keeps showing until it is 3 hours old, then shows "—".
- [ ] **Screensaver shows weather without opening the app.**
  Let the screensaver start from cold (force-stop the app first). Pass: weather appears in the Classic dock within a few
  seconds (it may show "—" for a moment first). Records whether Samsung lets the screensaver use the network.
- [ ] **Refresh timing.**
  Leave the phone docked for an hour. Pass: the temperature updates about every 30 minutes only when you wake or dock it
  (there is deliberately no background refresh).

## Focus template

- [ ] **Readable at a glance.**
  Dock with Focus selected. From about 1.5 m: Pass: the clock is readable, and the NEXT / TASK lines are legible but
  clearly secondary (no glare, mostly black).
- [ ] **Next event is right.**
  With real calendar events: Pass: it shows the next *timed* event that has not started, skips all-day events and events
  already under way, and shows nothing for events once none are left today.
- [ ] **Top task is right.**
  With a few tasks: Pass: an overdue task wins (earliest overdue first); otherwise the earliest due time; otherwise the
  oldest task without a time. Tick the shown task off in the app: the next one takes its place within a minute.
- [ ] **Nothing to show.**
  Finish every task and clear today's events: Pass: just the clock, no empty labels.

## Productivity template and readability

- [ ] **Readable from across a desk.**
  Dock the phone on your stand with Productivity selected and stand 1 m, then 2 m away. Pass: the time is readable at 2 m;
  task titles and event titles are readable at 1 m. Note the distance at which task titles stop being readable. If they fail
  at 1 m, the font sizes in `DockContent.kt` (tasks 26sp, events 24sp) need to go up, and the number of rows down.
- [ ] **Everything fits the A55 screen.**
  With 4+ open tasks (one overdue), "+N more", and 3 upcoming events: Pass: nothing is clipped at the bottom, with the
  slow burn-in drift moving it a few millimetres. Try long titles (30+ characters): they end in "…" and never wrap.
- [ ] **Camera cutout.**
  In landscape the punch-hole camera sits on one short edge. Pass: no text runs under it, in either landscape direction.
- [ ] **Burn-in safety.**
  Leave Productivity docked for a few hours at night. Pass: the screen is only thin text on black (no bright blocks), and
  afterwards a black screenshot/wallpaper test shows no ghosting of the divider line or text.
- [ ] **Colours at night.**
  In a dark room. Pass: white clock digits are not glaring; task and event text is soft gray-white; the overdue amber is
  visible but not harsh.
- [ ] **All four templates.**
  Templates screen shows Classic, Focus, Minimal, Productivity with correct previews of *your* real tasks/events/weather;
  choosing each and docking looks the same as its preview. Pass: yes for all four, in the app and in the screensaver.

## Tasks (dashboard)

- [ ] **Swipe to delete does not fight the Back gesture.**
  Samsung's gesture navigation treats a swipe from the screen edge as Back. Swipe a task left, starting well inside
  the row, then starting near the right edge. Pass: the first deletes the task; the second may trigger Back, but
  the app never closes unexpectedly and a task is never deleted by mistake.
- [ ] **Typing a task on Samsung Keyboard.**
  Add a task with a title and a time. Pass: the keyboard does not cover the "Add task" button (the sheet scrolls
  or resizes), the hour/minute boxes accept typing, and Done on the keyboard saves the task. (On the emulator
  fast scripted typing scrambled the time boxes; this check is about real fingers.)
- [ ] **Overdue highlight appears by itself.**
  Add a task due 2 minutes from now and leave the dashboard open. Pass: within a minute of the due time the row
  turns amber without touching anything.
- [ ] **Midnight.**
  Tick off a task late in the evening, then look again after midnight. Pass: the finished task is gone; an
  unfinished one from the day before is still there.

## Task reminders (alarms and notifications)

- [ ] **Notification permission prompt.**
  Fresh install. Add the first task that has a time. Pass: Android asks "Allow AuraDock to send you notifications?"
  once. Allow: reminders appear. Deny, then add another timed task: no second prompt, the task is still saved, no
  notification appears (and nothing crashes).
- [ ] **Exact-alarm permission flow.**
  New installs on Android 14+ start with exact alarms *denied*. Add a task with a time: the sheet shows
  "Reminders may arrive a few minutes late" with an "Allow exact alarms" button. Tap it. Pass: Android's "Alarms &
  reminders" page for AuraDock opens; switch it on and come back: the hint is gone. Then add a task due in 2
  minutes. Pass: the notification arrives at the minute (not 5+ minutes later).
- [ ] **Inexact fallback is usable.**
  With exact alarms off, add a task due in 5 minutes. Pass: the notification still arrives (may be a few minutes
  late). Note how late it was.
- [ ] **Reminder on time with the screen off.**
  Add a task due in 2 minutes, lock the phone, put it down. Pass: the screen wakes/the notification sounds at the
  due minute, and tapping it opens the AuraDock dashboard.
- [ ] **Tapping the notification.**
  Pass: opens AuraDock on the dashboard; the notification disappears.
- [ ] **Checking off or deleting cancels the reminder.**
  Add a task due in 3 minutes, tick it off (or swipe-delete) after 1 minute. Pass: no notification at the due time.
- [ ] **Editing the time reschedules.**
  Add a task due in 10 minutes, edit it to 3 minutes. Pass: it fires at the new time only, once.
- [ ] **Alarms survive a reboot.**
  Add a task due in 10 minutes, restart the phone, do not open AuraDock. Pass: the notification still arrives at the
  due time. (This is the BOOT_COMPLETED receiver; on the emulator it could only be checked that the receiver is
  registered, since a script cannot send that protected broadcast.)
- [ ] **Alarms survive an app update.**
  Install a new build over the old one with a task pending. Pass: it still fires (MY_PACKAGE_REPLACED).
- [ ] **Samsung "Sleeping apps" / "Deep sleeping apps".**
  Settings > Battery > Background usage limits. Put AuraDock in "Sleeping apps", add a task due in 5 minutes, lock
  the phone, wait. Record whether it fires and how late. Then move AuraDock to "Never sleeping apps" and repeat.
  Pass: fires on time at least when set to "Never sleeping apps". If it fails when sleeping, the onboarding screen
  must tell testers to set "Never sleeping".
- [ ] **Force-stop clears alarms (expected).**
  Settings > Apps > AuraDock > Force stop: pending reminders are lost until the app is opened again. Pass: after
  opening AuraDock once, pending timed tasks fire again (the app resets them on start-up).
- [ ] **Do Not Disturb.**
  With DND on (manually), a task reminder is silenced like any other notification. Record the behaviour. (Dock mode
  DND handling arrives in step 9.)
- [ ] **Notification channel settings.**
  Long-press a reminder > settings. Pass: a "Task reminders" channel exists; turning its sound off works.

## Notification listener *(not built yet)*

- [ ] **Notification listener disconnects.**
  Enable notification access, then let the phone idle overnight / force-stop the app. Pass: after reopening
  AuraDock, mirrored notifications appear again without re-granting access.

## Do Not Disturb while docked (Focus)

- [ ] **Granting access.**
  Dashboard > Focus > "Allow Do Not Disturb access". Pass: Samsung's access list opens (it may be called "Do not disturb
  access" or "Modes access"), AuraDock is listed, switching it on and pressing Back returns to the Focus page showing
  "Ready: Do Not Disturb turns on when you dock".
- [ ] **DND turns on when docked, in the app and in the screensaver.**
  With Do Not Disturb off, tap "Dock now" (then separately let the screensaver start). Pass: the Do Not Disturb icon shows
  in the status bar / the quick-settings tile turns on while the dock is showing, within a second of docking.
- [ ] **Starred contacts really ring, others do not.**
  Star a contact (Contacts > favourites). Dock the phone and call it from another phone: Pass: the call from the starred
  contact rings; a call from a non-starred number is silent; an alarm (set a 2-minute one) still rings; a WhatsApp/SMS
  message makes no sound.
- [ ] **Your own settings come back exactly.**
  First set Do Not Disturb up your way (for example allow "Calls from favourites" and "Alarms", and some "Hide
  notifications" options), leave it OFF, dock, undock. Pass: open the DND settings: every choice is as before. (Android may
  show two internal flag bits differently; the visible options must be identical.)
- [ ] **Never overwrites your own DND.**
  Turn Do Not Disturb on yourself (and, separately, a Samsung mode such as Sleep or Driving). Dock, undock. Pass: it is on
  the whole time and is still on afterwards, with your settings untouched.
- [ ] **You change it while docked.**
  Dock, then switch Do Not Disturb off yourself from the shade. Undock. Pass: it stays off (AuraDock does not switch it back
  on or "restore" anything over your choice).
- [ ] **Modes and Routines.**
  With a Samsung routine that turns a mode on/off at a time (for example Bedtime at 22:00), dock across that time.
  Pass: the routine is not broken, and after undocking the phone is in the state the routine left it, not an old one. Also
  note whether a mode named "AuraDock" appears in Modes while docked (newer Android) and disappears after.
- [ ] **Force-stop while docked.**
  Dock (DND on), then Settings > Apps > AuraDock > Force stop. Pass: DND is still on right after (nothing can restore it
  yet); open AuraDock: DND is off again within a second.
- [ ] **Reboot while docked.**
  Dock via the screensaver, restart the phone. Pass: after the phone is up (without opening AuraDock) DND is off.
- [ ] **"Focus while docked" switch.**
  Turn it off in Focus settings: docking leaves DND alone; turn it off while docked: DND is restored at once.
- [ ] **Ringer mode is untouched.**
  Phone on vibrate or silent before docking: Pass: same after undocking.
- [ ] **Task reminders while docked.**
  A task reminder due while docked is silent (Do Not Disturb blocks it); it appears when you undock. This is expected;
  record whether it is acceptable.
- [ ] **Quick re-dock does not flicker.**
  Dock, undock, and dock again within 3 seconds. Pass: DND stays on throughout (the restore waits 3 seconds).

## Notification apps and listener (Focus settings, step 10a)
- [ ] The card is called "Show on dock", with the line "Their notifications appear on your dock. Android keeps them silent during Focus;
  calls from your Favourites still ring." Tap "Choose apps" for the list below.
- [ ] Focus page lists launchable apps with icons and names (Samsung apps, Secure Folder/duplicates appear once each, no AuraDock itself).
- [ ] Pick 3 apps: the 4th and later rows grey out; un-pick one and the others become tappable again. Choice survives closing and reopening the app.
- [ ] "Allow notification access" opens the Samsung page; after allowing, returning to AuraDock hides the amber note.
- [ ] Listener survives Samsung battery management: leave the phone idle and docked for an hour, then post a notification from a picked app; it still arrives in the cache. If not, check Settings > Battery > Background usage limits and set AuraDock to "Never sleeping".
- [ ] After a reboot, or after toggling notification access off and on, the listener reconnects without opening the app.
- [ ] Swiping a notification away in the shade removes it from AuraDock too.

## Dock notification strip (step 10b)
- [ ] With 1 to 3 apps picked, the latest notification from each shows as a small grey line at the bottom of Classic, Focus, Minimal and Productivity, in both the screensaver and "Dock now".
- [ ] Default shows only "App · sender"; message text appears only after turning on "Show message text on dock", and disappears again when turned off.
- [ ] The strip is clearly secondary to the clock: readable from about 1 m on the stand in a lit room, not glaring in a dark bedroom (Minimal is dimmer still).
- [ ] The strip vanishes when nothing is left: dismiss the notification on the phone (or in another room) and check the dock within a few seconds; the clock moves back to centre.
- [ ] Long names and messages cut off with "…" on one line and never run under the punch-hole or rounded corners in either landscape direction.
- [ ] Strip keeps drifting with the clock (no fixed bright pixels); check for burn-in after a night of docking.
- [ ] Privacy: with the toggle off, nothing of a message body is visible from across the room; Samsung "Hide content on lock screen" is not what controls this, AuraDock's own toggle is.
- [ ] Still shows after the phone has been docked overnight with Samsung battery management on (listener not put to sleep).

## Dock from anywhere (optional background watcher, 0.1.2)
Setup: Focus settings > "Dock from anywhere" on, allow "Display over other apps". Set AuraDock to "Never sleeping".
Watch decisions with `adb logcat -s DockWatcher` (lines like `pill: Countdown(secondsLeft=4)`, `opening the dock`).
- [ ] **Turning it on.** The switch sends you to "Display over other apps"; after allowing it and coming back the card says
  "On." and the notification "AuraDock is ready to dock" appears (quiet, no sound). Off again: the notification goes.
- [ ] **Onboarding step.** After the screensaver step there is an optional "Dock from anywhere" step; Next skips it.
- [ ] **Charging, landscape, still.** Put the phone sideways on the charger in any app (try Chrome and the home screen).
  Pass: after about 3 s a black pill "Docking in 5…" slides up; after 5 s the dock opens, upright.
- [ ] **Tap the pill.** Docks at once. **Cancel** does not dock.
- [ ] **Not charging.** Same, unplugged: "Switch to dock?" appears, tap docks, it hides itself after about 6 s.
- [ ] **Quiet after Cancel.** After Cancel (or the offer timing out), leave the phone on the stand and read something for a
  few minutes. Pass: the pill does not come back. Pick the phone up and put it back, or turn it to portrait and back:
  the pill comes again.
- [ ] **Hand-held.** Hold the phone sideways in your hand (landscape, typing, scrolling) for a minute. Pass: no pill.
  If it appears, note how still you were (the stillness limit may need loosening).
- [ ] **A real stand that wobbles.** Tap the screen on the stand (scroll a page, type). Pass: tapping does not make it
  think the phone was picked up and re-show the pill after a Cancel. If it does, note it (the pickup limit needs raising).
- [ ] **Portrait and flat.** Upright on the stand, and lying flat on a desk: no pill, ever.
- [ ] **YouTube in landscape on the charger.** Play a video full screen, sideways, on the charger. Pass: no pill while it
  plays. Pause it: the pill may appear (that is expected). Also try a muted video and a Spotify track: record what happens
  (a muted video may still show the pill; Cancel then keeps it quiet).
- [ ] **Phone call.** Be on a call with the phone sideways and still. Pass: no pill.
- [ ] **Already docked.** With the dock or the screensaver showing, no pill. Close the dock with Exit dock in the menu while on the stand:
  no pill comes straight back.
- [ ] **Screen off.** Turn the screen off: logcat shows `not watching (screen off)`; on again: `watching`.
- [ ] **Reboot.** With the feature on, restart the phone and unlock. Pass: the notification returns without opening the app.
  (If it does not, note it: Samsung may block the start.)
- [ ] **Samsung background launch.** From another app, the dock opens when the countdown ends or the pill is tapped. If
  Samsung blocks it (the pill goes but nothing opens), note it.
- [ ] **Battery, one hour.** Fully charge, unplug, set the screen to stay on (or use the phone normally) for one hour with
  the feature ON; note the battery %. Repeat for an hour with it OFF (same use). Check Settings > Battery > AuraDock for its
  share. Pass: the difference is small (a point or two); record both numbers.
- [ ] **Turning it off** stops the service (notification gone) and the pill never appears again.

## Focus sessions (0.2.0)
Setup: install 0.2.0 over 0.1.4 (see "Upgrade" below). Give AuraDock Do Not Disturb access and notification access, and pick one app
in Focus settings. Watch the saved sessions with `adb logcat -s SessionTracker` (lines like `session saved: 130 s, 1 tasks, SessionCounts(held=4, through=0)`).
- [ ] **Upgrade.** Install 0.2.0 over 0.1.4 with tasks and a chosen template in place. Pass: it opens on the dashboard (not
  onboarding), the tasks and template are still there, nothing crashes.
- [ ] **Session line, readable at 1 m.** Dock on the stand, in a lit room and in a dark one. Pass: from about 1 m you can see the grey
  line under the clock and tell roughly how full it is; it is never louder than the clock; it is not coral. Check it on Bold, Classic,
  Focus, Productivity and Minimal (Minimal is dimmer by design). It must not touch the digits, the date or the strip in either landscape direction.
- [ ] **Session line moves.** After 30 minutes the line is about half full; after an hour it starts a new lap. It drifts with the clock
  (no fixed bright pixels): look for burn-in after a night of docking.
- [ ] **Under two minutes is ignored.** Dock for about a minute and undock. Pass: no card, and logcat says `ignored (under two minutes)`.
- [ ] **Summary appears on a real undock.** Dock for at least two minutes, then close the dock with Exit dock in the menu (try it after "Dock now",
  after the screensaver and after the Dock-from-anywhere pill). Pass: for "Dock now" and the pill the card shows on the dashboard straight away,
  for three seconds, tap closes it sooner, and it settles in softly. After the screensaver the card waits and shows when you next open the
  app (within ten minutes). It shows only once.
- [ ] **Handover does not split a session.** Let the screensaver start, then open the app while it is showing (or turn the phone). Pass: one
  session in logcat, not two.
- [ ] **Counts match real notifications.** With Do Not Disturb on (Focus while docked), send yourself messages from apps you did NOT pick,
  and from the app you did. Notifications from the picked app show on the dock but make no sound (Android keeps them silent under Do Not
  Disturb); that is expected. Pass: the dock caption reads "N held · M through", where N is the number of notifications from the other apps
  and M the number from the picked app (one per notification, not per message: five texts in one chat count once). A call or message from
  a starred contact counts as "through". The card at the end shows the same held number. Nothing is counted for ongoing notifications
  (music, downloads), AuraDock's own reminders, or when Do Not Disturb is off.
- [ ] **Held counts are numbers only.** From across the room the caption says nothing about who wrote or what was said.
- [ ] **Tasks done.** A task ticked before you docked is not counted: dock for two minutes after ticking one and the card says
  "0 tasks done". A task ticked while the app is open during a session counts: close the dock, tick a task within three seconds and
  dock again (the two docks merge into one session); the card at the end says "1 task done".
- [ ] **Weekly line.** After a few sessions the dashboard says "N h M m focused this week" with seven bars, today on the right in cream. With no
  sessions in seven days it says "Dock your phone to start a focus session." The total matches the sessions you actually did.
- [ ] **Midnight.** Dock across midnight: the time is split between the two bars.
- [ ] **Battery.** One night docked with 0.2.0 (the line updates once a minute): note the battery use from Settings > Battery > AuraDock;
  it should match 0.1.4.

## Founder focus, batch B (0.2.1)
Setup: install 0.2.1 over 0.2.0 (see "Upgrade" below the 0.2.0 list). Allow calendar access. The checks that need a time of day (after 4 am,
after 6 pm) can be done on the day, or by changing the phone's clock.
- [ ] **Upgrade keeps data.** Install 0.2.1 over 0.2.0 with sessions and tasks in place. Pass: dashboard opens (not onboarding), the weekly
  line and the tasks are as before, nothing crashes.
- [ ] **A killed app keeps its session.** Dock for three minutes, then force-stop AuraDock (Settings > Apps > Force stop) while docked, and open
  the app. Pass: the weekly line gains about three minutes (at most a minute short). A force-stop inside the first two minutes saves nothing.
- [ ] **Morning question.** First dock after 4 am: "What's the one thing today?" with the field, Save and Skip, on the black screen. Pass: the
  keyboard does not hide Save; Save shows the clock with the thing as a quiet line with a circle under it; Skip shows the plain clock and it is not
  asked again that day; docking again the same morning does not ask again. The screensaver never asks (it cannot take touch), and the next in-app
  dock does.
- [ ] **Intention line on every template.** Bold, Classic, Focus, Productivity, Minimal. Pass: one quiet line under the clock, never touching the
  digits, the date or the notification strip (try with a notification showing), readable at about 1 m, dimmer on Minimal.
- [ ] **Ticking it.** Tap the circle on the dock: the line strikes through from left to right, goes grey and stays. Tap again to undo. The same
  intention is the first row of the dashboard's Today card and ticking either one updates both. It is never sent anywhere.
- [ ] **Next meeting.** Make a calendar event ten minutes ahead. Pass: from ten minutes before, the dock shows its title and "in N min" in coral,
  above the intention; from "in 2 min" the whole line slowly fades in and out (no movement, no sound); it disappears at the start time. An
  all-day event, a declined event and a cancelled event never show.
- [ ] **Evening shutdown.** Dock for at least two minutes after 6 pm and close it with Exit dock in the menu. Pass: the usual card for three seconds,
  then "Tomorrow's top task?" (tap the card to move on sooner). Save with a time and without: the task is not in today's list, it is in
  tomorrow's at that time (a reminder fires then), and tomorrow morning's question starts with that text. Skip leaves nothing. A second evening
  session the same evening shows only the normal card. A session before 6 pm gets no second step.
- [ ] **Pick up.** With an unfinished intention (or a task you made or edited today), dock again after an earlier dock. Pass: "Pick up: <task>" is the
  first line for 30 seconds and then goes by itself; a screensaver handing over to the app does not bring it back; it never shows for a finished
  task, nor on the dock that asks the morning question.
- [ ] **Stacking.** Meeting soon, intention open and a re-dock all at once: Pick up, then the meeting, then the intention, with the clock still
  readable on Bold.
- [ ] **People whose calls ring through (add).** Focus settings, "People whose calls ring through", tap "Add a person". Pass: the Contacts
  permission is asked only now (not at install or first launch); Allow opens the contact picker; the person you choose appears as a chip and the
  count says "1 of 5". Add up to five; at five "Remove someone to add another" shows. The cross on a chip removes the person. Denying the
  permission just leaves the list as it was.
- [ ] **Ring-through (use a second phone to call).** Turn on "Let their calls ring through" and allow changing contacts. Dock, with Do Not Disturb
  access allowed. Pass: a call from the VIP rings on the A55 (and one from a number that is not a VIP or a Favourite stays silent); the VIP appears
  under Favourites in the Contacts app only while docked. After undocking (wait about 4 seconds) they are not a Favourite any more.
- [ ] **A real Favourite stays one.** Mark one VIP as a Favourite in Contacts first. Dock and undock. Pass: they are still a Favourite afterwards.
- [ ] **A killed app puts people back.** Dock, then force-stop AuraDock. The VIP is still a Favourite (expected). Open AuraDock. Pass: they are
  not a Favourite any more. If "Still on loan" is shown on the Focus page, "Put back" clears it at once.
- [ ] **Their messages stay silent and count as through.** Dock for three minutes. A WhatsApp or SMS message from a VIP, and one from someone
  else, arrive. Pass: neither makes a sound (only calls ring through); the undock card counts the VIP's as through and the other as held. (A message is matched by the contact link the app attaches, or by
  the sender's name matching exactly; if a messaging app does neither, the name in its title may differ from your Contacts name.)
- [ ] **Google contacts sync.** With a Google account, add a VIP, dock and undock, then look at contacts.google.com. Pass: the VIP is not left
  as a Favourite there. Note anything odd: the Favourite mark syncs, so it can show there briefly while docked.

## Batch C (0.2.2): first run, trust and focus

Use a fresh install of 0.2.2 for the first-run checks (Settings > Apps > AuraDock > Storage > Clear data, or uninstall and install), and a second
phone to call from where noted.

- [ ] **Upgrade keeps data.** Install 0.2.2 over 0.2.1 with sessions, tasks and a VIP in place. Pass: the dashboard opens (not onboarding), the weekly
  line, tasks and VIPs are as before, nothing crashes. (Database 6 to 7 only adds the event log.)
- [ ] **VIP confirmation, once.** Focus settings, switch on "Let their calls ring through" for the first time. Pass: a sheet says AuraDock marks these
  people as Favourites in Contacts so their calls ring, that Favourites can sync to other devices, and that everything is put back when you undock;
  "Turn on" (cream) goes on to the contacts permission if needed, "Cancel" leaves the switch off and shows the sheet again next time. After "Turn on"
  the sheet never shows again, also after switching off and on.
- [ ] **Dock first, timed.** On a fresh install, start a stopwatch as you open the app. Pass: Welcome, then "Get started": the Bold dock fills the screen
  in landscape within 30 seconds of opening (it should be about 10) with "This is AuraDock" at the top left, and moves to "Pick your dock" by itself after
  about 5 seconds (or on a touch). Then the template, the screensaver test and "Start it from anywhere" (both skippable), then the dashboard. No
  permission is asked before the dashboard.
- [ ] **Permissions asked when used.** Each permission card shows as a sheet, once, the first time its feature is used: Allow on the Calendar card
  (calendar), "Allow location for weather" (location), the first app you pick or Allow in Focus (notification access), the first "Dock now" with Focus on
  (Do Not Disturb), the first task with a time (notifications, then alarms), "Add a person" (contacts). Pass: each sheet has the card, "Nothing leaves this
  phone." and Skip/Allow; Skip closes it and it does not come back by itself; tapping an Allow later shows it again. Setup lists all seven and its Allow
  goes straight to Android.
- [ ] **Screensaver test (the real one).** Setup, "Screensaver test" (or the walkthrough step). Choose AuraDock as screensaver, set a screen timeout of a
  minute or two (steps 1 and 2 tick by themselves when you come back), then charge the phone sideways on the stand and wait. Pass: it starts by itself;
  opening the app afterwards shows "✓ AuraDock appeared on its own" on the dashboard (and the Setup row says so); "Done" puts the note away.
- [ ] **Screensaver hint.** On a phone where it has not appeared a day after install, the dashboard shows "The screensaver hasn't started yet." with
  "Try again", which opens the test and hides the hint for a day.
- [ ] **Trust caption.** Every permission card (the sheets, Setup) says "Nothing leaves this phone." (Location says "Only a rounded position goes to the weather service.")
- [ ] **Hidden debug page.** Setup, scroll to the bottom, tap the version label seven times. Pass: "Debug" shows "Activated within 24 h" (Yes once the screensaver was
  set and the first dock happened within a day of install) and "Docked on 5+ of the last 7 days" with the day count, and the event counts. Nothing on it
  names a task, a person or a message.
- [ ] **Empty-day dashboard.** With no tasks, no events and the calendar allowed, the dashboard looks like the handoff frame (see
  `docs/design/handoff/compare/Dashboard-Empty.png`): the greeting, then Today, Calendar, the dock card with only the preview and Dock now, and the one-line
  Templates and Focus tiles. Add a task: the fuller layout returns, and its Focus tile reads "On while docked" (or "Off").
- [ ] **Motion.** Tick a task: a light tick under the finger, the strike and fade where the row is, and after a moment the row glides down below the others.
  Watch the dock clock over a minute change: the new time fades in as the old one fades out.


## World and Split (0.3.0)

Install `AuraDock-0.3.0.apk` over 0.2.3 (data stays). These need the real phone: the emulator cannot judge feel, a real stand or a real music app.

- [ ] **Swipes on a stand.** Template Split. On the stand, swipe up and down on the left half, then on the right. Pass: only the half you touch changes; the old
  widget slides up and fades, the new one comes in from below and sharpens, and the dots at the screen edge show where you are and fade after about 1.4 s. A
  swipe starting on the left must never move the right. A swipe never opens the menu.
- [ ] **Edit widgets.** Long-press a half and choose Edit widgets: that half's edit list opens over it, the other half dims. Drag a row by its handle to reorder; the minus badge removes
  one (never the last); "Add widget" opens the sheet (Time, Date, Info, App); Done saves. A widget already on the other side is not offered. Close the app and
  reopen: the stacks are as you left them.
- [ ] **Time is always there.** Put Month on the left and Tasks on the right and show them: a small time appears at the top. Swap one for the Dial: it goes.
- [ ] **Now playing with Spotify.** Allow notification access. Play a track in Spotify, dock: swap to Now playing in a stack. Pass: cover, title, artist, the
  Spotify icon (the app's own, not a drawn one), progress moving, play/pause works, dragging the card left skips to the next track, right to the previous. Pause
  and then stop playback: the widget leaves the stack (nothing plays).
- [ ] **Now playing with YouTube Music.** The same with YouTube Music; the icon must change to YouTube Music's.
- [ ] **Calendar follows the phone.** Set the phone's first day of the week to Sunday, then Monday (Settings, region): the Month widget's columns follow.
- [ ] **World map at 1 m.** World template on the stand, you one metre away: can you read the home city and time, and tell day from night by the lit dots? Do the
  extra-city labels (up to two, picked in Templates, World) stay readable and apart? Home dot appears only with location allowed.
- [ ] **Battery overnight: World and the Dial's second hand.** Dock overnight (about 8 hours, charging off the stand is not a test: unplug, or note the drain
  while charging is on a slow charger) once with World and once with Split showing the Dial, and compare with Bold. By day the Dial ticks once a second; at
  night (sun below the horizon at home) it drops its second hand and redraws once a minute. World recalculates every 5 minutes. Pass: no more than a few
  percent more than Bold, and no warm phone.
- [ ] **Readability of the Split night tones.** At night the greys step down (white to mid grey); the Dial and Month should still be readable from the bed.


## Battery checks (0.3.1)

Three one-hour runs on the real A55, each from the same start: screen brightness the same, Wi-Fi on, phone on the stand, **not charging**
(a charger hides the drain; unplug USB and use a wireless adb session, or run the commands afterwards from a cable and read the numbers from the run window).
Do them in this order, with the phone resting back to about the same battery level in between.

Start of every run (replace `<serial>` with the A55's serial from `adb devices`; never run these against the emulator for a battery result):

```bash
adb -s <serial> shell dumpsys batterystats --enable full-wake-history
adb -s <serial> shell dumpsys batterystats --reset
adb -s <serial> shell dumpsys battery | grep -E "level|status"
```

Then set the scenario, leave the phone alone for exactly one hour, and finish with:

```bash
adb -s <serial> shell dumpsys battery | grep -E "level|status"
adb -s <serial> shell dumpsys batterystats --charged com.auradock > battery-<scenario>.txt
adb -s <serial> shell dumpsys batterystats --charged | grep -A12 "Estimated power use"
adb -s <serial> shell dumpsys power | grep -E "Wake Locks|SCREEN_(BRIGHT|DIM)"
```

In `battery-<scenario>.txt` read: `Uid u0aNNN:` (its `Computed drain`, mAh), `Foreground activities`, `Foreground services`, `Wake lock`, and CPU
(`Total cpu time`). In the system table, AuraDock's mAh is the number to compare. The `adb shell dumpsys batterystats --reset` line makes each file cover one run only.

- [ ] **Dock from anywhere on (idle).** Settings: Dock from anywhere on, phone charging off the stand and unplugged, screen off or the phone in a pocket-like rest.
  Scenario name `watcher`. Pass: under 1% in the hour, and `Foreground services` for `DockWatcherService` shows no CPU spin or wake locks beyond short bursts.
- [ ] **World template docked.** Template World, docked on the stand, screen on at the usual brightness. Scenario name `world`. World recalculates every 5 minutes.
  Pass: AuraDock's share is small next to the screen; no more than a few tenths of a percent over the Bold run below.
- [ ] **Dial with a second hand.** Template Split with the Dial, daytime so the second hand is ticking once a second (it drops at night). Scenario name `dial`.
  Pass: no more than a couple of percent more than World; no warm phone.
- [ ] **Compare.** Put the three `Computed drain` numbers side by side in this file's table below and note the date.

| Date | Phone | watcher mAh | world mAh | dial mAh | Notes |
|---|---|---|---|---|---|
|  |  |  |  |  |  |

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

## 0.3.6 StandBy redesign

Install `AuraDock-0.3.6.apk` over 0.3.5 (data stays). Run this on the stand unless an item says otherwise.

- [ ] **Opens on the last page and face.** Use Clocks and Bold, then leave the dock and come back. Pass: it opens on Clocks showing Bold.
  After the update from 0.3.5 with a saved Split, it opens on Widgets.
- [ ] **Swipe between pages.** Swipe left and right on the dock. Pass: the page follows your finger; the page that leaves shrinks, gets rounded
  corners and dims, and the arriving page brightens as it lands. No bounce at the end.
- [ ] **Swipe faces up and down.** On Clocks, swipe up and down through the faces in gallery order. Pass: each face follows the finger, the next
  face arrives dimmed and brightens at rest. At Bold, swiping down does nothing (no wrap); at the last face, swiping up does nothing.
- [ ] **World is absent when its flag is off.** With `world_template` off in PostHog, World is not reached by swiping. With it on, it comes after
  Productivity. Note which you saw.
- [ ] **Fast short flick and slow short drag.** A short, fast flick (a little more than a fingertip's width) changes the page or face. A slow drag
  of the same short length springs back to where it started. Count out of five tries each.
- [ ] **Vertical drags on Widgets.** On Widgets (Split), swipe up and down on each half. Pass: the stacks change as before, and the dock does not
  switch faces.
- [ ] **Long press opens edit mode.** Press and hold on the dock for about half a second. Pass: the face shrinks into a rounded card on a raised grey
  ground, the template name sits above it, and the actions appear below. No bottom menu sheet.
- [ ] **Edit mode contents.** On Bold, the colour dots show. Tap another dot: the digits change colour at once and edit mode stays open. On Widgets,
  "Edit widgets" is there; on Clocks it is not. Undo focus shows only while Focus is on, and only once per dock (after it is used, it is gone).
  Exit dock is always first and Done is last.
- [ ] **Edit mode closes.** Check each: Done closes it; Back closes it (and does not leave the dock); a tap outside the card closes it; leave it
  untouched for 5 seconds and it closes by itself. Each close returns the face to full size.
- [ ] **Minute roll on Bold.** Watch a minute change. Pass: only the digits that change move: the old digit goes up off the top of the screen and the
  new one rises from the bottom, in about a third of a second. Nothing fades, blurs or scales, and the colon and unchanged digits stay still.
- [ ] **Roll across the hour digits.** Wait for 9:59 to 10:00 (or 12:59 to 1:00). Pass: every changed digit rolls together, the leading digit
  appears, and nothing crossfades.
- [ ] **Other faces roll in their line.** On Minimal, Productivity, Focus, World and Split's digital clock, the minute digits roll inside their own
  line and nothing else moves. Split's small corner time still snaps (no roll).
- [ ] **Burn-in drift still present.** Leave the dock 10 minutes, then check the clock sits a few dp off its first position (slow drift), with pages
  and faces still moving inside the drifting frame.
- [ ] **Screensaver: page swipe, long press, Exit dock, Back.** Let the screensaver start by itself. Swipe left and right, then long press to open
  edit mode. Pass: pages swipe, edit mode opens, Back closes edit mode only, Exit dock ends the screensaver.
- [ ] **Screensaver: face swipes.** In the screensaver, swipe up and down on Clocks. Note whether faces change, or whether SystemUI takes the
  vertical swipe (up wakes the phone, down opens the shade). Either result is expected on Android 16; write down which one happened and whether
  the phone woke or the shade opened.
- [ ] **Rotation in the screensaver.** Turn the phone to each landscape (both directions) and repeat the face swipe. Pass: swiping up on the screen
  moves to the next face in both landscapes; swiping left and right still turns pages.
- [ ] **Dock text colour.** By day, the main line, the second line and labels read as warm near-white (not grey). At night, on Split and World
  (the docks that switch to the night tones), the text is a step dimmer and still readable from the chair.
- [ ] **"held · through" caption.** On Focus with a session running, the "held · through" caption is readable from the chair at arm's length.
- [ ] **Spring feel.** Page swipes and face swipes should settle without bounce and at a natural pace. If the settle feels too fast or too slow,
  note which, and the test phone. The value is `PageStiffness` in `ui/theme/Motion.kt`: it is tunable between 300 and 500. Do not change it
  on the phone; report it.
- [ ] **Smoothness.** No stutter or dropped frames on the face swipe, the page swipe, the minute roll, and opening edit mode. Note any stutter with
  the time it happened; if the dock is smooth on the stand, mark the item as passed.

## Build 5: smart widgets
- [ ] **Smart Rotate.** In Split's edit panel turn on "Smart Rotate" for a stack that holds Weather. Before 10:00 the stack moves to Weather by itself with
  the swipe's card motion, a little slower. Pass: no bounce, and "SMART" shows above the stack's dots while the dots show. Swipe the stack by hand: it
  stays where you put it for 30 minutes.
- [ ] **Launch confirm.** Tap Up next, then Now playing (with music playing). Pass: a small pill with the app's icon and "Open" appears over the
  widget and fades after 3 seconds; tapping it opens the calendar app / the music app and leaves the dock. Weather opens nothing. Repeat in the
  screensaver: note whether the app opens from the screensaver (Android may refuse to start an activity from a dream).
- [ ] **Other apps' widgets (app dock).** Add widget, Apps: the list shows installed widgets. Add one that needs a settings screen and one that does
  not; the system may ask first to allow it. Pass: the widget draws inside a rounded black card, updates, and removing it from the stack frees it.
  Note any widget that blocks the vertical swipe (a scrolling widget may take the touch).
- [ ] **Other apps' widgets (screensaver).** With a stack that holds one, the screensaver shows "Open AuraDock to see this widget"; Add widget there
  does not list Apps for adding. The app dock shows the widget normally.

## StandBy release: Builds 1–4, 6, 7, 8

Install the release APK over 0.3.6 (data stays). On the stand unless an item says otherwise.

**Build 1 and 2: edit mode and faces**
- [ ] **Edit mode look.** Long press: Cancel top left and Done top right as grey pills, the mic left of Done, the face name in small caps over the
  card, 11 colour dots with a ring on the chosen one, then Exit dock and Timer as text. Pass: Cancel puts the old colour back, Done keeps the new one.
- [ ] **Each face keeps its colour.** Pick Red on Bold and Cyan on Digital. Swipe between them. Pass: each keeps its own colour after leaving and
  coming back.
- [ ] **Bold digits.** Pass: Bold's digits are round (Fredoka), and the next alarm shows as a small float when one is set within 12 hours.
- [ ] **Digital, Analog, Solar.** Digital shows tall thin digits with the next alarm beside them. Analog's second hand ticks once a second. Solar's
  sky matches the time of day (dawn, day, dusk, night). Pass: all readable from the chair.

**Build 3: photos**
- [ ] **Choose photos.** Settings, Photos: pick 5 photos into an album. Pass: the Photos page (between Widgets and Clocks) shows them, cross-fading
  slowly. Swipe up or down changes album.
- [ ] **Photo places.** Turn on "Show photo places" and use a photo taken outdoors. Pass: a place name shows; with it off, nothing shows and no
  lookup happens (airplane mode makes no difference with it off).
- [ ] **Photo widget.** Add Photos to a Split stack. Pass: it shows the album in the rounded card.

**Build 4: live activities**
- [ ] **Timer.** Edit mode, Timer, 5 min. Pass: full-screen countdown in Fredoka with a yellow bar shrinking from the right, pause and cancel work, and
  at zero the phone alerts. Start one from the dashboard's Timer row too.
- [ ] **Now playing.** Play music while docked. Pass: with "Open Now playing when music starts" on, the full-screen player shows with working
  controls; off, only the widget changes.
- [ ] **Focus full screen.** Start a focus session. Pass: the focus view shows elapsed time and the held count.

**Build 6: notifications and calls**
- [ ] **Arrival.** Send a WhatsApp or SMS from another phone to a picked app. Pass: the sender's photo pops up in the centre with the app's badge,
  the name under it, the rest dimmed; after about 4 seconds it shrinks into the strip at the bottom.
- [ ] **Privacy.** With "Show message text" off, tapping the pop-up shows no message text. With it on, a tap opens the details with the text and an
  Open pill.
- [ ] **Held stays quiet.** In a Focus session, a message from an app that is not let through does not pop up; the "held" count goes up.
- [ ] **Several at once.** Send three messages within 5 seconds. Pass: the newest replaces the one showing; nothing stacks up or flickers.
- [ ] **Incoming call.** Call the A55 while docked. Pass: a full-screen warm gradient with the caller's photo on the left, "Calling mobile…" and the
  name large; Answer (green) answers on speaker, Decline (red) declines. Swipe up shrinks it to a pill at the top. Repeat in the screensaver.
- [ ] **Call from a starred contact during Focus.** Pass: it rings and the call screen shows. A non-starred caller during Focus: no call screen.

**Build 7: night and chargers**
- [ ] **Red night mode (Auto).** Turn the lights off. Pass: within about 10 seconds the dock fades to deep red over 2 seconds, Photos hides and
  Clocks shows, the screen goes to its lowest brightness. Lights on: it fades back after about 10 seconds. Note how red the dimmest text looks.
- [ ] **Always and Off.** Focus settings, Night mode: Always keeps it red in daylight; Off never turns red.
- [ ] **Per-charger memory.** On a wired charger pick Clocks and Analog; on a wireless charger pick Widgets. Pass: each charger reopens its own.

**Build 8: voice**
- [ ] **Mic.** Edit mode, mic. Pass: the phone's assistant (Google or Gemini) opens over the dock and the orb shows at the bottom while it listens.
  In the screensaver, the assistant opens and the screensaver ends. Note what opened.

## 0.4.2: timer and aura

- [ ] **Timer survives.** Start a 1-minute timer from the dashboard, swipe AuraDock away from recents, and wait. Pass: the ongoing
  notification keeps counting down, and at zero "Timer done" rings.
- [ ] **Notification controls.** While the timer runs, tap Pause, then Resume, then start another timer and tap Cancel on its notification.
  Pass: Pause stops the countdown, Resume continues from the same time, and Cancel removes the notification.
- [ ] **Exact alarms off.** Turn off "Alarms and reminders" for AuraDock in Settings. Open the timer sheet. Pass: it shows "May ring a little late".
- [ ] **Dock entry aura.** Put the phone on its charger or stand in a lit room. Pass: a glow rises from the bottom edge (where the charging
  port is), then the clock is fully readable at about 1.5 s. Smooth, no stutter.
- [ ] **Dock entry skipped.** Leave the dock and return within 5 minutes, and switch pages. Pass: no aura.
- [ ] **Dark room.** Dock in a dark room. Pass: no aura at all, and later the red night mode.
- [ ] **Remove animations.** Settings, Accessibility, turn on Remove animations. Start a focus session and dock the phone. Pass: no glow
  anywhere; the Focus start shows only "Focus on · 50 min" briefly.
- [ ] **Start focus.** Dashboard, Focus, 50 min. Pass: the screen blurs and dims, the glow swirls with "Turning on Focus", blooms, and
  collapses to "Focus on · 50 min"; Do Not Disturb is on. The Focus row reads "Focus on · 50 min left". Then open the sheet and tap
  End focus. Pass: Do Not Disturb goes back to what it was before.
- [ ] **Focus ends by itself.** Start a 25 min focus session, close the app, and wait for it to end. Pass: Do Not Disturb goes off at the end.
- [ ] **Photo import.** Pick 30 or more photos. Pass: if the import takes over about 0.6 s, "Bringing in your photos" shows with the glow,
  then the result. A small import shows nothing.
- [ ] **Frame rate.** Check every item above for stutter. Note the phone and any stutter, with the time.
- [ ] **Swirl looks smooth.** On the A55 (AGSL, Android 13+) the swirl looks like slow liquid light, not banded. Pass: no visible bands or rings.
