# 0.4.9 decisions

## Where the proposed text was not applied as written
- **#305 "End Focus"**: the X on the dock's live bar only hides Focus there and the session goes on, so it is read as "Remove Focus from the dock". The long-press menu's "End Focus" does end it.
- **#280 "Alarm {time}"**: read aloud only. The clock face keeps the icon and the time.
- **#274**: for notification access the sheet reads "Needs notification access".
- Labels only. Stored values, keys and the "Focus when docked" migration are unchanged.

## Privacy lines, checked against the code
| # | Result |
|---|---|
| 183, 202, 255, 257 | True as written. |
| 187 | Applied as proposed. With "Show locations" on (off by default), the photo's saved position, rounded to 2 decimals (about 1 km), and the locale go to Android's `Geocoder`, which on most phones is Google. No photo or file name is sent. |
| 261 | True. The same rounded position also goes to the Geocoder for the city name. |
| 204 | Not fully true: a typed survey answer goes to PostHog. Now "Helps improve AuraDock. Never your tasks or messages." |
| 267 | Not fully true: "ring through" marks VIPs as favourites, which can sync with the user's account. Now "Pick who can call you during Focus. AuraDock never sends your contacts." |
| 272 | "Nothing leaves this phone." is not true as a blanket claim and was never on screen. Deleted. |

IP discard and retention periods are dashboard settings and cannot be confirmed from code.

## Documents that do not match (listed, not edited)
- `docs/privacy/PLAY_DECLARATIONS.md` (about lines 37-38) says photo places are not rounded; they are since 0.4.1. Its header is still 0.4.0 (17).
- `docs/privacy/PRIVACY.md` and `site/privacy/index.html`: the Geocoder row does not say a photo's location is rounded; survey answers and feature-flag and survey fetches are not mentioned.
- All three and `docs/store/DATA_SAFETY.md` say "Show photo places"; the switch is now "Show locations". The policy and declarations say "ring through"; the switch is "Let calls ring through".
- `docs/store/DATA_SAFETY.md`: header says 0.4.0 (17) and 14 permissions (now 11); the timer row says no alarm permission (stale since 0.4.2). Its own "Mismatches" list is still open.

## Reads oddly in place (shipped as proposed)
- #247 "This takes about a minute." sits under "Set screen timeout" and can read as if the setting takes a minute.
- #153 the row says "Permissions"; the page is titled "Setup and permissions" (#208 Keep).
- #99 no longer says where the switch is.
- #170 the row says "Apps"; its picker says "Choose apps".
- #295 shows "0 min focused" when a session starts.
- #358 (Keep) "Timer done" notification says "timer" twice.
- #34 the summary card has no "let through" figure, so it shows focused, tasks done and silenced.

## After the copy pass: notification capsule and privacy documents
- The arrival capsule has no pill any more. A small glow in the face's colour (88 dp tall, 34% at the bottom edge) burns up from the bottom edge; on it sit the app's own icon, the sender, the message (or the app's name) and the time, in Nunito (the Bold clock's face). The counts caption ("{n} silenced · {n} allowed") was removed from the dock; the undock summary card and the Focus screen still show the counts. Screenshot: `ui/dock_notification_burn.png`.
- "The app's hero font" was read as the Bold clock's Nunito. Say so if another face was meant.
- The glow shows only with the arrival (4 s), not all the time, so no pixel stays lit.
- Privacy policy is now version 1.3 (9 December 2026) in `docs/privacy/PRIVACY.md` and `site/privacy/index.html`. Fixed: photo location rounding, survey answers, feature-flag and survey downloads, session counts, wider device details, "no tracking SDKs" wording, switch names. Declarations and Data safety updated to 0.4.9 (26). Not fixable from code and still open: IP discard and retention settings in Sentry and PostHog, deletion answer, opt-in-first question.
- The counts caption was removed from the dock at the owner's request (undock card and Focus screen keep the counts). The capsule sits back at the bottom edge.
- The Bold clock is larger: it may fill 93% of the safe width and height (was 90% and 80%), and Bold's safe margins are 12 dp at the sides and 10 dp above and below (were 40 and 24). Screenshot: `ui/dock_bold_large.png`. The burn-in drift is on top of the margins.
