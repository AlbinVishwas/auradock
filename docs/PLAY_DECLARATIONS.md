# Play declarations: permissions audit

For Google Play closed testing. Version 0.4.0 (17), targetSdk 36, minSdk 26. Rechecked against the code on 5 December 2026.

**Permission count: 14.** This is the number of `<uses-permission>` entries in the merged release manifest
(`app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`, version 0.4.0, code 17, built with `./gradlew :app:processReleaseMainManifest`).
Every one has a row in the table below. Thirteen are in `app/src/main/AndroidManifest.xml`. The fourteenth,
`com.auradock.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, is added by AndroidX Core.

Libraries (SplashScreen, Sentry, PostHog, Room, Hilt, Compose, and the AppWidget host in the framework) add no other permissions. The merged manifest has no `WAKE_LOCK`, no
`ACCESS_FINE_LOCATION`, no `USE_EXACT_ALARM`, no `QUERY_ALL_PACKAGES`, no `FOREGROUND_SERVICE_*` type other than
`SPECIAL_USE`, and no `RECORD_AUDIO`.

"Declaration form" means a form in Play Console (App content, or the release page) beyond the Data safety form and the
privacy policy. I have not browsed Play's policies. Where I am not sure, the cell says "to check in Console".

## Changes for 0.4.x

Builds 2 to 8 added no permission. The merged release manifest has the same 14 `<uses-permission>` entries as 0.3.5, and the
same components (no new service, receiver or provider). What changed is how the app uses what it already has, plus five new
`<queries>` entries. Each item was checked in the code.

| Build / feature | Permission or access | Finding |
|---|---|---|
| Photos (`MainActivity.kt`, `dock/photos/`) | None | The system photo picker (`PickMultipleVisualMedia`, images only) copies the picked photos into the app's own files. No `READ_MEDIA_IMAGES`, `READ_MEDIA_VISUAL_USER_SELECTED`, `READ_EXTERNAL_STORAGE` or `ACCESS_MEDIA_LOCATION` in the manifest, and none in the code. |
| Photo places (`dock/photos/PhotosPage.kt`, `lookUpPlace`) | None (the OS does the lookup) | Only with "Show photo places" on (off by default). The photo's saved position goes to Android's `Geocoder`. See "Geocoder for photo places". |
| Incoming calls (`service/NotificationReading.kt`, `dock/notify/`, `dock/DockData.kt`) | Notification listener (existing) | Reads the phone app's call notification. Answer and Decline send the phone app's own notification `PendingIntent`s. No call permission. See "Incoming calls". |
| Notification arrival pop-up (`dock/notify/ArrivalLayer.kt`) | Notification listener (existing) | Same access as before. Name, app and the sender photo are held in memory for the pop-up. |
| Other apps' widgets (`dock/split/AppWidget*`) | None declared. `<queries>` entry | See "Other apps' widgets and package visibility". |
| Red night mode (`dock/night/LightSensorSource.kt`) | None | Ambient light sensor. See "Light sensor". |
| Voice (`dock/menu/VoiceAssist.kt`) | None. `<queries>` entries | Opens the phone's assistant. No `RECORD_AUDIO`. See "Assistant hand-off". |
| Timer (`dock/live/`) | None | Since 0.4.2 the end is an alarm on the same path as task reminders (exact when allowed, otherwise inexact). Not a foreground service. See "Timer alarm". |
| Focus sessions started from the dashboard (`focus/FocusSession.kt`) | None | Do Not Disturb for 25, 50 or 90 minutes. The end is an alarm on the same path as task reminders. Uses the existing Do Not Disturb access. |
| Next alarm on the Digital face (`dock/NextAlarm.kt`) | None | Reads the clock app's next alarm with `AlarmManager.getNextAlarmClock()`. No permission needed. Read only. |

Surprises, in order of how much a reviewer might care:

1. **Photo places send the saved position to the OS Geocoder without rounding.** Weather rounds to 2 decimals first; photo places
   do not (`lookUpPlace` passes the EXIF latitude and longitude as read; only the in-memory cache key is rounded). It is an OS call,
   not an AuraDock request, and the switch is off by default. To check in Console whether this needs a Data safety answer.
2. **Call answer and decline start another app's activity from the dock** with `PendingIntent.send`, with the background-activity-start
   mode allowed on Android 14 and later. It needs no permission. The dock is on screen when it happens.
3. **The timer and timed focus sessions need no new permission.** Since 0.4.2 their ends are alarms on the same path as task reminders, so they use `SCHEDULE_EXACT_ALARM` when the user allowed it and the inexact fallback otherwise (see "Timer alarm").
4. **The overlay and foreground service rows are unchanged**, so their risk is unchanged: `SYSTEM_ALERT_WINDOW` is still the
   highest-risk item.
5. **No `QUERY_ALL_PACKAGES`, no `BIND_APPWIDGET`, no phone, microphone or media permissions.** Checked in the merged manifest and by grep.

The rest of this file is the 0.3.5 audit. Where a section below changed for 0.4.x, it says so.

## Permission table

| # | Permission | Why the app needs it | Which screen asks | Declaration form in Play Console |
|---|---|---|---|---|
| 1 | `INTERNET` | Weather request to Open-Meteo (rounded position), crash reports to Sentry, anonymous usage counts to PostHog, and feature flags. | None, granted at install. | No. Data safety must list what is sent (see "Data safety" below). |
| 2 | `ACCESS_NETWORK_STATE` | Lets the crash reporter see if the phone is online, so it keeps reports and sends them later. | None, granted at install. | No. |
| 3 | `ACCESS_COARSE_LOCATION` | Local weather and the city name. Approximate only. See "Location". | Location card (`SetupPermission.LOCATION`): shown on first use of weather, from the dashboard weather prompt and the Setup page. Runtime prompt. | No form expected for foreground-only coarse location. To check in Console. Data safety: approximate location is sent to Open-Meteo, so answer it there. |
| 4 | `READ_CALENDAR` | Shows today's events on the dashboard and some dock templates. Read only. Events never leave the phone. | Calendar card (`SetupPermission.CALENDAR`): onboarding, dashboard "enable calendar" prompt, Setup page. Runtime prompt. | No form expected. To check in Console. |
| 5 | `READ_CONTACTS` | Lets the user pick VIPs and lets the app look up whether a VIP is already a favourite. Names and numbers stay on the phone. | Contacts card (`SetupPermission.CONTACTS`): the VIP card in Focus settings, when the user adds a person. Runtime prompt, then the system contact picker. | No form expected. To check in Console. |
| 6 | `WRITE_CONTACTS` | Only when the user turns on "ring through". The app sets the favourite flag on VIPs while docked and puts it back afterwards. It changes nothing else (`focus/vip/VipContacts.kt`). | The "ring through" switch on the VIP card in Focus settings. Runtime prompt. | No form expected. To check in Console. Expect a reviewer question about why a write permission is needed; see "Contacts". |
| 7 | `POST_NOTIFICATIONS` | Task reminders (Android 13+). Also the foreground-service notification for Dock from anywhere. | Notifications card (`SetupPermission.POST_NOTIFICATIONS`): first time the user saves a task with a time. Runtime prompt. | No. |
| 8 | `ACCESS_NOTIFICATION_POLICY` | Turns Do Not Disturb on while docked and restores the previous state afterwards (`focus/DndController.kt`). Lets AuraDock appear in the system "Do Not Disturb access" list. | Do Not Disturb access card (`SetupPermission.DND_ACCESS`): first dock with Focus on, and the Focus settings "Do Not Disturb access" row. Opens the system settings page (`ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS`). | No form expected. To check in Console. |
| 9 | `SCHEDULE_EXACT_ALARM` | Task reminders at the exact minute. See "Exact alarms". | Alarms and reminders card (`SetupPermission.EXACT_ALARMS`): first timed task, after the notification prompt, and the Setup page. Opens the system "Alarms & reminders" page. | Possibly. To check in Console. |
| 10 | `RECEIVE_BOOT_COMPLETED` | `TaskBootReceiver` sets task alarms again after a restart or app update, restarts Dock from anywhere if it was on, and puts back any contact favourite flag still on loan. | None, granted at install. | No. |
| 11 | `FOREGROUND_SERVICE` | Base permission for `DockWatcherService`. | None, granted at install. | Covered by the foreground service declaration in row 12. To check in Console. |
| 12 | `FOREGROUND_SERVICE_SPECIAL_USE` | The foreground service type for `DockWatcherService`. See "specialUse foreground service". | None at install. The service only starts when the user switches on "Dock from anywhere" (Focus settings, onboarding) and has allowed "Display over other apps". | Yes, expected: the foreground service permissions declaration, with a description. To check in Console. |
| 13 | `SYSTEM_ALERT_WINDOW` | Draws the small "Docking in 5..." or "Switch to dock?" pill over other apps for Dock from anywhere. See "Display over other apps". | Overlay row under the "Dock from anywhere" switch (Focus settings and onboarding). Opens the system "Display over other apps" page (`ACTION_MANAGE_OVERLAY_PERMISSION`). | To check in Console. Play restricts this permission and may ask for a reason. |
| 14 | `com.auradock.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Added by AndroidX Core. A signature-level permission AuraDock defines for itself, so receivers registered in code are not exported. Other apps cannot hold it. | None. | No. Not a sensitive permission. |

