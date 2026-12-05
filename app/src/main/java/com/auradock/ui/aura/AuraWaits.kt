package com.auradock.ui.aura

import com.auradock.ui.theme.AuraDockMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * One real wait the user is watching ("Bringing in your photos", "Setting up your dock"). [status] shows during the swirl; [result] is the
 * line left after the bloom; [success] is null while the wait is still going.
 */
data class AuraWait(val id: Long, val status: String, val result: String? = null, val success: Boolean? = null, val swirlMaxMs: Long? = null)

/**
 * The app's real waits, for the aura overlay the activity draws on top of everything. A wait shorter than
 * [AuraDockMotion.AuraWaitThreshold] shows nothing; past it the overlay plays the full sequence, and blooms only on success.
 * One wait at a time: a second one while the first is showing is simply not shown.
 */
class AuraWaits {
    private val _current = MutableStateFlow<AuraWait?>(null)
    val current: StateFlow<AuraWait?> = _current.asStateFlow()
    private var nextId = 1L
    private val lock = Any()

    /**
     * Runs [block] in [scope]. If it is still going after the threshold, the overlay shows [status]; when it ends, [resultOf] gives the result
     * line for a success (null: it failed, so no bloom). [onDone] gets the block's value.
     */
    fun <T> run(scope: CoroutineScope, status: String, resultOf: (T) -> String?, block: suspend () -> T, onDone: (T) -> Unit = {}) {
        val id: Long
        synchronized(lock) { id = nextId++ }
        var finished = false // guarded by lock
        scope.launch {
            delay(AuraDockMotion.AuraWaitThreshold)
            synchronized(lock) { if (!finished && _current.value == null) _current.value = AuraWait(id, status) }
        }
        scope.launch {
            val value = block()
            val result = runCatching { resultOf(value) }.getOrNull()
            synchronized(lock) {
                finished = true
                _current.value?.takeIf { it.id == id }?.let { _current.value = it.copy(result = result, success = result != null) }
            }
            onDone(value)
        }
    }

    /**
     * Like [run], but for something the user just started (starting Focus): the aura shows at once, with no threshold, and the swirl waits
     * at most [swirlMaxMs] for the result; past that it fades out as on a failure.
     */
    fun <T> runNow(scope: CoroutineScope, status: String, swirlMaxMs: Long, resultOf: (T) -> String?, block: suspend () -> T, onDone: (T) -> Unit = {}) {
        val id: Long
        synchronized(lock) {
            id = nextId++
            if (_current.value == null) _current.value = AuraWait(id, status, swirlMaxMs = swirlMaxMs)
        }
        scope.launch {
            val value = block()
            val result = runCatching { resultOf(value) }.getOrNull()
            synchronized(lock) {
                _current.value?.takeIf { it.id == id }?.let { _current.value = it.copy(result = result, success = result != null) }
            }
            onDone(value)
        }
    }

    /** The overlay has finished playing [id] (or could not play it): forget it. */
    fun clear(id: Long) {
        synchronized(lock) { if (_current.value?.id == id) _current.value = null }
    }

    companion object {
        /** The one the app uses. Tests make their own. */
        val app = AuraWaits()
    }
}
