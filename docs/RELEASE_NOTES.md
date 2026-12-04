# Release notes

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
- Play prep: see `docs/PLAY_DECLARATIONS.md`, `docs/store/DATA_SAFETY.md` and `docs/store/LISTING.md` for the declarations, data safety answers and listing text.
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