The Notification listener service has no `<uses-permission>` line. It is declared as a service with
`BIND_NOTIFICATION_LISTENER_SERVICE` and the user turns it on in system settings. It has its own section below.

## specialUse foreground service

- Class: `com.auradock.watch.DockWatcherService` (`app/src/main/java/com/auradock/watch/DockWatcherService.kt`).
- Manifest: `android:foregroundServiceType="specialUse"`, `android:exported="false"`.
- Property in the manifest, `android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE`, current value:
  "Reads the accelerometer while the screen is on to notice the phone being set on a stand, then offers AuraDock's dock mode".
- Started by `DockWatcherController.sync()` only when "Dock from anywhere" is on (off by default) and "Display over other
  apps" is allowed. Also started again after a restart by `TaskBootReceiver`. A remote flag (`dock_from_anywhere`) can turn it off.
- On Android 14 and later the code calls `startForeground` with `FOREGROUND_SERVICE_TYPE_SPECIAL_USE`.
- The manifest comment says no standard type fits. The service reads the accelerometer, not the microphone, camera or
  location, and does not play media, so none of the standard types (for example `location`, `mediaPlayback`,
  `connectedDevice`, `health`) describe it.

### Draft description for Play Console

> Dock from anywhere is an optional feature, off by default. When the user switches it on, AuraDock watches the phone's
> motion sensor (the accelerometer) to notice when the phone has been set sideways and still on a stand. When that
> happens, it shows a small button over the current app that offers to open AuraDock's dock screen. The user can tap it
> to dock now, or cancel.
>
> It needs to be a foreground service because Android stops background apps from reading sensors, and the feature only
> works if the app is watching while another app is open. The service reads the sensor only while the screen is on. It
> stops when the screen turns off, when the user switches the feature off, or when the user takes away the "Display over
> other apps" permission. It stays quiet during calls and while audio or video is playing.
>
> The user sees a small, silent, ongoing notification titled "AuraDock is ready to dock" for as long as the service
> runs. Tapping it opens the app, and it says how to turn the feature off in Focus settings. Sensor readings are never
> stored or sent anywhere.

