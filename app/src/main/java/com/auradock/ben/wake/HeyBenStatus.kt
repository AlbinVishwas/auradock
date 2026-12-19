package com.auradock.ben.wake

import androidx.annotation.StringRes
import com.auradock.R

/** What the "Listen for 'Hey Ben'" row says under its name. */
enum class HeyBenStatus(@StringRes val line: Int) {
    OFF(R.string.ben_wake_off),
    NEEDS_MIC(R.string.ben_wake_needs_mic),
    DOWNLOADING(R.string.ben_wake_downloading),
    FAILED(R.string.ben_wake_failed),
    READY(R.string.ben_wake_ready);

    companion object {
        /** The status for the switch [on], the microphone permission and the speech files. */
        fun of(on: Boolean, micAllowed: Boolean, model: WakeModelStatus): HeyBenStatus = when {
            !on -> OFF
            !micAllowed -> NEEDS_MIC
            model == WakeModelStatus.DOWNLOADING -> DOWNLOADING
            model == WakeModelStatus.FAILED -> FAILED
            model == WakeModelStatus.MISSING -> DOWNLOADING // about to start
            else -> READY
        }
    }
}
