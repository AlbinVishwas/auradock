# AuraDock privacy policy

**Effective date:** 20 December 2026 · **Version:** 1.4

## What AuraDock is

AuraDock turns your phone into a calm, useful clock and dashboard when it sits on a stand. It shows the time, weather, your tasks, your calendar, your notifications, incoming calls and your own photos, and it can switch on Do Not Disturb while the phone is docked.

## The short version

**Your tasks, messages, calls, photos, calendar and contacts stay on your phone. The one exception is what you choose to type or say to Ben.**

AuraDock sends a small amount of technical data to Open-Meteo for weather, Sentry for crash reports and PostHog for anonymous usage counts. If you use Ben, the words you type or say to him go to Google's Gemini. If you turn on "Hey Ben", the speech files are downloaded once from Vosk's host. The table below lists exactly what. You can turn off crash reports and usage analytics in Settings.

## Permissions, and why

Every permission is optional. AuraDock asks only when you use the feature, and still works if you say no.

| Permission | What it is used for |
|---|---|
| Calendar | Shows your upcoming events on the dock. Read only. Events never leave your phone. |
| Notification access | Shows notifications on the dock. You choose which apps. Message text is hidden unless you turn it on. Notification content never leaves your phone. |
| Notification access (calls) | While you are docked, an incoming call from your phone app shows full screen with the caller's name and photo, and Answer and Decline buttons that use your phone app's own buttons. If those cannot be used (for example on the screensaver), AuraDock asks once for permission to answer calls and then answers or ends the call through Android's call service. Mute and speaker use Android's audio settings. AuraDock does not record calls or keep any call details. |
| Do Not Disturb access | Switches Do Not Disturb on while you are docked, and puts it back when you leave. |
| Location (approximate) | Gets weather for where you are. Only an approximate position is used. |
| Notifications | Lets AuraDock show your task reminders. |
| Alarms and reminders | Lets task reminders go off at the exact minute, and again after a restart. |
| Contacts | For the VIP list, and so Ben can find who you mean when you ask him to call someone (names are looked up on the phone and are never sent to Ben's AI). For the VIP list: people who can always reach you while you are docked. Read lets you pick them. Write is asked only if you turn on "Let calls ring through", which marks a VIP as a favourite so Do Not Disturb lets them through, and puts it back afterwards. Names and numbers never leave your phone. |
| Photos (no permission) | You pick photos with Android's photo picker, which gives AuraDock only the photos you choose. AuraDock keeps its own copy inside the app, so it can show them on the dock. Photos never leave your phone. |
| Dock when idle (no permission) | If you turn it on, AuraDock opens the dock by itself after the time you pick with no touch, but only while AuraDock is open, held sideways and not charging. It uses the phone's motion sensor to see how it is held and the battery level, and shows the battery level on the dock. Nothing is stored or sent. |
| Light sensor (no permission) | Turns on the red night mode when the room is dark. The light reading is used at once and not stored. |
| Other apps' widgets | Lets you place widgets from your other apps on the dock. Each widget is drawn by the app it belongs to, under that app's own privacy policy. AuraDock does not read what a widget shows. |
| Voice (the mic button on the dock) | Opens your phone's own assistant (such as Google Assistant or Gemini). AuraDock does not listen, record or receive anything you say there. |
| Microphone (Ben, only when you use it) | Asked the first time you tap the mic in Ben's sheet, or turn on "Listen for Hey Ben". Your phone's speech recogniser turns what you say into text (on the phone when it can, otherwise by the phone's own speech service, under that service's policy). AuraDock sends only that text to Ben, never the sound, and stores no audio. |
| Listen for "Hey Ben" (off unless you turn it on) | Only while a dock is on screen and Ben's sheet is closed, the phone listens for the two words "Hey Ben" with open-source software that runs on the phone. It cannot write down anything else, keeps no audio and sends none. While it listens, Android shows AuraDock's "Listening" notification. It stops when the dock goes away. |
| Alarms in your clock app | When you confirm an alarm Ben suggests, AuraDock sends the time and label to your phone's clock app. |
| Dialer (no permission) | When you confirm a call Ben suggests, AuraDock opens your phone app with the number filled in. You press call yourself. AuraDock cannot place a call. |

## What we send, and to whom

| Service | What is sent | Why | Where |
|---|---|---|---|
| **Open-Meteo** (weather) | Your position rounded to two decimals (about 1 km). Open-Meteo also sees your IP address, as any website does. No account, no key. | To get the weather | Operated by OpenMeteo GmbH (Switzerland). Their server logs may contain the rounded coordinates and your IP address, and are deleted after 90 days. [Open-Meteo terms](https://open-meteo.com/en/terms) |
| **Android's city lookup** (Geocoder) | Your position rounded to two decimals, or a photo's saved location, also rounded to two decimals (about 1 km). No photo or file name is sent. | To show a city name for the weather, and, only if you turn on "Show locations" (off by default), the place a photo was taken, from the location saved in the photo. This is part of Android, not AuraDock. On most phones it is handled by Google. | Set by your phone |
| **Sentry** (crash reports) | Crashes and freezes, slow-screen and start-up timings, how many sessions ran without a crash, basic details about the phone (such as model, Android version, screen size, language and time zone) and the app version, and short codes about what the app was doing. No IP address is stored. No personal content. | To find and fix crashes | United States |
| **PostHog** (usage counts) | Anonymous events such as "task added" or "dock session ended", made of codes, counts and length buckets (like "5 to 15 minutes"). A random install number, and basic details about the phone that PostHog adds. No profile of you is built. Your IP address is discarded. The app also asks PostHog which features are switched on, and downloads its short feedback questions. If you answer one, what you type is sent to PostHog, so leave out anything personal. | To see which features are used | United States |
| **Gemini, through Firebase AI Logic** (Ben) | Only when you ask Ben something: the text you typed or said (up to 400 characters), the phone's local date and time, and Ben's fixed instructions. Not your tasks, contacts, calendar, notifications, photos or any audio. Firebase App Check (Play Integrity) also tells Google the request comes from a genuine copy of AuraDock on a genuine phone. | To understand what you asked and pick one of Ben's actions. The phone then does the action. | Google, under its Gemini API terms |
| **Vosk speech files** (only if you turn on "Hey Ben") | One download of about 40 MB, when you turn it on. The host sees your IP address, as any website does. Nothing else is sent. After that, listening needs no internet. | To get the speech files that recognise "Hey Ben" | Alpha Cephei Inc (alphacephei.com) |
| **Android backup** (Google) | Your tasks and settings, if you have Android backup turned on. | To bring them back on a new phone | Your Google account |

AuraDock sends nothing else. It contains no ads and no advertising SDKs. The only analytics it uses is PostHog, as described above.

## Ben and Google's free tier

Ben uses the free tier of Google's Gemini API. On that tier, Google may use what you type or say to Ben, and the replies, to provide and improve its products, including training its AI, and people at Google may read them. Google says it disconnects this data from the developer's account before people review it. Do not tell Ben anything private or sensitive. Google's terms: [Gemini API Additional Terms of Service](https://ai.google.dev/gemini-api/terms).

## What we never collect

- Message or notification content
- Caller names, numbers or photos
- Your photos
- Light sensor readings
- What other apps' widgets show, or what you say to your phone's own assistant
- Audio of any kind. Only the words you type or say to Ben are sent, as text
- Calendar events
- Contact names or numbers, or your VIP list (a name you say to Ben is part of the words he receives)
- Task or intention text (except words you type or say to Ben)
- Focus sessions and the event log
- Media you play (titles, artists)
- Screenshots, or what is on your screen
- Your name, email, account or advertising ID
- A precise location

All of this stays on your phone. Your tasks are also in your Android backup, only if you have backup on.

## Your choices

- **Share crash reports.** In Settings, turn it off and AuraDock stops sending crash data at once.
- **Share usage analytics.** In Settings, turn it off and AuraDock stops sending usage counts at once.
- **Permissions.** Take any permission away at any time in Android's system settings. The feature that needs it stops. The rest keeps working.
- **Backup.** Turn off Android backup in your phone's settings if you do not want your tasks backed up.
- **Uninstall.** Removing AuraDock deletes everything it stored on your phone.

## How long data is kept

- **Sentry:** 30 days, then it is deleted.
- **PostHog:** up to 12 months, then it is deleted.
- **Open-Meteo:** AuraDock does not keep anything there. Open-Meteo's server logs are deleted after 90 days (see its [terms](https://open-meteo.com/en/terms)).
- **On your phone:** kept until you delete it or uninstall AuraDock.
- **Android backup:** kept by Google under your Google account, until you delete it.

Because the usage data is anonymous, we cannot tell which events are yours. We cannot look them up or delete them one by one.

## Children

AuraDock is not directed at children under 13, and we do not knowingly collect data from them.

## Changes to this policy

If we change what AuraDock collects, we will update this page and its version and effective date, and describe the change in the app's release notes. Older versions are in the project's GitHub history.

## Contact

Questions about privacy: **albinvishwas7@gmail.com**