Points for the Console form, from the code:

- User-initiated: yes, the user turns it on with a switch and a permission.
- Visible: yes, a persistent notification (channel "Dock from anywhere", low importance).
- Stoppable by the user: yes, the Focus settings switch, and the notification text points to it.
- Data: none stored or sent (the service never calls the network).
- Which Console fields and what evidence Play wants (for example a video): to check in Console.

## Exact alarms

- The manifest declares **`SCHEDULE_EXACT_ALARM` only**. It does **not** declare `USE_EXACT_ALARM`. Checked in both the
  source manifest and the merged release manifest.
- So the restricted `USE_EXACT_ALARM` question (meant for alarm-clock and calendar apps) does not arise. Keep it that way.
- Why: task reminders at the exact minute (a user sets a time on a task and wants the reminder then), and, since 0.4.2, the end of a timer or a timed focus session.
- How it is requested: it is a user-granted special access on Android 12 and later. The Alarms and reminders card sends
  the user to the system page `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`. Below Android 12 it is always allowed.
- Fallback (`tasks/reminders/TaskAlarmScheduler.kt`, `AlarmPlan.kt`, `permissions/PermissionNavigation.kt`):
  1. `canScheduleExactAlarms()` is checked first.
  2. If allowed, the app uses `setExactAndAllowWhileIdle`.
  3. If not allowed, the app uses `setAndAllowWhileIdle`, an inexact alarm that can be a few minutes late. No permission needed.
  4. If the exact call throws `SecurityException` (permission withdrawn between the check and the call), the app falls back to
     the inexact alarm and reports a non-fatal `alarm.exact_refused`.
  5. When the user grants the permission, `TaskBootReceiver` gets `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` and sets the
     alarms again as exact.
