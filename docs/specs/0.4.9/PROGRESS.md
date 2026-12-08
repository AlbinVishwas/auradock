# 0.4.9 (26): copy pass

| Step | State | Proof |
|---|---|---|
| Map and apply Edit and Remove rows | done | `COPY_MAP.md` |
| Terms and cross-area text | done | `COPY_MAP.md`, "Changes outside the CSV" |
| Privacy lines against code | done | `DECISIONS.md` |
| Screens at default and 1.3x | done | `ui/*_default.png`, `ui/*_13x.png` |
| Dock (landscape) | done | `ui/dock_capsule.png`, `ui/dock_timer_running.png`, `ui/dock_timer_done.png`, `ui/dock_menu_*.png` |
| Unit tests, lint, signed bundle | done | `testDebugUnitTest`, `lintDebug`, `bundleRelease` passed; `app-release.aab` verified with jarsigner |

## Limits of what was checked
- TalkBack was not run. Content descriptions were read from the accessibility tree (uiautomator) on Home, the Dock now sheet, Focus and the dock.
- Android lint's HardcodedText check covers XML only, not Compose. Only the strings this pass touched were moved to resources.
- Two `PluralsCandidate` warnings remain for "{n} silenced" and "{n} allowed", which read correctly for any count.
- Not reachable or not captured: undock summary card, onboarding pages, Split widget editor, dock Digital face, Focus sheet, dock explainer.
