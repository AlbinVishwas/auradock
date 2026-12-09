# Release notes

## 0.4.7 (24)

**New:**
- A silent notification shows how long a focus session has left, with "End focus".

**Changed:**
- "When I dock" is "Ask" unless you turned focus on yourself. If you chose "Always focus" in 0.4.5 or 0.4.6, choose it again in Settings, Focus.
- Every button that ends focus now reads "End focus".
- With people added, the allowed apps show on their own line.

**Privacy:**
- No new permissions, no new data, no new analytics events.

## 0.4.6 (23)

**Fixed:**
- The dock shows a focus timer only while focus is on.
- Ending focus now ends it, and "Always focus" does not start it again until you dock again.
- "Turn on" for battery opens Android's battery list.

**Changed:**
- Templates scrolls more smoothly.
- A running focus session shows your people's initials.
- Text over the background is easier to read, and some backgrounds are a little lighter.

## 0.4.5 (22)

**Changed:**
- One setting, "When I dock: Ask / Always focus / Just dock", replaces "Focus while docked". Your old choice is carried over.
- New installs start with a blue Bold clock. Yours keeps its colour.
- Solar's colour choice now tints only the sun and moon.
- Home shows when events start and end.
- Text and buttons are easier to read.

**Fixed:**
- Home appears at once when the app starts.
- The screensaver reminder moved from Home to Settings, Dock.
- The timer screen now offers "Turn on" when notifications are off.

**Privacy:**
- No new permissions, no new data, no new analytics events.

## 0.4.4 (21)

**New:**
- A blue glass look and a new blue icon. The dock faces are unchanged.
- A new Home: your dock with a "Dock now" button, and today's events and top task. A bottom bar moves between Home, Templates, Focus, Tasks and Settings.
- "Dock now" can ask whether to start a focus session.
- Tasks can be given a date and time.
- Shorter setup: four screens, and other permissions are asked only when a feature needs them.

**Fixed:**
- Analog and Solar now show the accent colour you pick, in the evening too.

**Privacy:**
- No new permissions. Your first name, if you give one, stays on the phone.

## 0.4.3 (20)

**New:**
- The app's own screens have the icon's look: warm charcoal, frosted cards and a coral main button. The dock and its templates are unchanged.

**Removed:**
- The Minimal and Productivity templates. If you used one, the dock now opens on Bold.

**Privacy:**
- No new permissions, no new data, no new analytics events.

## 0.4.2 (19)

**New:**
- A Focus row on the dashboard starts Do Not Disturb for 25, 50 or 90 minutes, with a soft glow while it turns on.
- A glow when the dock opens, and while photos are brought in or setup finishes.
- The timer keeps running when the app is closed, with a countdown notification.

**Fixed:**
- The timer could not ring if Android closed the app.

**Privacy:**
- No new permissions, no new data, no new analytics events.

**For release:**
- `docs/specs/0.4.2/AURA_CHECK.md` has the measured animation timings.

## 0.4.1 (18)

**New:**
- A new app icon: a warm charcoal tile with a glowing standby clock. It supports themed icons (Android 13+), and the status-bar icon and launch screen match it.

**Changed:**
- "Show photo places" now sends the photo's position to Android's place lookup rounded to about 1 km, as the weather does.

**For release:**
- New feature graphic and Play Store icon in `docs/store/assets/`. Play declarations and Data safety updated for 0.4.x (no new permissions).
- Removed the unused Nunito font.

## 0.4.0 (17)

**New:**
- New clock faces: Digital (tall digits with your next alarm), Analog (with a second hand) and Solar (the sky follows the time of day). Bold now uses rounded digits and shows your next alarm when it rings within 12 hours.
- Each face keeps its own colour, picked in edit mode from eleven.
- Photos: a page between Widgets and Clocks shows albums you choose, with a slow cross-fade. Swipe up or down to change album. "Show photo places" (off by default) adds where a photo was taken.
- Timer: start one from edit mode or the dashboard (5, 15, 25 or 50 minutes). It fills the screen with a big countdown. Now playing and focus sessions get the same full-screen view.
- Smart widgets: Smart Rotate brings the useful widget forward, tapping some widgets offers to open their app, and you can add other apps' widgets to Split.
- Notifications pop up with the sender's photo and settle into a quiet line at the bottom. Message text stays hidden unless you turned it on; with it on, a tap shows the message.
- Incoming calls fill the dock with the caller's name, photo and big Answer and Decline buttons. Swipe up to shrink it.
- Red night mode: in a dark room the dock turns deep red and dims. Auto, Always or Off in Focus settings.
- The dock remembers a page and face for wired and for wireless charging.
- The mic in edit mode opens your phone's assistant.

**Fixed:**
- Photos picked for the dock were not saved.
- Press and hold on the Photos page now opens edit mode.
- Lines under the clock no longer sit on top of Split's widgets.

**Privacy:**
- Privacy policy 1.2: photos, calls, the light sensor, other apps' widgets and voice. None of them sends anything off the phone. New anonymous events: `call_shown`, `call_answered`, `call_declined`, `notification_arrival_shown`, `notification_details_opened` (no properties).

## 0.3.6 (16)

**New:**
- Swipe the dock sideways to move between two pages: Widgets on the left, Clocks on the right.
- On Clocks, swipe up and down to change the clock face. The faces run in order and stop at either end.
- The dock opens on the page and face you used last.
- Press and hold the dock to open edit mode: the clock shrinks into a card, with its name above and the actions below. On Bold you can pick a colour from the dots. Tap outside the card, tap Done, press Back, or wait a few seconds to close it.
- On Bold, the digits that change roll up when the minute changes. The other digits stay still.

**Changed:**
- Page and face changes follow your finger and settle without bouncing. A quick flick changes the page even if the swipe is short.
- Long press no longer opens the bottom menu. Its actions (Exit dock, Undo focus, Edit widgets) are in edit mode.
- Screens and sheets in the app move with a calmer, no-bounce motion.
- The dock's text is warmer and near-white by day, and a little dimmer on Split and World at night.

**Privacy:**
- The anonymous `template_changed` event has a new property, `source`: `dock_swipe` or `gallery`. Sent only when "Share usage analytics" is on.

**For release:**
- Play prep: see `docs/privacy/PLAY_DECLARATIONS.md`, `docs/store/DATA_SAFETY.md` and `docs/store/LISTING.md` for the declarations, data safety answers and listing text.
- The VIP card is titled "People whose calls ring through" (renamed for Play prep, 0.3.5).
- In the screensaver, Android may take vertical swipes for its own use, so swiping faces may not work there. Page swipes and long press do.

## 0.3.4 (14)

**New:**
- Tick tasks right on the dock: Productivity, Focus, and Split's Tasks widget, in the app and the screensaver.
- Productivity now shows 3 tasks, with "+N more" for the rest.
- Press and hold anywhere on the dock for a menu: Exit dock, Undo focus (when Focus is on), and Edit widgets (Split). The first dock shows a one-time hint.
- Two "Coming soon" cards at the end of Templates: GitHub and Claude usage. A tap tells us you're interested.

**Changed:**
- Double tap no longer leaves the dock. Use the menu.
- The small Undo focus pill is gone. Undo focus is in the menu.
- A tap on the dock only works its controls.
- A long press on Split no longer edits directly. Use Edit widgets in the menu.
- Ticking a task also removes its reminder notification if it was already shown.

**Fixed:**
- The Split template crashed the screensaver (in 0.3.3).

**Privacy:**
- One new anonymous analytics event, `template_interest`, with one property, `template`: `github` or `claude_usage`. Sent only when "Share usage analytics" is on. Nothing you type or receive is sent.
