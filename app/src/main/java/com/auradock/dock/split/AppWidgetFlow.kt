package com.auradock.dock.split

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent

/**
 * The part of adding an app widget that needs an Activity: the system's bind permission prompt (ACTION_APPWIDGET_BIND) and the widget's own
 * settings screen. One add at a time. The owner forwards its `onActivityResult` to [onActivityResult].
 *
 * Steps: allocate an id, bind it (asking if the system requires), configure it (if the widget has a settings screen), then hand the id back.
 * A step that is cancelled frees the id and reports null.
 */
class AppWidgetFlow(private val controller: AppWidgetController, private val host: AppWidgetHostLauncher) : AppWidgetAdder {
    constructor(activity: Activity, controller: AppWidgetController) : this(controller, ActivityHostLauncher(activity, controller))

    private enum class Step { BIND, CONFIGURE }

    private class Pending(val id: Int, val provider: ComponentName, val onResult: (Int?) -> Unit, var step: Step)

    private var pending: Pending? = null

    override fun add(provider: ComponentName, onResult: (Int?) -> Unit) {
        if (pending != null) return onResult(null) // one at a time
        val id = controller.allocateId() ?: return onResult(null)
        val p = Pending(id, provider, onResult, Step.BIND)
        pending = p
        if (controller.bind(id, provider)) afterBind(p) else host.askToBind(id, provider, REQUEST_BIND)
    }

    private fun afterBind(p: Pending) {
        if (controller.needsConfigure(p.id)) {
            p.step = Step.CONFIGURE
            host.configure(p.id, REQUEST_CONFIGURE)
        } else {
            finish(p, p.id)
        }
    }

    private fun finish(p: Pending, id: Int?) {
        pending = null
        if (id == null) controller.release(p.id)
        p.onResult(id)
    }

    /** Returns true when the result was this flow's (a request code of its own). */
    @Suppress("UNUSED_PARAMETER")
    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?): Boolean {
        val p = pending ?: return requestCode == REQUEST_BIND || requestCode == REQUEST_CONFIGURE
        when (requestCode) {
            REQUEST_BIND -> if (p.step == Step.BIND) { if (resultCode == Activity.RESULT_OK) afterBind(p) else finish(p, null) }
            REQUEST_CONFIGURE -> if (p.step == Step.CONFIGURE) finish(p, p.id.takeIf { resultCode == Activity.RESULT_OK })
            else -> return false
        }
        return true
    }

    companion object {
        const val REQUEST_BIND = 0x5801
        const val REQUEST_CONFIGURE = 0x5802
    }
}

/** What the flow asks the Activity to start. A seam so the flow's steps can be driven without a device. */
interface AppWidgetHostLauncher {
    fun askToBind(id: Int, provider: ComponentName, requestCode: Int)
    fun configure(id: Int, requestCode: Int)
}

private class ActivityHostLauncher(private val activity: Activity, private val controller: AppWidgetController) : AppWidgetHostLauncher {
    @Suppress("DEPRECATION") // the widget host API reports through onActivityResult
    override fun askToBind(id: Int, provider: ComponentName, requestCode: Int) {
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        activity.startActivityForResult(intent, requestCode)
    }

    override fun configure(id: Int, requestCode: Int) = controller.startConfigure(activity, id, requestCode)
}
