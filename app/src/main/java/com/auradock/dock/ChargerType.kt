package com.auradock.dock

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

/** How the phone is being charged when the dock opens. The dock remembers its page and face separately for each ([TemplateRepository]). */
enum class ChargerType(val code: String) {
    WIRED("wired"), WIRELESS("wireless");

    companion object {
        /** Not charging (or an unknown source) counts as wired: the dock opened by hand, off a stand, keeps the wired memory. */
        val default = WIRED
    }
}

/** The charger for a battery `EXTRA_PLUGGED` value: wireless is wireless; AC, USB, dock, none and anything unknown are wired. */
fun chargerTypeOf(plugged: Int): ChargerType =
    if (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0) ChargerType.WIRELESS else ChargerType.WIRED

/** Reads the charger from the sticky battery broadcast (no receiver is registered). */
fun currentChargerType(context: Context): ChargerType {
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    return chargerTypeOf(battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0)
}
