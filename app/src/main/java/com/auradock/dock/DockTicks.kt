package com.auradock.dock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateSet
import com.auradock.ui.theme.AuraDockMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The tasks ticked on this dock in the last [holdMillis]: purely visual state, written at the moment of the tap (not when the database
 * re-emits), so the ticked row keeps its place from the very first frame instead of vanishing for one frame until the list catches up.
 * [ids] is observable. A second tick of the same task restarts its wait; un-ticking takes the id out at once.
 */
class DockTicks(private val scope: CoroutineScope, private val holdMillis: Long) {
    val ids: SnapshotStateSet<Long> = mutableStateSetOf()
    private val waits = mutableMapOf<Long, Job>()

    fun ticked(id: Long) {
        waits.remove(id)?.cancel()
        ids.add(id)
        waits[id] = scope.launch {
            delay(holdMillis)
            ids.remove(id)
            waits.remove(id)
        }
    }

    fun unticked(id: Long) {
        waits.remove(id)?.cancel()
        ids.remove(id)
    }
}

@Composable
fun rememberDockTicks(): DockTicks {
    val scope = rememberCoroutineScope()
    return remember(scope) { DockTicks(scope, AuraDockMotion.TaskSink.toLong()) }
}
