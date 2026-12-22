# Ben setup: what you do once

The app has no Gemini key in it, and none should ever be added. Firebase checks each request with **App Check**.

## Firebase project

Project `auradock-739a1`, Android app `com.auradock`. `app/google-services.json` is git-ignored (the repo is public); keep your copy in `app/`. Without it the build still works and Ben answers "I am not available on this phone right now".

In the Firebase console: **Firebase AI Logic** is on with the **Gemini Developer API**, and the per-user rate limit is set to 20 requests a minute (the app also stops at 20 a minute by itself).

## App Check

- **Release builds** use Play Integrity. In the console, App Check, Apps, register the app with Play Integrity, and link the Play Console app. Turn on enforcement for Firebase AI Logic only after a Play-signed build has been seen working, or release users get blocked.
- **Debug builds** use the debug provider. The first Gemini ask on a new install prints a debug token in logcat under the tag `DebugAppCheckProvider`:

```bash
adb -s emulator-5554 logcat -d -s DebugAppCheckProvider
```

  Register that token in the console: App Check, the app, Manage debug tokens. Or:

```bash
firebase appcheck:debugtokens:create <token> --project auradock-739a1 --app <your app id>
```

  **Do not commit the token.** It lets anyone who has it act as your debug app. Each emulator or reinstall can print a new one.

The emulator's current token was printed during this build and is **not yet registered**, so live Gemini answers on the emulator were not verified. Until it is registered Ben shows "I am not available on this phone right now" (the server said "permission denied").

## Model

`gemini-3.5-flash-lite` is the constant `BenConfig.MODEL`. Change it there only.

## Checks before release

- Gemini tier. The policy (20 December 2026) says Ben uses the free tier. Google's terms (effective 23 March 2026) say only **Paid Services** may be used for apps made available to users in the EEA, Switzerland or the UK, that the API is for people 18 or older and not for apps likely to be used by under-18s, and not to submit personal information to the unpaid tier. Decide before any release; if you move to paid, change the policy section.
- Play Console: foreground service declaration (microphone) and the Data safety form (see `docs/store/DATA_SAFETY.md`, the 0.5.0 addendum).
