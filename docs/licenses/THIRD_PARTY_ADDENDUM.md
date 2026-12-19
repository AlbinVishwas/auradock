# Third-party code and models added in 0.5.0

| Part | Used for | Licence | Notes |
|---|---|---|---|
| Firebase AI Logic (Firebase Android BoM libraries) | Ben's questions to Gemini | Apache 2.0 | The service itself is under Google's Gemini API and Firebase terms. No API key in the app: Firebase checks the app with App Check. |
| Firebase App Check (Play Integrity, debug provider) | Shows the request comes from a genuine AuraDock | Apache 2.0 | Debug provider is in the debug build only. |
| Vosk Android 0.3.75 (`com.alphacephei:vosk-android`) | "Hey Ben" word spotting on the phone | Apache 2.0, Alpha Cephei Inc | https://github.com/alphacep/vosk-api |
| Vosk model `vosk-model-small-en-us-0.15` | Speech files for "Hey Ben" | Apache 2.0, Copyright 2020 Alpha Cephei Inc | Not in the app or the repo: downloaded once when the user turns "Listen for Hey Ben" on, checked against SHA-256 `30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498`. |
| JNA 5.13 to 5.18 (`net.java.dev.jna:jna`) | Needed by Vosk | Apache 2.0 or LGPL 2.1, used under Apache 2.0 | |
| kotlinx.serialization (JSON) | Needed by Firebase AI Logic | Apache 2.0 | |

**Not used:** Picovoice Porcupine (its engine and models are proprietary and Picovoice states it has no plan for personal or non-commercial use; see `docs/specs/0.5.0/DECISIONS.md`) and openWakeWord (its ready-made models are CC BY-NC-SA, non-commercial).
