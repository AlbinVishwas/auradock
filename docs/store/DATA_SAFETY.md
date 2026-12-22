# Google Play Data safety: draft answers (AuraDock 0.4.9 (26))

Draft for the Play Console form. Built from the code, not from the docs. Anything marked **to check in Console** is a judgement call or depends on a setting I cannot see from the repo. I did not verify Play's rules against the live Console wording.

Read: `monitoring/`, `analytics/`, `weather/`, `PrivacyPolicy.kt`, `AndroidManifest.xml`, `res/xml/network_security_config.xml`, `docs/privacy/PRIVACY.md`, `docs/privacy/ANALYTICS.md`, and the live policy at https://albinvishwas.github.io/auradock/privacy/ (fetched 2026-12-04, HTTP 200, version 1.1, effective 12 November 2026).

## Every network call in the app

| # | Call | Host | Code |
|---|---|---|---|
| 1 | Weather | `https://api.open-meteo.com/v1/forecast` | `weather/OpenMeteo.kt` |
| 2 | Crash, ANR, trace and session reports | Sentry ingest, host from the DSN in `~/.auradock-signing/sentry.properties` (the audit doc lists `o4512402043895808.ingest.us.sentry.io`) | `monitoring/Monitoring.kt` |
| 3 | Usage events, lifecycle events, feature flags, surveys | PostHog, `BuildConfig.POSTHOG_HOST` (default `https://us.i.posthog.com`) | `analytics/Analytics.kt` |
| 4 | City name, and the place name of a photo | Android `Geocoder` (system service, not an AuraDock request; on most phones Google handles it) | `weather/CityLookup.kt`, `dock/photos/PhotosPage.kt` |
| 5 | Privacy policy page | Opens in the user's browser | `PrivacyPolicy.kt` |

No other `http(s)://`, `HttpURLConnection`, OkHttp or `URL(` use in `app/src/main`. No update check, no ads SDK, no Firebase, no Play services. `INTERNET` and `ACCESS_NETWORK_STATE` are the only network permissions. No `AD_ID` permission in the manifest. The merged release manifest of 0.4.0 (17) has 14 permissions, the same as 0.3.5; the full list is in `docs/privacy/PLAY_DECLARATIONS.md`.

All traffic is HTTPS only: `usesCleartextTraffic="false"` and `network_security_config.xml` sets `cleartextTrafficPermitted="false"` for the whole app. Even if a PostHog host were set to `http://`, Android would block it.

## New in the StandBy release (Builds 1–8)

Checked against the code on 9 December 2026. None of these adds a network call by AuraDock, a permission, or a Play data type, except the Geocoder note below.

| Feature | What it touches on the phone | Leaves the phone? | Form impact |
|---|---|---|---|
| Photos (`dock/photos/`) | Images the user picks with Android's photo picker (`PickMultipleVisualMedia`, images only; no `READ_MEDIA_*`, no `READ_EXTERNAL_STORAGE`, no `ACCESS_MEDIA_LOCATION`), copied into the app's own files and left out of backups. Read: EXIF orientation and, only with "Show photo places" on, the saved location. | No. The photos never leave. With "Show photo places" on (off by default), the photo's saved location goes to Android's `Geocoder` for a place name: the OS, not an AuraDock request, like the weather city lookup. Like weather, the position is rounded to 2 decimals (about 1 km) before the call (`lookUpPlace`, since 0.4.1). | None. Photos are processed on the phone only. **To check in Console:** Play's rule that on-device-only access is not "collection". |
| Incoming calls (Build 6) | The phone app's incoming-call notification, through the existing notification access: caller name, the photo the phone app attaches, and its Answer and Decline actions. Kept in memory while it rings. Answer and decline send the phone app's own notification `PendingIntent`s first; when those cannot be used (the screensaver) they go through `TelecomManager` with `ANSWER_PHONE_CALLS`, asked once on the call screen with a reason (0.5.0). Mute and speaker use `AudioManager` (`MODIFY_AUDIO_SETTINGS`, a normal permission). There is no `READ_PHONE_STATE`, `CALL_PHONE` or call-log permission. | No. Analytics get only `call_shown`, `call_answered`, `call_declined` with no properties. | None. Not "Phone number" or "Contacts" collection, because nothing leaves the phone. |
| Notification arrival (Build 6) | Sender name, app, the sender photo the app attaches, held in memory for the pop-up. | No. Analytics get only `notification_arrival_shown` and `notification_details_opened`. | None. |
| Red night mode (`dock/night/`) | The ambient light sensor (no permission), read only while a dock shows. Values are not stored. | No. | None. |
| Other apps' widgets (`dock/split/AppWidget*`) | Hosts widgets the user picks (`BIND_APPWIDGET` through the system's own consent dialog). Each widget draws itself; AuraDock does not read its content. The manifest `<queries>` lets the app list widget providers, launchable apps, the assistant and the calendar app. `QUERY_ALL_PACKAGES` is not declared. | No. Analytics get only the widget code `app_widget`. | None. **To check in Console:** Play's "installed apps" question is about collection; the list is used on the phone only. |
| Voice (`dock/menu/VoiceAssist.kt`) | Starts the phone's assistant with a system intent (`ASSIST`, `VOICE_COMMAND`, `WEB_SEARCH`). No `RECORD_AUDIO`, no audio. | No. | None. Not "Audio". |
| Live activities, timer, smart widgets | Local state only. The timer's end is an alarm on the same path as task reminders (exact when the user allowed it, otherwise inexact; no foreground service). When it ends it plays the alarm sound. | No. | None. |
| Next alarm on the Digital face | The clock app's next alarm time, read with `AlarmManager.getNextAlarmClock()`. No permission. | No. | None. |

