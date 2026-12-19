package com.auradock.ben.wake

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class WakeWordTest {
    @get:Rule val tmp = TemporaryFolder()

    private val docked = WakeHost(dockShowing = true, benOpen = false)

    @Test fun `it listens only with everything in place`() {
        assertTrue(WakeWordRules.shouldListen(true, true, true, listOf(docked)))
        assertFalse("off by default", WakeWordRules.shouldListen(false, true, true, listOf(docked)))
        assertFalse("no microphone permission", WakeWordRules.shouldListen(true, false, true, listOf(docked)))
        assertFalse("no speech files", WakeWordRules.shouldListen(true, true, false, listOf(docked)))
    }

    @Test fun `it never listens when no dock is on screen`() {
        assertFalse(WakeWordRules.shouldListen(true, true, true, emptyList()))
        assertFalse(WakeWordRules.shouldListen(true, true, true, listOf(WakeHost(dockShowing = false, benOpen = false))))
    }

    @Test fun `it lets go of the microphone while Ben's sheet is open`() {
        assertFalse(WakeWordRules.shouldListen(true, true, true, listOf(WakeHost(dockShowing = true, benOpen = true))))
        assertFalse(WakeWordRules.shouldListen(true, true, true, listOf(docked, WakeHost(dockShowing = false, benOpen = true))))
    }

    @Test fun `only the phrase hey ben counts`() {
        assertTrue(WakeWordListener.heard("""{ "partial" : "hey ben" }"""))
        assertTrue(WakeWordListener.heard("""{ "text" : "hey ben" }"""))
        assertFalse(WakeWordListener.heard("""{ "text" : "" }"""))
        assertFalse(WakeWordListener.heard("""{ "text" : "hey ben how are you" }"""))
        assertFalse(WakeWordListener.heard("""{ "partial" : "hey" }"""))
        assertFalse(WakeWordListener.heard("not json"))
    }

    @Test fun `the recogniser is given nothing but the phrase and unknown`() {
        assertEquals("[\"hey ben\", \"[unk]\"]", WakeWordListener.GRAMMAR)
    }

    @Test fun `the row says what is happening`() {
        assertEquals(HeyBenStatus.OFF, HeyBenStatus.of(false, true, WakeModelStatus.READY))
        assertEquals(HeyBenStatus.NEEDS_MIC, HeyBenStatus.of(true, false, WakeModelStatus.READY))
        assertEquals(HeyBenStatus.DOWNLOADING, HeyBenStatus.of(true, true, WakeModelStatus.DOWNLOADING))
        assertEquals(HeyBenStatus.FAILED, HeyBenStatus.of(true, true, WakeModelStatus.FAILED))
        assertEquals(HeyBenStatus.READY, HeyBenStatus.of(true, true, WakeModelStatus.READY))
    }

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { z -> entries.forEach { (name, text) -> z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray()); z.closeEntry() } }
        return bytes.toByteArray()
    }

    @Test fun `the model archive unpacks into its folder`() {
        val target = tmp.newFolder("t")
        WakeWordModel.unzip(zip("m/am/final.mdl" to "x", "m/README" to "y").inputStream(), target)
        assertEquals("x", target.resolve("m/am/final.mdl").readText())
    }

    @Test fun `an archive entry that climbs out of the folder is refused`() {
        val target = tmp.newFolder("t2")
        try {
            WakeWordModel.unzip(zip("../evil.txt" to "no").inputStream(), target)
            fail("should have refused")
        } catch (_: IllegalArgumentException) {
            assertFalse(target.parentFile!!.resolve("evil.txt").exists())
        }
    }
}
