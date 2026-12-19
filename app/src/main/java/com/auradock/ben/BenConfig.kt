package com.auradock.ben

/**
 * Ben's one place for what can change without touching the logic (0.5.0).
 *
 * The model is named here and nowhere else. Gemini is reached through Firebase AI Logic (Gemini Developer API): there is no API key in the app or the
 * repository, and App Check (Play Integrity in release builds, the debug provider in debug builds) makes the backend answer only this app.
 */
object BenConfig {
    /** The Gemini model Ben talks to. Change it here. */
    const val MODEL = "gemini-3.5-flash-lite"

    /**
     * Asks the app may make to Gemini in one minute. The per-user rate limit is set in the Firebase console (20 a minute, DECISIONS.md); this is the
     * same figure on the phone, so a stuck button or a loop cannot hit the limit and Ben can say so kindly instead of showing an error.
     */
    const val MAX_ASKS_PER_MINUTE = 20

    /** How long the Undo card stays on the sheet after Ben ran something at once. */
    const val UNDO_MILLIS = 5_000L

    /** A sheet opened by voice ("Hey Ben") closes itself this long after Ben has answered, unless a card waits for a tap, so a bedside dock is not left covered. */
    const val VOICE_CLOSE_MILLIS = 10_000L

    /** The longest text sent to Gemini; what is said or typed beyond this is cut. Keeps one ask small and cheap. */
    const val MAX_ASK_CHARS = 400

    /** Longest wait for Gemini's answer before Ben says it could not reach it. */
    const val ASK_TIMEOUT_MILLIS = 20_000L
}