The privacy policy (`docs/privacy/PRIVACY.md` and `site/privacy/index.html`) is at version 1.2 with these rows. The live page at the URL above still shows 1.1 until the site is redeployed.

## Summary table

| Flow | Play data type(s) | Collected / shared | Purpose | Encrypted in transit | Optional? | Ephemeral / retained | Deletion request |
|---|---|---|---|---|---|---|---|
| Open-Meteo weather | Approximate location | Collected. Shared: **to check in Console** (see below) | App functionality | Yes (HTTPS) | Optional. Needs the location permission; without it no request is made | Not stored by AuraDock off-phone. Open-Meteo logs: 90 days per our policy (not verified by me) | See "Deletion" |
| Sentry | Crash logs, Diagnostics (performance), Other app performance data; Device or other IDs: **to check in Console** | Collected. Not shared (service provider) | Analytics, App functionality (fixing crashes) | Yes (HTTPS) | Optional. Settings switch "Share crash reports", on by default | Retained. 30 days per our policy (a Sentry project setting, not in the repo) | See "Deletion" |
| PostHog events | App interactions; Device or other IDs (random install ID) | Collected. Not shared (service provider) | Analytics | Yes (HTTPS) | Optional. Settings switch "Share usage analytics", on by default | Retained. 12 months per our policy (a PostHog project setting, not in the repo) | See "Deletion" |
| PostHog survey answer | Other user-generated content | Collected. Not shared (service provider) | Analytics, App functionality (product feedback) | Yes (HTTPS) | Optional. User chooses to type and press send | Retained. Same project retention as events | See "Deletion" |
| PostHog feature flags | Device or other IDs (the same install ID is sent with the flag request) | Collected | App functionality (remote switches) | Yes (HTTPS) | Follows the analytics switch (opt-out stops it) | Not kept for its own sake | See "Deletion" |
| Android Geocoder | None from AuraDock | Not an AuraDock transfer | City name | System service | Needs location permission | Not kept | n/a |

## Sentry (crash reports and performance)

Code: `Monitoring.kt`, `Scrubber.kt`.