- The app does not need exact alarms to work. A reminder without it is a few minutes late.
- The app is a task and dock app, not an alarm clock or calendar. For `SCHEDULE_EXACT_ALARM`, Play may ask whether exact timing
  is core to the app. What Play requires for apps that target API 33 and later: to check in Console.

## Notification listener service

- Class: `com.auradock.service.AuraNotificationListenerService`, protected by `BIND_NOTIFICATION_LISTENER_SERVICE`, exported
  as the system requires.
- Not a runtime permission. The user turns on "Notification access" for AuraDock in system settings
  (`ACTION_NOTIFICATION_LISTENER_SETTINGS`).
- Screen: Notification access card (`SetupPermission.NOTIFICATION_ACCESS`), asked the first time the dock strip is used, and the
  "Show on dock" section of Focus settings.
- Use: shows notifications from up to the apps the user picks on the dock screen. Message text is hidden unless the user turns it
  on. Nothing is stored or sent off the phone. The Now playing widget also uses this access to read the active media session
  (`dock/split/NowPlaying.kt`).
- The service receives every notification, then `NotificationRepository` filters them to the picked apps. Say this honestly in
  any form that asks.
- 0.4.x: the same access also drives the incoming-call screen and the notification arrival pop-up (see "Incoming calls"). Nothing
  new is stored or sent. Analytics get only `call_shown`, `call_answered`, `call_declined`, `notification_arrival_shown` and
  `notification_details_opened`, with no properties.
- Play form: none that I know of. This is a sensitive-data area, so Data safety and the privacy policy must match what the
  code does. To check in Console.

## Do Not Disturb (notification policy) access

- Permission `ACCESS_NOTIFICATION_POLICY` is a normal permission that only makes the app appear in the system "Do Not Disturb
  access" list. The user grants the actual access there.
- Use: when the dock opens with Focus on, the app saves the current interruption filter, sets "priority only"
  (`INTERRUPTION_FILTER_PRIORITY`), and restores the saved state when the dock closes or after a restart.
- Screen: Do Not Disturb access card (first dock with Focus on) and the Focus settings "Do Not Disturb access" row.
- Without it the dock still works. Only the silencing is skipped.
- Play form: none that I know of. To check in Console.

## Display over other apps (SYSTEM_ALERT_WINDOW)

- Use: only the pill for Dock from anywhere. It says "Docking in 5..." (charging) or "Switch to dock?" (not charging).
  It hides by itself after about 6 seconds or on cancel. Nothing else is drawn over other apps.
- Not asked at install. The user switches on "Dock from anywhere", then taps Allow, which opens the system page.
- `DockWatcherController.shouldRun()` also requires that the permission is allowed, so with the permission off the service
  does not run.
- Related: `DockWatcherService` opens `MainActivity` from the background to start the dock when the pill is tapped or the
  countdown ends (`launchDock()`). Android allows this because the app holds the overlay permission. Play reviewers may
  ask about it.
- `docs/V1_SPEC.md` names a plan B if Play rejects the overlay: a heads-up notification with a "Dock now" action. Not built.
- Play form: Play restricts this permission and may ask for a reason. To check in Console.

## Contacts (READ_CONTACTS, WRITE_CONTACTS)

