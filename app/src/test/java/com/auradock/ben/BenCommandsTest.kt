package com.auradock.ben

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class BenCommandsTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private val now = ZonedDateTime.of(2026, 12, 20, 1, 30, 0, 0, zone).toInstant().toEpochMilli()

    private fun parse(name: String, vararg args: Pair<String, Any?>) = BenCommands.parse(name, mapOf(*args), now, zone)
    private fun command(name: String, vararg args: Pair<String, Any?>) = (parse(name, *args) as BenParse.Ok).command
    private fun refusal(name: String, vararg args: Pair<String, Any?>) = (parse(name, *args) as BenParse.Refused).reason

    @Test fun `each of the six functions turns into its command`() {
        assertEquals(BenCommand.CompleteTask("stretch"), command("completeTask", "taskTitle" to " stretch "))
        assertEquals(BenCommand.CallContact("Mum"), command("callContact", "name" to "Mum"))
        assertEquals(BenCommand.SwitchTemplate("Solar"), command("switchTemplate", "name" to "Solar"))
        assertEquals(BenCommand.StartTimer(25), command("startTimer", "minutes" to 25.0))
        assertEquals(BenCommand.SetAlarm(7, 30, "Gym"), command("setAlarm", "hour" to 7.0, "minute" to 30.0, "label" to "Gym"))
    }

    @Test fun `an alarm without a minute or a label is on the hour and unnamed`() {
        assertEquals(BenCommand.SetAlarm(6, 0, null), command("setAlarm", "hour" to 6.0))
    }

    @Test fun `a reminder time is read as the phone's local time`() {
        val expected = ZonedDateTime.of(2026, 12, 21, 9, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(BenCommand.CreateReminder("call the bank", expected), command("createReminder", "text" to "call the bank", "time" to "2026-12-21T09:00"))
    }

    @Test fun `a reminder in the past or with a bad time is refused`() {
        assertEquals(BenRefusal.TIME_PASSED, refusal("createReminder", "text" to "x", "time" to "2026-12-19T09:00"))
        assertEquals(BenRefusal.BAD_TIME, refusal("createReminder", "text" to "x", "time" to "tomorrow morning"))
    }

    @Test fun `lengths and clock values outside their range are refused`() {
        assertEquals(BenRefusal.BAD_LENGTH, refusal("startTimer", "minutes" to 0.0))
        assertEquals(BenRefusal.BAD_LENGTH, refusal("startTimer", "minutes" to 1441.0))
        assertEquals(BenRefusal.BAD_TIME, refusal("setAlarm", "hour" to 24.0))
        assertEquals(BenRefusal.BAD_TIME, refusal("setAlarm", "hour" to 7.0, "minute" to 60.0))
    }

    @Test fun `a missing or blank value is refused, a half minute too`() {
        assertEquals(BenRefusal.MISSING_VALUE, refusal("completeTask"))
        assertEquals(BenRefusal.MISSING_VALUE, refusal("callContact", "name" to "  "))
        assertEquals(BenRefusal.MISSING_VALUE, refusal("startTimer", "minutes" to 2.5))
    }

    @Test fun `a function Ben does not have is refused, so nothing unknown can run`() {
        assertEquals(BenRefusal.UNKNOWN_FUNCTION, refusal("deleteEverything"))
        assertEquals(BenRefusal.UNKNOWN_FUNCTION, refusal("placeCall", "number" to "112"))
        assertTrue(BenFunctionNames.CALL_CONTACT == "callContact")
    }
}
