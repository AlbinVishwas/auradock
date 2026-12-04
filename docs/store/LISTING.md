# AuraDock: Google Play listing (draft for 0.3.5)

This is a draft, updated for the 0.3.6 StandBy redesign (swiping between pages and faces on the dock, and the long-press edit mode with colour dots). Check the dock lines against the 0.3.6 build before the listing goes live. Character counts cover the listing text only.

## 1. App name

AuraDock: Standby dock

Characters: 22 of 30

## 2. Short description

A calm standby dock. Stand your phone sideways while it charges.

Characters: 64 of 80

## 3. Full description

Characters: 3,221 of 4,000 (headings excluded, paragraph breaks counted)

AuraDock turns your phone into a calm standby screen. Stand it sideways on a charger and it becomes a dock: a quiet clock with the few things you need today, and nothing that pulls you away.

### Dock and screensaver

When the phone is charging on a stand, turned sideways, AuraDock shows the dock. It can also run as the phone's screensaver, so it appears on its own. Turned upright or flat, the phone sleeps as usual. The dock is landscape only. You can also start it from the app with Dock now. The dock has two pages: swipe sideways to move between the clock and the widgets.

### Clock faces

To change the look, swipe up or down on the clock to move through the faces, or open the Templates gallery and choose one.

Bold is a large two-tone clock and nothing else. Classic shows the date, your city and the temperature. Focus adds your next calendar event and your top task. Minimal shows only the time, dimmed for dark rooms. Productivity brings the clock, tasks, events and weather together. World shows a dotted map with day and night, and the time in up to two more cities. Split divides the dock into two halves, each with its own widgets. On Bold, the digits that change roll over when the minute changes.

### Tasks on the dock

Add a task for today, with an optional time. A task with a time sends a reminder when it is due. Productivity and Focus show your tasks on the dock, and Split has a Tasks widget. Tick a task right on the dock when it is done. Ticking it also removes its reminder if the reminder has already appeared.

Press and hold anywhere on the dock to open edit mode. The clock shrinks into a card. You can exit the dock, undo focus (when Focus is on) or edit widgets (on Split's widgets page). On Bold, colour dots let you pick a colour and see it change at once.

### One thing each morning

Each morning AuraDock asks for one thing you want to get done today. Your answer sits at the top of the Today card and appears on the dock as one quiet line. AuraDock can suggest your top task from the day before as a starting point. The suggestion only counts once you save it.

### Focus while docked

Docking turns on Do Not Disturb, so notifications stay quiet. Calls from starred contacts still ring through. Notifications from up to three apps you choose appear on the dock as text, shown silently. Message text stays hidden unless you choose to show it. When you leave the dock, your previous Do Not Disturb setting comes back, and the dashboard shows a short summary of the session.

### Dock from anywhere

Dock from anywhere is optional and off by default. When it is on, a small pill appears over other apps once the phone has been held still in landscape for a few seconds. Tap it to dock now, or let it hide. It needs the Display over other apps permission and shows a small notification while it runs. It stays quiet during calls and media playback.

### Privacy

Your tasks, your intentions, your messages, your calendar and your contacts stay on your phone. AuraDock asks for each permission only when a feature needs it, and it still works if you say no. Weather uses an approximate location, sent to a weather service. Anonymous crash reports and usage counts can be turned off in Settings, under "Share crash reports" and "Share usage analytics". There are no ads and no advertising trackers.

AuraDock runs on Android 8.0 or newer.

## Notes

- World template: listed in the DockTemplate enum (`app/src/main/java/com/auradock/dock/DockTemplate.kt`). It can be switched off remotely by the `world_template` flag (`app/src/main/java/com/auradock/analytics/FeatureFlags.kt`), so it may not show for everyone. The V1 spec lists only four templates, but the code has seven. The listing follows the code.
- Split and its Tasks widget: confirmed by DockTemplate.kt and `docs/RELEASE_NOTES.md` (0.3.4). The move between the widgets page and the clock (swipe sideways) and the face swipe (up and down) are from `docs/specs/0.3.6/REDESIGN_PLAN.md` (section 1), not yet checked on a phone.
- Minute roll on Bold: from `docs/specs/0.3.6/REDESIGN_PLAN.md` (section 4), not yet checked on a phone.
- Edit mode contents (Exit dock, Undo focus, Edit widgets, colour dots): from `docs/specs/0.3.6/REDESIGN_PLAN.md` (section 3). The 0.3.4 menu list in `docs/RELEASE_NOTES.md` is the old one.
- Morning intention: confirmed in `app/src/main/java/com/auradock/intention/` (IntentionRules.kt, IntentionRepository.kt, TaskCard.kt). It is not in the V1 spec. The "asks each morning" wording reflects the dock's daily offer, with the day starting at 4 am. The exact prompt timing was not checked.
- Focus session summary: the dashboard card is `app/src/main/java/com/auradock/ui/screens/dashboard/UndockSummaryCard.kt`. Its exact contents were not checked, so the listing says only "a short summary".
- Dock from anywhere timing (about a few seconds still, then a pill): from `docs/V1_SPEC.md`, not checked against the code.
- Screensaver: confirmed by the `DockDreamService` entry in `app/src/main/AndroidManifest.xml`.
- Privacy statements (Sentry, PostHog, Open-Meteo, no ads, permissions): taken from `docs/PRIVACY.md`. The settings labels "Share crash reports" and "Share usage analytics" come from the project CLAUDE.md, not from the code.
- Android 8.0 minimum: from `README.md`.
- Not mentioned on purpose: GitHub and Claude usage (Coming soon in `app/src/main/java/com/auradock/ui/screens/ComingSoon.kt`), AI, voice, sync, accounts, recurring tasks.
