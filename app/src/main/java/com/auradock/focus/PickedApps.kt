package com.auradock.focus

/** Picks or un-picks an app: tapping a picked app removes it; tapping an unpicked one adds it. There is no limit. */
fun togglePick(current: List<String>, packageName: String): List<String> =
    if (packageName in current) current - packageName else current + packageName