- Both are runtime permissions, asked one at a time, only from the VIP card in Focus settings.
- `READ_CONTACTS`: asked when the user adds a person. The user then picks the contact in the system picker. The app stores the
  contact's lookup key and display name on the phone. It reads the contact to check if it is already a favourite.
- `WRITE_CONTACTS`: asked only when the user turns on "ring through". Android's Do Not Disturb cannot name single people,
  only favourites, so the app sets the favourite flag on VIPs who are not already favourites, while docked. It writes the
  person to an on-disk journal first, and sets the flag back when the dock closes, at app start, at boot, and from "Put back now".
  It changes only the favourite flag, never a name or number.
- Names and numbers are not sent anywhere. Sentry breadcrumbs carry counts only.
- Play form: none that I know of for contacts. Expect a reviewer question about the write permission. A reasonable answer:
  it is the only way to let chosen people through Do Not Disturb. To check in Console.
- Risk to note: if the app is killed while contacts are on loan, the flag stays set until the next app start or boot. The
  journal and "Put back now" cover this. This is a product risk, not a Play risk.

## Location (ACCESS_COARSE_LOCATION)

- Only `ACCESS_COARSE_LOCATION` is declared. `ACCESS_FINE_LOCATION` is not in the manifest, and there is no `ACCESS_BACKGROUND_LOCATION`.
- `LocationProvider` uses Android's `LocationManager` with the `fused`, `network` and `passive` providers. The GPS provider is
  left out on purpose, because it needs the fine permission. It prefers a last-known position under one hour old, and
  otherwise asks for one fix with an 8 second timeout.
- Precision actually used: coordinates are rounded to **2 decimals (about 1 km)** before they leave the phone
  (`roundedCoordinate()` in `weather/OpenMeteo.kt`). The same rounded values go to Android's city lookup (`weather/CityLookup.kt`).
  The only log line that prints a position also uses 2 decimals, and it is a local log, not sent anywhere.
- The comment in the manifest says "about a city block". The rounding is about 1 km, and the privacy policy says 1 km. Fix the
  manifest comment so it does not disagree.
- No background location. The weather refresh runs when the app or dock comes to the front, about every 30 minutes, with no
  background work.
- Play form: foreground coarse location should not need the background-location form. To check in Console.

## Incoming calls (0.4.x)

- No phone permission. The merged manifest has no `READ_PHONE_STATE`, `ANSWER_PHONE_CALLS`, `CALL_PHONE`, `READ_CALL_LOG`,
  `READ_PHONE_NUMBERS` or `MANAGE_OWN_CALLS`, and the code does not use `TelecomManager` or `TelephonyManager`. Checked by grep.
- How it works: the notification listener sees the phone app's incoming-call notification (`NotificationReading.incomingCall`). It
  reads the caller name, the subtitle, the caller's photo (the CallStyle person's icon, else the large icon) and the notification's
  `EXTRA_ANSWER_INTENT` and `EXTRA_DECLINE_INTENT`. Below Android 12, or when those are missing, it falls back to the notification's
  own action buttons, matched by title (`pickCallActions`).
- Answer and Decline: the app sends the **phone app's own `PendingIntent`** (`DockData.sendPendingIntent`). AuraDock never answers or
  ends a call itself and never touches the telephony stack. On Android 14 and later it sets the background-activity-start mode on
  the send, because the dock is on screen.
- Everything is held in memory while the call rings. Nothing is stored or sent. Sentry gets codes only.
- Play form: none that I know of. This is not the Call Log or SMS permission group. The call screen depends on notification access,
  so what is said under "Notification listener service" applies. To check in Console.

## Other apps' widgets and package visibility (0.4.x)

- No `BIND_APPWIDGET` in the manifest. The app uses `AppWidgetManager.bindAppWidgetIdIfAllowed`. When the system says no, it starts the
  system's own consent dialog (`ACTION_APPWIDGET_BIND`) and the user decides (`AppWidgetFlow.kt`). A widget's own settings screen
  opens through `AppWidgetHost.startAppWidgetConfigureActivityForResult`.
- The app holds one `AppWidgetHost` (`AppWidgetController`). It lists `installedProviders` for the Add widget sheet and draws each
  widget through `AppWidgetHostView`. It never reads what a widget shows. It stores the host id and the provider name.
