# AuraDock: Google Play listing (draft for the StandBy release)

This is a draft, updated for the StandBy builds 1–8 and 6 (docs/specs/STANDBY_BUILDS.md). Check each paragraph on the A55 before the listing goes live. Character counts cover the listing text only.

## 1. App name

AuraDock: Standby dock

Characters: 22 of 30

## 2. Short description

A calm standby dock. Stand your phone sideways while it charges.

Characters: 64 of 80

## 3. Full description

Characters: 2,560 of 4,000 (headings excluded, paragraph breaks counted)

AuraDock turns your phone into a calm standby screen. Stand it sideways on a charger and it becomes a dock: a clock, your photos and the few things you need today, and nothing that pulls you away.

### Three pages

Swipe sideways between Widgets, Photos and Clocks. Swipe up or down to change the clock face or the photo album. The dock opens where you left it, and remembers a separate page and face for wired and wireless charging.

### Clock faces

Bold is a large two-tone clock in rounded digits. Digital is tall and thin with your next alarm beside it. Analog has a ticking second hand. Solar paints the sky for the time of day. Classic, Focus, Minimal, Productivity and World each show a little more or less. Press and hold to open edit mode and give each face its own colour from eleven.

### Widgets and photos

The Widgets page has two stacks: calendar, tasks, weather, focus, Now playing and your photos. Smart Rotate brings the useful one forward, like your next meeting. You can also add widgets from your other apps. The Photos page shows albums you pick, with a slow drift.

### Live on the dock

Start a timer from edit mode or the dashboard and it takes over the screen with a big countdown. Music and focus sessions get the same full-screen view. The mic in edit mode opens your phone's assistant.

### Notifications and calls

Notifications from the apps you choose pop up with the sender's photo, then settle into a quiet line at the bottom. Message text stays hidden unless you turn it on. Incoming calls fill the screen with big Answer and Decline buttons, so you can answer from across the room.

### Tasks and one thing each morning

Add a task for today with an optional reminder, and tick it on the dock. Each morning AuraDock asks for the one thing you want to get done, and shows it as a quiet line on the dock.

### Focus while docked

Docking turns on Do Not Disturb. Calls from starred contacts still ring through. The dock counts what it held for you, and when you leave, your previous setting comes back with a short summary.

### Night

In a dark room the whole dock turns deep red and the screen dims to its lowest, so it never lights up the room. You can set it to Auto, Always or Off.

### Dock from anywhere

Optional and off by default: a small pill appears over other apps when the phone is held still in landscape. Tap it to dock.

### Privacy

Your tasks, messages, calls, photos, calendar and contacts stay on your phone. AuraDock asks for each permission only when a feature needs it, and still works if you say no. Weather uses an approximate location, sent to a weather service. Anonymous crash reports and usage counts can be turned off in Settings. No ads, no advertising trackers.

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
- Not mentioned on purpose: GitHub and Claude usage (Coming soon), AI layouts, sync, accounts, recurring tasks. Voice is mentioned only as opening the phone's assistant.
- Smart Rotate example, photo drift, the alarm on Digital, the 11 colours and the night settings follow STANDBY_BUILDS.md; checked on the emulator except night mode and app widgets (A55 only).
- Screenshots (`docs/store/assets/`, 5 December 2026, emulator, debug build): 01 Bold, 02 Photos, 03 Widgets, 04 edit mode colours, 05 incoming call, 06 red night mode. Play allows at most 2:1, so the 2400x1080 captures are padded with black to 2400x1350 (16:9), and the Photos and call shots are cropped to 2160x1080. The photos are generated sample landscapes, the caller "Maya Chen" is a sample contact on the emulator, and in the call shot the phone app's own banner and the status bar were painted over with the screen's gradient (the dock shows neither). Retake on the A55 before release if possible.
- Feature graphic: redone with the new icon (`docs/design/icon/coral/ic_foreground.png`). 1024x500 PNG, no alpha. Rebuild with `docs/store/tools/render-feature-graphic.sh`.
