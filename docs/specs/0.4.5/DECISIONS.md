# 0.4.5: decisions
- "Always focus" now also means Do Not Disturb for docks that open by themselves (what "Focus while docked" did); Ask and Just dock do not.
- Migration: an explicit "Always focus" or "Just dock" is kept. An existing install that never touched the old switch counts as on. A new install gets Ask.
- Solar's pictures (Home, grid, detail, onboarding) always show the dusk sky; the dock itself is unchanged, so by day it is still lime and teal.
- Existing installs that never picked a Bold colour have Coral written as their choice, so they keep it.
- A `perf` build type (release with R8, debug-signed, no Sentry or PostHog keys) was added for timing; it is never shipped.
- Home's blur-in entrance was removed rather than shortened.
- Tertiary is #B4C3DC (no scrim). To get links to 4.5:1 the aurora and sweep were darkened a little more (0.70-0.78, 0.70-0.75), so the aurora is slightly dimmer than the one Albin approved.
- Flow screenshots are scaled down to keep the repo small.
