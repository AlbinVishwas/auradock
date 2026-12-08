# 0.4.9 copy map

Source: `docs/copy/COPY_REVIEW.csv`. Edit rows applied: 117 of 117. Remove rows applied: 11 of 11. Line numbers are as found before the edit; paths are under the app module.

Later changes to the area tables below (see DECISIONS.md): #204, #267, #272 reworded or deleted for accuracy; #280 is read aloud only; #305 reads "Remove Focus from the dock" on the live-bar X.

| # | file:line | old | new | done |
|---|---|---|---|---|
| 16 | app/src/main/java/com/auradock/ui/screens/dashboard/DashboardCards.kt:166 | Connect your calendar to see what's next. | See today's events at a glance. | yes |
| 17 | app/src/main/java/com/auradock/ui/screens/dashboard/DashboardCards.kt:166 | Connect | Connect Calendar | yes |
| 20 | app/src/main/java/com/auradock/ui/screens/dashboard/DashboardCards.kt:175 | All tasks done | All done for today | yes |
| 21 | app/src/main/java/com/auradock/ui/screens/dashboard/DashboardCards.kt:178 | Nothing planned today | Nothing planned for today | yes |
| 22 | app/src/main/java/com/auradock/ui/screens/dashboard/DashboardCards.kt:205 | Mark done | Mark as done | yes |
| 24 | app/src/main/java/com/auradock/ui/screens/dashboard/WeeklyFocusLine.kt:50 | Focus time over the last seven days: {…} | Focus time this week: {…} | yes |
| 25 | app/src/main/java/com/auradock/ui/screens/dashboard/FocusSheet.kt:28 | Focus on · {n} min left | Focus · {n} min left | yes; FocusSheet is currently not shown anywhere |
| 26 | app/src/main/java/com/auradock/ui/screens/dashboard/FocusSheet.kt:28 | Start focus | Start Focus | yes; FocusSheet is currently not shown anywhere |
| 27 | app/src/main/java/com/auradock/ui/screens/dashboard/DockNowSheet.kt:47 | Start a focus session? | Focus while docked? | yes |
| 28 | app/src/main/java/com/auradock/ui/screens/dashboard/DockNowSheet.kt:48 | Your VIPs still get through. | Notifications are silenced. VIPs can still call. | yes |
| 30 | app/src/main/java/com/auradock/ui/screens/dashboard/DockNowSheet.kt:54 | Start focus · {n} min | Focus for {n} min | yes |
| 33 | app/src/main/java/com/auradock/ui/screens/dashboard/UndockSummaryCard.kt:102 | Focus session | Your session | yes |
| 34 | app/src/main/java/com/auradock/ui/screens/dashboard/UndockSummaryCard.kt:106 | {duration} focused · {n} task(s) done · {n} held | {duration} focused · {n} tasks done (plurals) · {n} silenced | yes; the card has no "let through" stat, so none was added |
| 35 | app/src/main/java/com/auradock/ui/screens/dashboard/UndockSummaryCard.kt:135 | Tomorrow's top task? | What's first tomorrow? | yes |
| 36 | app/src/main/java/com/auradock/ui/screens/dashboard/UndockSummaryCard.kt:136 | One task | Add a task | yes |
| 39 | app/src/main/java/com/auradock/ui/screens/dashboard/ScreensaverNote.kt:40 | ✓ AuraDock appeared on its own | AuraDock started automatically (+ check icon) | yes |
| 41 | app/src/main/java/com/auradock/ui/screens/dashboard/ScreensaverNote.kt:48 | The screensaver hasn't started yet. | Waiting for AuraDock to start… | yes |
| 46 | app/src/main/java/com/auradock/ui/screens/TemplatesScreen.kt:148 | No photo template yet. Split can show a photo in a widget. | No photo templates yet. Add a Photo widget to Split. | yes |
| 47 | app/src/main/java/com/auradock/ui/screens/TemplatesScreen.kt:150 | No templates match. | No results | yes |
| 53 | app/src/main/java/com/auradock/ui/screens/TemplatesScreen.kt:239 | Coming soon. Thanks, we've noted your interest. | Thanks for your interest. | yes |
| 55 | app/src/main/java/com/auradock/dock/DockTemplate.kt:8 | A giant two-tone clock. Nothing else. | A giant clock. Nothing else. | yes |
| 56 | app/src/main/java/com/auradock/dock/DockTemplate.kt:9 | Tall digits in blue, with the date, temperature and next alarm beside them. | Tall digits with the date, weather and next alarm. | yes |
| 59 | app/src/main/java/com/auradock/dock/DockTemplate.kt:12 | A huge date, with your city, the temperature and the high and low. | A large date with today's weather. | yes |
| 60 | app/src/main/java/com/auradock/dock/DockTemplate.kt:13 | Giant digits, your next event and top task. | The time, your next event and your top task. | yes |
| 61 | app/src/main/java/com/auradock/dock/DockTemplate.kt:14 | A dotted map with day and night, and your time. | Day and night across the world. | yes |
| 62 | app/src/main/java/com/auradock/dock/DockTemplate.kt:15 | Two halves, each its own stack of widgets. | Two stacks of widgets, side by side. | yes |
| 63 | app/src/main/java/com/auradock/ui/screens/ComingSoon.kt:42 | Tall digits, date | Tall digits and date | yes |
| 63 | app/src/main/java/com/auradock/ui/screens/ComingSoon.kt:46 | Next event, task | Next event and task | yes |
| 64 | app/src/main/java/com/auradock/ui/screens/TemplatesScreen.kt:283 | LANDSCAPE PREVIEW | PREVIEW | yes |
| 71 | app/src/main/java/com/auradock/ui/screens/TemplatesScreen.kt:296 | Accent colour | Colour | yes |
| 76 | app/src/main/java/com/auradock/ui/screens/WorldCitiesPicker.kt:51 | Up to {n} cities show on the map with their local time. | Add up to {n} cities to the map. | yes |
| 78 | app/src/main/java/com/auradock/ui/screens/WorldCitiesPicker.kt:74 | Picked | Added | yes |
| 86 | app/src/main/java/com/auradock/ui/screens/TemplateGalleryScreen.kt:121 | Use this dock | Use this template | yes |
| 89 | ui/focus/FocusScreen.kt:190 | Open session | View session | yes |
| 90 | ui/focus/FocusScreen.kt:191 | Start focus | Start Focus | yes |
| 94 | ui/focus/FocusScreen.kt:235 | Set length | Done | yes |
| 96 | ui/focus/FocusScreen.kt:247 | No one yet. | Add people who can call you during Focus. | yes |
| 98 | ui/focus/FocusScreen.kt:253 | Add a person | Add person | yes |
| 99 | ui/focus/FocusScreen.kt:259 | Turn on ring-through in Focus settings so their calls ring. | Their calls won't ring yet. Turn on "Let calls ring through". | yes |
| 102 | ui/focus/FocusScreen.kt:286 | A timer is on. | Timer running | yes |
| 106 | ui/focus/FocusScreen.kt:336 | Deep work | Focus | yes |
| 107 | ui/focus/FocusScreen.kt:336 | You're doing great. | (removed) | yes |
| 109 | ui/focus/FocusScreen.kt:350 | End focus | End Focus | yes |
| 110 | ui/focus/FocusScreen.kt:362 | Allowed: | (removed) | yes |
| 111 | ui/focus/FocusScreen.kt:362 | Apps · {n} | (removed) | yes |
| 112 | ui/focus/FocusScreen.kt:398 | Allowed: {n} people · {n} apps | {n} people and {n} apps allowed (plurals; a zero part is hidden; no line when both are zero) | yes |
| 113 | ui/focus/VipCard.kt:68 | People whose calls ring through | VIPs | yes |
| 114 | ui/focus/VipCard.kt:69 | Up to {n}. Messages stay silent during Focus. | Their calls ring during Focus. Messages stay silent. | yes |
| 115 | ui/focus/VipCard.kt:70 | No one yet. | Add people who can call you during Focus. | yes |
| 116 | ui/focus/VipCard.kt:74 | Add a person / Remove someone to add another | Add person / Remove one to add another | yes |
| 118 | ui/focus/VipCard.kt:80 | Let their calls ring through | Let calls ring through | yes |
| 119 | ui/focus/VipCard.kt:81 | Adds them to your Contacts Favourites while docked, then removes them. | AuraDock adds them to Favourites while docked, and removes them after. | yes |
| 120 | ui/focus/VipCard.kt:84 | Still on loan | Still in Favourites | yes |
| 121 | ui/focus/VipCard.kt:83 | Put back | Restore | yes |
| 122 | ui/focus/VipCard.kt:85 | {n} still in your Favourites because of AuraDock. | {n} contact is / contacts are still in Favourites. | yes |
| 124 | ui/focus/VipCard.kt:118 | Let their calls ring through? | Let VIP calls ring through? | yes |
| 125 | ui/focus/VipCard.kt:120 | While docked, AuraDock marks these people as Favourites in Contacts so their calls ring. Favourites can sync to your other devices. Everything is put back when you undock. | While you're docked, AuraDock adds your VIPs to Favourites so their calls ring. Favourites can sync to your other devices. They're removed when you undock. | yes |
| 132 | app/src/main/java/com/auradock/ui/tasks/TaskCard.kt:167 | The one thing | Top task | yes |
| 137 | app/src/main/java/com/auradock/ui/components/QuickActionButton.kt:107 | Add Reminder | Add task | yes; only in the component preview (the component is unused) |
| 143 | app/src/main/java/com/auradock/ui/tasks/TaskSheet.kt:127 | Optional | None | yes |
| 147 | app/src/main/java/com/auradock/ui/tasks/TaskSheet.kt:138 | May be late. Allow exact alarms. | Reminders may be a few minutes late. | yes |
| 148 | app/src/main/java/com/auradock/ui/tasks/TaskSheet.kt:142 | Allow exact alarms | Turn on | yes |
| 153 | ui/settings/SettingsScreens.kt:92 | Setup and permissions | Permissions | yes |
| 154 | ui/routes/Routes.kt:231 | {n} of 7 | {n} of 7 allowed | yes |
| 156 | ui/settings/SettingsScreens.kt:123 | Open Now playing when music starts | Show Now Playing | yes |
| 157 | ui/settings/SettingsScreens.kt:123 | Shows the song full screen when music starts. | (removed) | yes |
| 158 | ui/settings/SettingsScreens.kt:127 | Screensaver test | Screensaver | yes |
| 159 | ui/settings/SettingsScreens.kt:131 | Appeared on its own / Waiting for it / Not set up | Working / Waiting / Not set up | yes |
| 164 | ui/focus/FocusSettingsScreen.kt:115 | When I dock | Focus when docked | yes |
| 165 | focus/DockNow.kt:8 | Ask / Always focus / Just dock | Ask each time / Always / Never | yes |
| 166 | ui/focus/FocusSettingsScreen.kt:115 | Do Not Disturb turns on when you dock. | (removed) | yes |
| 169 | ui/focus/FocusSettingsScreen.kt:135 | Shown on your dock, silent during Focus. | (removed) | yes |
| 170 | ui/focus/FocusSettingsScreen.kt:139 | Choose apps | Apps | yes |
| 172 | ui/focus/FocusSettingsScreen.kt:143 | Show message text on dock | Show previews | yes |
| 173 | ui/focus/FocusSettingsScreen.kt:143 | When off, only app and sender show. | (removed) | yes |
| 178 | ui/focus/FocusSettingsScreen.kt:204 | Loading apps… | Loading… | yes |
| 179 | ui/focus/FocusSettingsScreen.kt:205 | No app matches. | No results | yes |
| 186 | app/src/main/java/com/auradock/ui/photos/PhotoAlbumsScreen.kt:95 | Show photo places | Show locations | yes |
| 187 | app/src/main/java/com/auradock/ui/photos/PhotoAlbumsScreen.kt:96 | Uses your phone's location service. AuraDock sends nothing. | Uses your phone's location service to name places. | yes |
| 193 | app/src/main/java/com/auradock/ui/photos/PhotoAlbumsScreen.kt:106 | Its photos are removed from AuraDock. The originals in your gallery are not touched. | The photos stay in your gallery. | yes |
| 197 | app/src/main/java/com/auradock/dock/photos/PhotoLibrary.kt:97 | Bringing in your photos | Importing photos… | yes |
| 202 | ui/settings/SettingsScreens.kt:174 | Sends crash and performance data with no personal content. | Helps fix crashes. No personal content. | yes |
| 204 | ui/settings/SettingsScreens.kt:177 | Anonymous usage counts. Never your content. | Helps improve AuraDock. Never your content. | yes |
| 207 | ui/settings/SettingsScreens.kt:186 | AuraDock {version} ({build}) | Version {version} ({build}) | yes |
| 210 | ui/onboarding/PermissionCard.kt:49 | Notification access | Messages on dock | yes |
| 214 | ui/onboarding/PermissionCard.kt:53 | Alarms and reminders | Alarms | yes |
| 216 | ui/onboarding/PermissionCard.kt:85 | ✓ Allowed | Allowed (accent check icon beside it) | yes |
| 231 | ui/onboarding/OnboardingScreen.kt:255 | Stay in the loop. | Never miss a reminder | yes |
| 232 | ui/onboarding/OnboardingScreen.kt:258 | For reminders and your timer. | Get an alert when a task is due or a timer ends. | yes |
| 235 | ui/onboarding/DockExplainer.kt:123 | Dock it, and AuraDock appears | It starts on its own | yes |
| 236 | ui/onboarding/DockExplainer.kt:126 | Place your phone sideways ... takes over automatically. | Set your phone sideways on a charger. When the screen times out, AuraDock appears. | yes |
| 239 | ui/onboarding/DockExplainer.kt:133 | ✓ AuraDock is your screensaver | AuraDock is your screensaver (check icon) | yes |
| 240 | ui/onboarding/DockExplainer.kt:133 | Choose AuraDock as screensaver | Set as screensaver | yes |
| 243 | ui/onboarding/DockExplainer.kt:142 | A shorter timeout ... appear faster. | Shorter timeouts, like 30 seconds, start AuraDock sooner. | yes |
| 244 | ui/onboarding/ScreensaverTestSteps.kt:117 | Screensaver test | Try it | yes |
| 245 | ui/onboarding/ScreensaverTestSteps.kt:117 | AuraDock opens on its own when ... | (removed) | yes |
| 247 | ui/onboarding/ScreensaverTestSteps.kt:66 | A minute or two is enough. | This takes about a minute. | yes |
| 249 | ui/onboarding/ScreensaverTestSteps.kt:70 | Plugged in and sideways. ... | (removed) | yes |
| 251 | ui/onboarding/OnboardingLegacy.kt | Old intro (DockPreview, DeskWelcome, ScreensaverStep) | (ui/onboarding/OnboardingLegacy.kt deleted; nothing used it) | yes |
| 253 | ui/viewmodel/StandbyViewModel.kt:675 | Turning on Focus | Turning on Focus… | yes |
| 258 | ui/onboarding/PermissionCard.kt:50 | Let AuraDock silence your phone | Silence your phone while you focus | yes |
| 259 | ui/onboarding/PermissionCard.kt:50 | Only while you focus. Your VIPs still get through. | Turned off when Focus ends. VIPs can still call. | yes |
| 262 | ui/onboarding/PermissionCard.kt:52 | Get your reminders | Never miss a reminder | yes |
| 263 | ui/onboarding/PermissionCard.kt:52 | So your tasks and timer can notify you. | Get an alert when a task is due or a timer ends. | yes |
| 265 | ui/onboarding/PermissionCard.kt:53 | So your timer and reminders ring at the exact minute. | Timers and reminders ring right on time. | yes |
| 267 | ui/onboarding/PermissionCard.kt:54 | So their calls ring through. Contacts stay on this phone. | Pick who can call you during Focus. Contacts stay on this phone. | yes |
| 269 | ui/onboarding/PermissionCard.kt:55 | Choose AuraDock as your screen saver. ... | Set AuraDock as your screensaver. It starts when your phone is charging sideways and the screen times out. | yes |
| 274 | ui/onboarding/PermissionSheet.kt:58 | Turn on {permission} to use this | Needs {permission} | yes |
| 276 | ui/components/Controls.kt:272 | Skip for now / Skip / Skipped | Skip / Skipped | yes |
| 280 | dock/BoldClock.kt:276 | (alarm icon, read "Next alarm") {time} | Alarm {time} (icon now decorative) | yes |
| 280 | dock/DigitalClock.kt:112 | (alarm icon, read "Next alarm") {time} | Alarm {time} (icon now decorative) | yes |
| 291 | dock/lines/DockLines.kt:165 | Pick up: {task} | Resume: {task} | yes |
| 292 | app/src/main/java/com/auradock/data/CalendarMapping.kt:47 | (No title) | Untitled event | yes; Kotlin constant, not yet read from resources (CalendarRepository is outside this area) |
| 293 | dock/DockContent.kt:221 | Press and hold for options. | Touch and hold for options. | yes |
| 294 | dock/DockContent.kt:220 | Focus off for this session | Focus ended | yes |
| 295 | dock/SessionLine.kt:44 | Focus session: {n} minutes | {n} min focused | yes |
| 296 | dock/DockContent.kt:124 | {n} held · {n} through | {n} silenced · {n} allowed | yes |
| 305 | dock/live/BarScreens.kt:207 | Remove focus from the dock | End Focus (label "Focus" unchanged) | yes; see note: the button only hides Focus from the dock |
| 312 | dock/menu/DockEditMode.kt:282 | Start focus / End focus | Start Focus / End Focus | yes |
| 314 | dock/menu/DockEditMode.kt:277 | May ring a little late | May be a few minutes late | yes |
| 324 | app/src/main/java/com/auradock/dock/split/SplitEdit.kt:235 | Add widget · to the {left/right} stack | Add to {left/right} stack | yes |
| 328 | app/src/main/java/com/auradock/dock/split/SplitModel.kt:17 | Now and today's range | Now, high and low | yes |
| 328 | app/src/main/java/com/auradock/dock/split/SplitModel.kt:18 | Hides when nothing plays | What's playing | yes |
| 328 | app/src/main/java/com/auradock/dock/split/SplitModel.kt:20 | What is left today | What's left today | yes |
| 328 | app/src/main/java/com/auradock/dock/split/SplitModel.kt:21 | This session, and what was held | This session and what was silenced | yes |
| 332 | app/src/main/java/com/auradock/dock/split/SplitWidgetsMore.kt:272 | {n} held | {n} silenced | yes |
| 345 | app/src/main/java/com/auradock/tasks/reminders/TaskNotifier.kt:31 | Tells you when a task with a time is due | When a task is due | yes |
| 348 | focus/FocusNotification.kt:41 | Shows a running focus session, so you can end it from anywhere | Your running session, so you can end it anytime | yes |
| 350 | focus/FocusNotification.kt:64 | End focus | End Focus | yes |
| 352 | dock/live/TimerNotifier.kt:34 | Shows a running timer, so you can pause or cancel it from anywhere | Your running timer, so you can pause or cancel it | yes |
| 355 | dock/live/TimerNotifier.kt:66 | Timer · {n} min timer | {n}-minute timer (title; running has no body text) | yes |
| 359 | app/src/main/res/values/strings.xml | AuraDock Active · AuraDock is running · Dock mode is active | (deleted) | yes |
| 360 | app/src/main/java/com/auradock/ui/components/SurveyHost.kt:47 | Anything at all | Tell us anything | yes |

## Changes outside the CSV

- "Screen saver" title is now "Screensaver".
- "Calls that ring through" is now "Calls from your VIPs".
- "End focus" is now "End Focus" in the Focus sheet; "Open Focus session" capitalised.
- Live-bar X: "Remove Focus from the dock".
- Split edit: one title each for "Add to left stack" and "Add to right stack".
- Timer done notification body "{n}-minute timer"; the running timer notification has a title only.
- Plurals for the photo count and the length picker (hours, minutes).
- Untitled calendar events use a string resource.
- Controls preview shows "Skip"; saved states show a tick icon in the accent colour.
- Removed the unused trust lines (`SetupPermission.trust`, "Nothing leaves this phone.").
- Setup and permissions page: descriptions removed (asked for before this pass).
- Deleted `ui/onboarding/OnboardingLegacy.kt` (#251) and three keep-alive strings (#359); nothing used them.
