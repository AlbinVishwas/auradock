package com.auradock.dock

import com.auradock.tasks.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Writes a tick from the dock in [scope], which belongs to the app and not to the screen, so a tick is saved even if the dock (or the
 * screensaver) leaves composition straight after it. [DockData] owns one.
 */
class TaskTicker(private val scope: CoroutineScope, private val repository: TaskRepository) {
    fun setDone(id: Long, done: Boolean) {
        scope.launch { repository.setDone(id, done) }
    }
}