- Starts only in release builds, only if a DSN was compiled in, and only if "Share crash reports" is on. `BuildConfig.DEBUG` returns early (the only exception is the debug page's "Send test events", debug builds only).
- Turning the switch off calls `Sentry.close()` at once and sets an internal flag so breadcrumbs and traces are dropped.
- Options: `isSendDefaultPii = false`. No screenshot, no view hierarchy, no session replay. Network, user-interaction, system-event and app-component breadcrumbs are off. ANR reporting on. Release health (auto session tracking) on. Frame tracking (slow and frozen frames) on.
- Release is `com.auradock@<versionName>+<versionCode>`; environment is `production`.
- Traces: 20% sample in release.
- `Scrubber.scrubEvent` removes message, user, request, server name, logger, extras and the device name, drops exception messages unless they are our own validated codes, and keeps only tags starting `aura.` with code-shaped values. `scrubTransaction` removes user, request, extras, and http and db spans. Breadcrumbs outside a short safe list are dropped.
- Rate limit: 10 of one issue per hour per phone.
- Data that does go: stack traces (class and method names, from the R8 mapping), device model, Android version, app version, other Sentry device context (see mismatches), `aura.*` codes, timings, frame counts, session start and end.
- Install ID: the Sentry SDK keeps a random install ID for release-health sessions. `scrubEvent` clears the user on events, but sessions are not passed through `beforeSend`. **To check in Console / Sentry:** whether a random ID reaches Sentry. Tick "Device or other IDs" if unsure.
- IP address: not sent by the SDK (`sendDefaultPii` off). The Sentry project setting "Prevent storing of IP addresses" is not in the repo. **To check in Sentry.**

Play types: Crash logs; Diagnostics; Other app performance data. Purpose: Analytics (and App functionality). Not shared: Sentry processes it for us.

## PostHog (usage analytics, flags, surveys)

Code: `Analytics.kt`, `AnalyticsScrubber.kt`, `AnalyticsEvents.kt`, `FeatureFlags.kt`, `SurveyBridge.kt`, `docs/privacy/ANALYTICS.md`.

- Config: `personProfiles = NEVER`, session replay off, exception autocapture off, screen-view capture off, deep-link capture off, `sendFeatureFlagEvent = false`. App lifecycle events on (Application Installed, Updated, Opened, Backgrounded). Flush every 20 events or 60 s, and when the app goes to the background.
- Distinct ID: not set by the app, so the PostHog SDK uses its own random anonymous ID. No user ID, email or name is ever passed (`identify` is not called).
- Debug builds send nothing unless switched on by a debug broadcast, then `$environment = dev`.
- Switch: "Share usage analytics" (default on). Off calls `PostHog.optOut()` at once; `optOut` is also set at start if the saved value is off.
- Allow-list: `AnalyticsScrubber` accepts only 24 named events (`onboarding_step`, `permission_granted`, `permission_skipped`, `screensaver_set`, `first_dock`, `template_changed`, `template_interest`, `session_start`, `session_end`, `task_added`, `task_done`, `intention_set`, `intention_done`, `shutdown_used`, `focus_undone`, `reminder_fired`, `widget_added`, `widget_removed`, `widget_reordered`, `call_shown`, `call_answered`, `call_declined`, `notification_arrival_shown`, `notification_details_opened`). The last five carry no properties. Properties are fixed codes, booleans, counts, or duration buckets. No typed text can pass.
- Not covered by the allow-list: PostHog's own lifecycle events and the properties its SDK adds to every event (app version and build, OS name and version, device model, manufacturer, locale, timezone, screen size, network type). See mismatches.
- Feature flags: `FeatureFlags.kt` reads four flags from PostHog. The flag request carries the same anonymous ID. Flags default to ON if they cannot be read.
- Surveys: `surveys = true`. PostHog downloads active surveys. `SurveyBridge` shows only a single free-text question, on the dashboard only (never on the dock), after 7 days of use. **The answer is text the user types, sent to PostHog as a survey response. It does not go through `AnalyticsScrubber`.** Whatever the user writes (a name, an email, anything) is stored in PostHog. Dismissing sends a "survey dismissed" event.
- IP address: the app does not set anything. Both the policy ("Your IP address is discarded") and `ANALYTICS.md` depend on "Discard client IP data" being on in the PostHog project. **To check in PostHog.** If it is off, PostHog stores the IP and derives country and city.

Play types: App interactions; Device or other IDs (anonymous install ID, **to check in Console**); Other user-generated content (survey answers). Not "In-app search history", not "Other actions" (nothing free-form). Purpose: Analytics; the survey also fits App functionality or Developer communications (**to check in Console** which fits best). Not shared: PostHog processes it for us.

## Open-Meteo (weather)

Code: `OpenMeteo.kt`, `WeatherRepository.kt`, `LocationProvider.kt`, `CityLookup.kt`.

- URL: `https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto`. GET over HTTPS, no key, no account, no cookies, no custom headers set in code.
- Precision: latitude and longitude are rounded to 2 decimals (about 1 km) in `roundedCoordinate` before the URL is built. Only `ACCESS_COARSE_LOCATION` is requested; there is no fine-location permission.
- Frequency: no background work. `refreshIfStale()` runs when the app or dock becomes visible, and only fetches if the cached weather is 30 minutes old or more, location permission is granted, and the last failure was over 60 s ago. In a long dock session this is about 2 requests an hour at most.
- Other things Open-Meteo sees: the phone's IP address (any HTTPS request), and the default Android `User-Agent` header.
- Stored on the phone: temperature, code, city, time, and the rounded coordinates (`auradock_weather` prefs). Not in the backup rules.
- Geocoder: the same rounded coordinates go to Android's `Geocoder`, only when the area changed by more than 0.1 degree. This is the OS, not an AuraDock request. **To check in Console:** it is normally not declared as the app's data collection.
- Photo places use the same Geocoder, with the photo's saved position rounded to 2 decimals (since 0.4.1). Only with "Show locations" on, off by default.
- Sentry gets only the code `weather.fetch_failed` or `geocoder.failed` (10% sample), never coordinates.

Play type: Approximate location. Purpose: App functionality. Sharing: Open-Meteo is a weather provider that receives the user's position to answer the request, and it keeps its own server logs under its own terms. Whether that counts as a "service provider processing on your behalf" or as sharing is **to check in Console**. The cautious answer is "shared, App functionality".

## Deletion

Play asks whether users can request deletion. As built:

- Uninstalling removes everything on the phone.
- Off-phone data (Sentry, PostHog) is tied to a random ID the user cannot see. There is no in-app "delete my data" or "reset ID". The policy says "we cannot look them up or delete them one by one".
- The user can stop future sending with the two switches. Existing data stays until retention ends.
- Survey answers carry the same anonymous ID, so they cannot be found by the user's name or email either.
- So the honest answer is "No, users cannot request deletion" unless a contact route is added. Play's rules on this for anonymous data are **to check in Console**. Options that would let us say yes: a "Reset analytics ID" button, or a stated email route (the policy lists an email, but it says deletion is not possible).

## Mismatches

Between code, `docs/privacy/PRIVACY.md` and the live policy. The live policy and `PRIVACY.md` are word-for-word the same (version 1.1, 12 November 2026), so every item below applies to both unless stated.

1. **Fixed in policy 1.3 (9 December 2026): survey answers are now mentioned.** Code sends free text the user types to PostHog (`SurveyBridge.send`). The policy says PostHog gets "anonymous events ... made of codes, counts and length buckets", and "AuraDock sends nothing else". The "What we never collect" list does not say a survey answer can contain anything. Needs a sentence.
2. **Fixed in policy 1.3: PostHog feature-flag and survey fetches are now mentioned.** The policy lists events only. The app also sends a flag request (anonymous ID plus SDK device properties) and downloads surveys.
3. **IP discard is not enforced by code.** The policy says "Your IP address is discarded" (PostHog) and "No IP address is stored" (Sentry). Both are server-side project settings (`ANALYTICS.md` says to turn on "Discard client IP data"; `CLAUDE.md` lists Sentry settings "set once"). Confirm both in the dashboards before submitting.
4. **Retention periods (Sentry 30 days, PostHog 12 months) are not in the repo.** Confirm in both projects. The Open-Meteo 90-day log claim is the policy's own and I did not check Open-Meteo's terms.
5. **"A random install number" is only said for PostHog.** Sentry release health sessions may also carry a random install ID. Not mentioned. **To check in Sentry.**
6. **Fixed in policy 1.3 (now "basic details about the phone"). Was: device details narrower in the policy than in the SDKs.** The policy says "phone model, Android version, app version". Sentry's Android SDK also adds other device context (for example memory, storage, battery, orientation, locale, timezone, screen size, whether the phone is online). The PostHog SDK adds locale, timezone, screen size and network type. The scrubber only removes the device name. Either widen the policy line ("basic device details") or trim the context.
7. **Fixed in policy 1.3. Was: release health (session tracking) is on** but the policy lists only crashes, freezes and timings.
8. **Both switches are on by default.** The policy says "You can turn off" (true) but the first run sends before the user has seen the switch. Whether Play or the EU needs opt-in first is **to check in Console**.
9. **Fixed in policy 1.3 (now "no advertising SDKs"). Was: policy says it "contains no ... tracking SDKs".** PostHog is a product analytics SDK. The sentence is true for ad tracking, but it can read as a contradiction next to the PostHog row. Reword.
10. **Deletion:** the policy says deletion is not possible. The Play form needs a yes or no (see "Deletion").
11. **Minor:** the `AnalyticsEvents.kt` header still says events are recorded locally "if analytics is ever added" (stale comment, not user-facing).
12. **Not a mismatch:** location. The policy already says rounded coordinates go to Open-Meteo and Geocoder, and "A precise location" is never collected. Code matches (2 decimals, coarse permission only).

## What to tick in the form (summary)

Does the app collect or share user data: Yes.

| Play category | Data type | Collected | Shared |
|---|---|---|---|
| Location | Approximate location | Yes | **To check in Console** (cautious: Yes) |
| App activity | App interactions | Yes | No |
| App activity | Other user-generated content (survey answers) | Yes | No |
| App info and performance | Crash logs | Yes | No |
| App info and performance | Diagnostics | Yes | No |
| App info and performance | Other app performance data | Yes | No |
| Device or other IDs | Device or other IDs | Yes (**to check in Console**) | No |

Not collected: name, email, user IDs (account), address, phone number, race, political or religious beliefs, sexual orientation, financial info, health, messages (SMS, emails, other in-app messages), photos, videos, audio, files, calendar, contacts, web browsing, installed apps, precise location (**to check in Console** for the photo-places Geocoder call), advertising ID. The app reads calendar, contacts, notifications (including call and arrival details), photos the user picks, and the list of apps and widgets on the phone, but none of it leaves the phone (checked in `Scrubber.kt` and `AnalyticsScrubber.kt`). The photo position and the weather position go to the OS or Open-Meteo as described above.

Security practices: data encrypted in transit: Yes (HTTPS only, cleartext blocked app-wide). Users can request deletion: see "Deletion". Independent security review: not claimed here (there is `docs/privacy/SECURITY_REVIEW.md`; **to check in Console** whether it qualifies).


## 0.5.0 addendum: Ben (Gemini), "Hey Ben", microphone and alarms

**This supersedes lines above that say "no Firebase", "no Play services", "No `RECORD_AUDIO`" or list four network calls.** Checked against the code on 20 December 2026 (not yet against a Console form).

New network calls, all HTTPS:

| # | Call | Host | Code |
|---|---|---|---|
| 6 | Ben's question (text only) | Gemini Developer API through Firebase AI Logic, model `gemini-3.5-flash-lite` | `ben/BenBrain.kt` (`GeminiBrain`) |
| 7 | App Check token (Play Integrity in release, debug provider in debug builds) | Firebase App Check | `ben/BenBackend.kt`, `src/release/.../AppCheckProviders.kt` |
| 8 | "Hey Ben" speech files, once, when the user turns it on | `alphacephei.com` (Vosk small English model, SHA-256 checked) | `ben/wake/WakeWordModel.kt` |

What goes to Gemini (call 6): the text the user typed or said (at most 400 characters), the phone's local date and time, and Ben's fixed instructions. Never tasks, contacts, calendar, notifications, photos or audio. Ben's reply is a choice of one of six functions; the phone runs it and writes all the words the user sees. Firebase and App Check also use a Firebase installation ID and a device attestation (Play Integrity verdict) to decide whether to answer.

| Feature | What it touches on the phone | Leaves the phone? | Form impact |
|---|---|---|---|
| Typed or spoken question to Ben | The text only | **Yes, as text to Google (Gemini).** | User-generated content sent to a third party: to check in Console. Audio is not sent. |
| Speech to text (mic button in Ben's sheet) | Android `SpeechRecognizer`, on-device recogniser on Android 13+ when available, otherwise the phone's own recognition service. AuraDock never receives or stores the sound. | Not by AuraDock. The phone's recognition service may send audio under its own policy. | Do not tick "Audio" as collected by the app: to check in Console, and say so in the policy (it does). |
| "Hey Ben" (off by default) | `RECORD_AUDIO`, foreground service type `microphone`, only while a dock is on screen and Ben's sheet is closed. Vosk with the grammar "hey ben" or unknown; audio is held in a small buffer and dropped. | No. | Not "Audio" (processed on the phone, not collected, not sent). Needs the Play foreground-service declaration (microphone): see `PLAY_DECLARATIONS.md`. |
| Calling | `ACTION_DIAL` only. No `CALL_PHONE`. Contacts are read (existing `READ_CONTACTS`) on the phone to find the name. | No. | None. |
| Alarm | `AlarmClock.ACTION_SET_ALARM` with `EXTRA_SKIP_UI`; permission `com.android.alarm.permission.SET_ALARM`. | No. | None. |

Rows to add in the form summary: **App activity, Other user-generated content (text sent to Ben): Collected: Yes (processed by Google, not stored by AuraDock); Shared: to check in Console (cautious: Yes, service provider). Device or other IDs: already Yes.** Ask the owner to confirm in the Console, and to check which Gemini API tier is billed: on the free tier Google may use prompts to improve its products, which the policy says since 20 December 2026 (section "Ben and Google's free tier").
