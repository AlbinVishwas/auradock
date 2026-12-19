package com.auradock.ben

import com.auradock.dock.DockTemplate
import com.auradock.monitoring.Monitoring
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.type.FunctionCallingConfig
import com.google.firebase.ai.type.FunctionDeclaration
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.ToolConfig
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import java.io.IOException

/** What Gemini answered: a sentence, an action it picked, or a reason there was no answer. Text, never anything that ran. */
sealed interface BenAnswer {
    data class Say(val text: String) : BenAnswer
    data class Pick(val name: String, val args: Map<String, Any?>) : BenAnswer
    data class Failed(val why: BenFailure) : BenAnswer
}

enum class BenFailure { OFFLINE, SLOW, BUSY, BLOCKED, OTHER }

/** The one thing that talks to Gemini. A fake stands in for it in tests. [now] is the phone's local date and time as words. */
fun interface BenBrain {
    suspend fun ask(text: String, now: String): BenAnswer
}

/**
 * The six functions Gemini may pick from (0.5.0). Each has a plain description, because that is what the model reads to choose. Gemini fills in
 * the words; the app checks them ([BenCommands.parse]) and runs the action. To add one, see docs/specs/0.5.0/BEN_WALKTHROUGH.md.
 */
internal object BenFunctions {
    fun declarations(): List<FunctionDeclaration> = listOf(
        FunctionDeclaration(
            BenFunctionNames.COMPLETE_TASK,
            "Mark one of the user's tasks for today as done.",
            mapOf("taskTitle" to Schema.string("The task, in the user's own words."))
        ),
        FunctionDeclaration(
            BenFunctionNames.CREATE_REMINDER,
            "Remind the user of something at a time. The reminder rings as a notification at that time.",
            mapOf(
                "text" to Schema.string("What to be reminded of, short."),
                "time" to Schema.string("When, as local time in the form yyyy-MM-ddTHH:mm, worked out from the current time given.")
            )
        ),
        FunctionDeclaration(
            BenFunctionNames.SET_ALARM,
            "Set a wake-up alarm in the phone's clock app at a time of day.",
            mapOf(
                "hour" to Schema.integer("Hour, 0 to 23."),
                "minute" to Schema.integer("Minute, 0 to 59. Use 0 if not said."),
                "label" to Schema.string("A short name for the alarm, only if the user gave one.")
            ),
            optionalParameters = listOf("minute", "label")
        ),
        FunctionDeclaration(
            BenFunctionNames.CALL_CONTACT,
            "Start a call to a person in the user's contacts. The user confirms before it dials.",
            mapOf("name" to Schema.string("The person's name, as the user said it."))
        ),
        FunctionDeclaration(
            BenFunctionNames.SWITCH_TEMPLATE,
            "Change the dock's look to another template.",
            mapOf("name" to Schema.enumeration(DockTemplate.available.map { it.label }, "The template's name."))
        ),
        FunctionDeclaration(
            BenFunctionNames.START_TIMER,
            "Start a countdown timer on the dock.",
            mapOf("minutes" to Schema.integer("Length in whole minutes, 1 or more."))
        )
    )
}

/**
 * Gemini through Firebase AI Logic. One request per ask, no history: Gemini sees the words said or typed, the instruction, and the phone's local time,
 * and nothing else (not tasks, contacts, calendar or notifications). Audio is never sent; the phone turns speech into text first. The model's
 * answer is only ever *read*: a function call becomes a [BenAnswer.Pick] and the app runs it, so the app, not the model, says what happened.
 * Breadcrumbs carry codes only (`ben/ask_failed` with the kind), never what was asked.
 */
class GeminiBrain : BenBrain {
    override suspend fun ask(text: String, now: String): BenAnswer {
        return try {
            val model = FirebaseAI.getInstance(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = BenConfig.MODEL,
                generationConfig = generationConfig { temperature = 0.2f; maxOutputTokens = 160 },
                tools = listOf(Tool.functionDeclarations(BenFunctions.declarations())),
                toolConfig = ToolConfig(FunctionCallingConfig.auto()),
                systemInstruction = content { text(BenSystemPrompt.with(now)) }
            )
            val response = withTimeout(BenConfig.ASK_TIMEOUT_MILLIS) { model.generateContent(text.take(BenConfig.MAX_ASK_CHARS)) }
            val call = response.functionCalls.firstOrNull()
            when {
                call != null -> BenAnswer.Pick(call.name, call.args.mapValues { plain(it.value) })
                !response.text.isNullOrBlank() -> BenAnswer.Say(response.text!!.trim())
                else -> BenAnswer.Failed(BenFailure.OTHER)
            }
        } catch (_: TimeoutCancellationException) {
            failed(BenFailure.SLOW)
        } catch (e: IOException) {
            failed(BenFailure.OFFLINE)
        } catch (e: Exception) {
            failed(classify(e))
        }
    }

    private fun failed(why: BenFailure): BenAnswer {
        Monitoring.breadcrumb("ben", "ask_failed", "kind" to why)
        return BenAnswer.Failed(why)
    }

    /** Only the kind of failure is read, from the exception's class name: never its message, which could echo what was asked. */
    private fun classify(e: Exception): BenFailure {
        val name = generateSequence<Throwable>(e) { it.cause }.joinToString(" ") { it.javaClass.simpleName }
        android.util.Log.d("Ben", "ask failed: $name") // class names only; removed from release builds
        if (com.auradock.BuildConfig.DEBUG) android.util.Log.d("Ben", "server said: ${e.message?.take(300)}") // debug builds only, to see why Gemini refused
        return when {
            "Quota" in name || "RateLimit" in name -> BenFailure.BUSY
            e.message?.contains("ermission denied", ignoreCase = true) == true -> BenFailure.BLOCKED
            "ServiceDisabled" in name || "PermissionDenied" in name || "InvalidAPIKey" in name || "AppCheck" in name || "Unauthenticated" in name -> BenFailure.BLOCKED
            "UnknownHost" in name || "Connect" in name || "SocketTimeout" in name -> BenFailure.OFFLINE
            else -> BenFailure.OTHER
        }
    }

    private fun plain(value: JsonElement): Any? {
        val p = value as? JsonPrimitive ?: return null
        return if (p.isString) p.content else p.doubleOrNull ?: p.booleanOrNull
    }
}