- The `<queries>` block in the manifest, current entries:
  1. `MAIN` + `LAUNCHER` (the app list for the Show on dock picker).
  2. `ASSIST`, `VOICE_COMMAND`, `WEB_SEARCH` (the assistant hand-off).
  3. `APPWIDGET_UPDATE` (other apps' widgets).
  4. `MAIN` + `APP_CALENDAR` (the calendar app a tap on Up next opens).
- **`QUERY_ALL_PACKAGES` is not declared.** Keep it that way. `AppCatalog.kt` says the same in a comment.
- The lists of apps and widgets are used on the phone only and are not sent. Analytics get only the widget code `app_widget`.
- Play form: none for `<queries>`. Play's "installed apps" data type is about collection, and nothing here leaves the phone.
  Whether the launcher-category query needs a justification: to check in Console.

## Light sensor (0.4.x)

- Red night mode reads `Sensor.TYPE_LIGHT` (`dock/night/LightSensorSource.kt`) at `SENSOR_DELAY_NORMAL`. The light sensor needs no
  permission.
- It listens only while a dock is showing (`NightRepository` collects it then, and stops). It is not used in the background and not
  by the foreground service. Values are not stored or sent. Without a light sensor, Auto stays off.
- The foreground service still reads only the accelerometer. The `specialUse` description above is unchanged and still true.
- Play form: none. Data safety: nothing leaves the phone. To check in Console only if it asks about sensor data.

## Assistant hand-off (0.4.x)

- `dock/menu/VoiceAssist.kt` starts the phone's assistant with an intent: `ACTION_ASSIST`, then `ACTION_VOICE_COMMAND`, then
  `RecognizerIntent.ACTION_WEB_SEARCH`, whichever the phone can open first. If none can, the mic button is hidden.
- **No `RECORD_AUDIO`** in the merged manifest, and none in the code. AuraDock records no audio, converts no speech and sends
  nothing. The assistant app does all of it.
- The three actions are listed in `<queries>` (Android 11 and later hide other apps otherwise).
- Play form: none expected. Data safety: not "Audio". To check in Console.

## Timer alarm (0.4.x)

- **Since 0.4.2 the timer's end is an `AlarmManager` alarm**, on the same path as task reminders (`tasks/reminders/AlarmPlan.kt`, `alarmPlanAt`):
  `setExactAndAllowWhileIdle` when `canScheduleExactAlarms()` allows it, otherwise `setAndAllowWhileIdle` (inexact, can be late). No new
  permission, no foreground service, no `WAKE_LOCK`, no full-screen intent. The timer sheet says "May ring a little late" when only the
  inexact alarm is possible.
- A running timer shows an ongoing notification (countdown, Pause and Cancel). When the alarm fires it posts "Timer done" on a
  high-importance channel with the alarm sound (`USAGE_ALARM`), for up to 60 seconds or until dismissed. If the dock is on screen the
  dock rings instead and the notification is silent. The state is saved (`auradock_timer`, left out of backups), so a timer survives the
  app being closed; after a restart a timer with time left is set again, and an expired one is cleared without ringing.
- The same goes for a focus session started from the dashboard (`focus/FocusSession.kt`): its end is an alarm on the same path and
  Do Not Disturb is put back when it fires.
- `SCHEDULE_EXACT_ALARM` is therefore used for task reminders, the timer and focus-session ends, all user-set times. It is still not
  `USE_EXACT_ALARM`. The other `AlarmManager` uses are `PermissionNavigation` (opens the settings page) and `NextAlarm` (reads the clock
  app's next alarm).
- Play form: the exact-alarm question may now name the timer too. Do not describe the app as an alarm clock in the listing. To check in
  Console.

## Geocoder for photo places (0.4.x)

- `lookUpPlace` in `dock/photos/PhotosPage.kt`. Only when the user turns on "Show photo places" (off by default). The saved
  position is read from the photo's private copy (`PhotoLibrary.kt`, `ExifInterface.getLatLong`) and `android.location.Geocoder`
  returns a place name. On most phones Google's location service answers, so the position may leave the phone through the OS,
  not through an AuraDock request.
- Since 0.4.1 the position is rounded to 2 decimals (about 1 km) before the call, as weather does. The position and
  the name are not logged or sent by AuraDock. The photos are left out of backups.
- Whether the photo picker hands over the location tag is the system's choice. No `ACCESS_MEDIA_LOCATION` is declared.
- No new permission: the Geocoder needs none, and `INTERNET` is already declared.
- Play form: none for the permission. Whether this counts as approximate or precise location for Data safety, and whether an OS
  service call counts as collection: to check in Console. With the rounding it is approximate at most.

## Data safety form (not a permission, but linked)

Permissions in this app touch these Data safety areas. Check each against what `docs/PRIVACY.md` says.

- Approximate location: sent to Open-Meteo (rounded to 2 decimals) and to Android's geocoder. Whether this counts as
  "collected" or "shared" for Play: to check in Console.
- Crash logs and diagnostics: sent to Sentry. App interactions and device identifiers: sent to PostHog (random install number).
- Calendar, contacts, notifications (including call and arrival details), tasks, photos, widgets: stay on the phone. Not collected.
- Photo places: the photo's saved position goes to Android's geocoder, only with the switch on. See "Geocoder for photo places".
- Encryption in transit: network security config has `usesCleartextTraffic="false"`.

## Things that may matter at review

1. `USE_EXACT_ALARM` is not declared. Good. Do not add it.
2. `SCHEDULE_EXACT_ALARM` is declared for task reminders. It has a working inexact fallback, so the app does not depend on it.
   If Console asks for a declaration or justification, say so.
3. `SYSTEM_ALERT_WINDOW` plus a background activity start, used for an optional feature. This is the highest-risk item.
   Plan B is written in the spec.
4. `FOREGROUND_SERVICE_SPECIAL_USE` needs the description above in Console. The text in the manifest property and in the
   Console form should say the same thing.
5. `WRITE_CONTACTS` is unusual for a dock app. Be ready to explain the favourite-flag approach.
6. `READ_CALENDAR` is declared and used. It was not in the original checklist for this document, so check it appears in the
   Console permissions list and in the privacy policy (it does).
7. No unused permissions found. Every permission in the table has a code path that uses it. Rechecked for 0.4.0: nothing was added.
8. Manifest comment on `ACCESS_COARSE_LOCATION` says "about a city block"; the code rounds to about 1 km. Align the wording. (Still true in 0.4.0: line 8 of the source manifest.)
9. Photos use the photo picker (no media permission). Calls use the phone app's own intents (no phone permission). Voice opens the
   phone's assistant (no microphone permission). Other apps' widgets use the system consent dialog and `<queries>` (no `BIND_APPWIDGET`,
   no `QUERY_ALL_PACKAGES`).
10. Photo places send a position, rounded to about 1 km, to the OS Geocoder. See "Geocoder for photo places".

## To check in Console

- Whether `SCHEDULE_EXACT_ALARM` needs a declaration form or justification for a task app targeting API 36.
- Whether `SYSTEM_ALERT_WINDOW` needs a declaration, and what reason Play accepts for a pill shown over other apps.
- The exact fields and evidence required by the foreground service permissions declaration for `specialUse`.
- Whether `FOREGROUND_SERVICE` (row 11) is covered by the same declaration as row 12.
- Whether `READ_CONTACTS` and `WRITE_CONTACTS` need any form beyond the Data safety form, and how reviewers treat a write permission.
- Whether `READ_CALENDAR` needs any form beyond Data safety.
- Whether `ACCESS_NOTIFICATION_POLICY` and the notification listener service need any form.
- Whether foreground-only `ACCESS_COARSE_LOCATION` needs any form.
- How Open-Meteo (rounded location) and Sentry/PostHog data are classified in Data safety (collected or shared).
- Whether the photo-places Geocoder call (position rounded to about 1 km, OS service, switch off by default) needs a Data safety answer.
- Whether the `<queries>` entries (launcher apps, widget providers, assistant, calendar app) need any package-visibility justification.
- Whether the incoming-call screen, which depends on notification access, needs more than the existing notification listener answers.
- Whether the in-process timer raises any question. It should not.
