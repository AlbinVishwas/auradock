# Release notes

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
