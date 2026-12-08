# AuraDock V1 Spec

## Core idea
Phone placed horizontally on a charging stand becomes a calm, premium dock screen.
While docked, focus mode silences everything except what matters.
Dock mode is landscape-only.

## Entry points
1. Automatic: AuraDock registers as an Android screensaver (DreamService). When it
   starts, it checks physical orientation via the accelerometer (not display rotation).
   Landscape → show the dock. Portrait or flat → finish() immediately so the phone
   sleeps normally.
2. In-app: a "Dock now" button on the dashboard, beside a thumbnail of the current
   template. (0.4.8: turning the phone sideways while the app is open no longer opens the dock.)
3. Removed in 0.4.8: "Dock from anywhere" (the pill, its foreground service and the
   "Display over other apps" permission). The screensaver above is how the dock starts by
   itself, only while charging. The app asks once to choose AuraDock as the screen saver.
No Quick Settings tile.

## Dashboard (portrait, the "today" screen)
- Time-based greeting (no name), date, weather
- Today's tasks (add, check off), with due reminders highlighted
- Today's calendar events
- Current template thumbnail + "Dock now" button
- Entry to Template Gallery and Focus settings

## Templates (landscape only, pick one, no customization in V1)
- Classic: big clock, date, weather
- Focus: big clock, next calendar event, top unfinished task; very sparse
- Minimal: clock only, dim OLED
- Productivity: clock, today's tasks, calendar events, weather
All templates use burn-in protection.

## Tasks (simple)
Title + optional time today. Checklist. Notification at the due time. Stored locally.
Since 0.4.4 a task can have a date and time (owner's request).
Out of scope: future dates, repeats, priorities.

## Focus mode
Entering dock mode turns on Do Not Disturb (needs DND access); starred contacts'
calls still ring. Notifications from up to 3 user-picked apps are shown visually on
the dock screen via the notification listener. Leaving dock mode restores the user's
previous DND state.

## Weather
Open-Meteo (free, no key), approximate location, refresh about every 30 minutes,
graceful fallback if denied or offline.

## Onboarding (first launch)
Welcome → set AuraDock as screensaver (deep link to system setting, with
instructions) → permissions explained one at a time, each skippable (calendar,
notification access, DND access, location, post notifications) → pick a template
→ dashboard.

## Out of V1
AI layout generation, recurring tasks, Quick Settings tile.

Moved into scope by the owner (December 2026, `docs/specs/STANDBY_BUILDS.md`): voice as a hand-off to the phone's assistant (Build 8a;
"Ask AuraDock" with its own speech and AI stays out), other apps' widgets on the dock (Build 5), and the Play Store release (closed testing
prep, Build 9).

## Testing
Emulator plus a Samsung Galaxy A55 on the latest Android. Testers get a sideloaded APK.
