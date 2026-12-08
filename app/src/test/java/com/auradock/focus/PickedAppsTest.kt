package com.auradock.focus

import org.junit.Assert.assertEquals
import org.junit.Test

class PickedAppsTest {
    @Test
    fun `picking adds to the end`() = assertEquals(listOf("a", "b"), togglePick(listOf("a"), "b"))

    @Test
    fun `tapping a picked app un-picks it`() = assertEquals(listOf("b"), togglePick(listOf("a", "b"), "a"))

    @Test
    fun `any number of apps can be picked`() {
        val many = (1..20).map { "p$it" }
        assertEquals(many + "extra", togglePick(many, "extra"))
        assertEquals(many - "p7", togglePick(many, "p7"))
    }

    @Test
    fun `apps are listed once each, sorted by name ignoring capitals`() {
        val sorted = sortedUniqueApps(
            listOf(AppEntry("p.zeta", "zeta"), AppEntry("p.alpha", "Alpha"), AppEntry("p.alpha", "Alpha"), AppEntry("p.beta", "beta"))
        )
        assertEquals(listOf("Alpha", "beta", "zeta"), sorted.map { it.label })
    }
}
