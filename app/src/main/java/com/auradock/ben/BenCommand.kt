package com.auradock.ben

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

/**
 * What Gemini may ask the app to do, as the app understands it (0.5.0). Gemini only picks one of these and fills in the words; the app checks the
 * values here ([BenCommands.parse]) and runs the action itself. Nothing in this file touches Android.
 */
sealed interface BenCommand {
    data class CompleteTask(val taskTitle: String) : BenCommand
    data class CreateReminder(val text: String, val atMillis: Long) : BenCommand
    data class SetAlarm(val hour: Int, val minute: Int, val label: String?) : BenCommand
    data class CallContact(val name: String) : BenCommand
    data class SwitchTemplate(val name: String) : BenCommand
    data class StartTimer(val minutes: Int) : BenCommand
}

/** Why Gemini's call could not be used, so Ben can say one short, true thing about it. */
enum class BenRefusal { UNKNOWN_FUNCTION, MISSING_VALUE, BAD_TIME, TIME_PASSED, BAD_LENGTH }

sealed interface BenParse {
    data class Ok(val command: BenCommand) : BenParse
    data class Refused(val reason: BenRefusal) : BenParse
}

/** The function names Gemini is given. One place, so the declarations, the parser and the tests agree. */
object BenFunctionNames {
    const val COMPLETE_TASK = "completeTask"
    const val CREATE_REMINDER = "createReminder"
    const val SET_ALARM = "setAlarm"
    const val CALL_CONTACT = "callContact"
    const val SWITCH_TEMPLATE = "switchTemplate"
    const val START_TIMER = "startTimer"
}

object BenCommands {
    /** The timer lengths allowed, the same as the dock's own timer (1 minute to a day). */
    private const val MAX_MINUTES = 24 * 60

    /**
     * Turns a function call from Gemini into a [BenCommand], or says why not. [args] holds plain values (String, Number, Boolean): the model layer
     * converts Gemini's JSON first, so this stays testable. [nowMillis] and [zone] decide whether a reminder's time is still ahead.
     */
    fun parse(name: String, args: Map<String, Any?>, nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): BenParse {
        fun text(key: String): String? = (args[key] as? String)?.trim()?.takeIf { it.isNotEmpty() }
        fun number(key: String): Int? = when (val v = args[key]) {
            is Number -> v.toDouble().takeIf { it == Math.floor(it) && it.isFinite() }?.toInt()
            is String -> v.trim().toIntOrNull()
            else -> null
        }
        return when (name) {
            BenFunctionNames.COMPLETE_TASK -> text("taskTitle")?.let { ok(BenCommand.CompleteTask(it)) } ?: refuse(BenRefusal.MISSING_VALUE)
            BenFunctionNames.CALL_CONTACT -> text("name")?.let { ok(BenCommand.CallContact(it)) } ?: refuse(BenRefusal.MISSING_VALUE)
            BenFunctionNames.SWITCH_TEMPLATE -> text("name")?.let { ok(BenCommand.SwitchTemplate(it)) } ?: refuse(BenRefusal.MISSING_VALUE)
            BenFunctionNames.START_TIMER -> {
                val minutes = number("minutes") ?: return refuse(BenRefusal.MISSING_VALUE)
                if (minutes !in 1..MAX_MINUTES) refuse(BenRefusal.BAD_LENGTH) else ok(BenCommand.StartTimer(minutes))
            }
            BenFunctionNames.SET_ALARM -> {
                val hour = number("hour") ?: return refuse(BenRefusal.MISSING_VALUE)
                val minute = number("minute") ?: 0
                if (hour !in 0..23 || minute !in 0..59) refuse(BenRefusal.BAD_TIME) else ok(BenCommand.SetAlarm(hour, minute, text("label")))
            }
            BenFunctionNames.CREATE_REMINDER -> {
                val what = text("text") ?: return refuse(BenRefusal.MISSING_VALUE)
                val whenText = text("time") ?: return refuse(BenRefusal.MISSING_VALUE)
                val at = try {
                    LocalDateTime.parse(whenText.removeSuffix("Z").take(16)).atZone(zone).toInstant().toEpochMilli()
                } catch (_: DateTimeParseException) {
                    return refuse(BenRefusal.BAD_TIME)
                }
                if (at <= nowMillis) refuse(BenRefusal.TIME_PASSED) else ok(BenCommand.CreateReminder(what, at))
            }
            else -> refuse(BenRefusal.UNKNOWN_FUNCTION)
        }
    }

    private fun ok(command: BenCommand) = BenParse.Ok(command)
    private fun refuse(reason: BenRefusal) = BenParse.Refused(reason)
}
