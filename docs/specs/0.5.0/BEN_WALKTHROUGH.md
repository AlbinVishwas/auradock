# How Ben works: function calling in AuraDock, in plain words

Ben is a small helper on a glass sheet. You type or say something, and Ben does one of six things or says what he can do. This file explains how, so you can change it.

## The idea in one paragraph

Gemini is good at understanding a sentence and bad at being trusted with your phone. So Gemini never *does* anything. We give it a short menu of six actions ("functions"). It reads what you said and answers with a choice from the menu plus the details ("startTimer, 25 minutes"). That is called **function calling**. The app then checks the details, and the app does the action. Every word you see on screen is written by the app, not by Gemini.

```
you type or say  ->  BenController.ask  ->  GeminiBrain.ask  ->  Gemini picks a function
                                                                        |
          what you see  <-  BenController.run  <-  BenCommands.parse  <-+
        (confirm card or undo card)        (the app checks it)
```

## Where each piece lives (all in `app/src/main/java/com/auradock/ben/`)

| Piece | File | What it does |
|---|---|---|
| The menu | `BenBrain.kt`, `BenFunctions.declarations()` | Six `FunctionDeclaration`s. Each has a name, a plain-English description (this is what Gemini reads to choose) and the details it must fill in. |
| The instructions | `BenSystemPrompt.kt` | Short, calm, one sentence, no emoji, never claim something is done. Has the phone's local time in it so "at 6" can become a real time. |
| The model and limits | `BenConfig.kt` | `MODEL = "gemini-3.5-flash-lite"` in one place, 20 asks a minute, 5 seconds of Undo, 400 characters. |
| The talk to Gemini | `BenBrain.kt`, `GeminiBrain` | Sends the text, gets back either a sentence or a chosen function. Turns every failure (offline, slow, busy, blocked) into one of five reasons. Nothing it returns has run. |
| The check | `BenCommand.kt`, `BenCommands.parse` | Turns "name plus details" into a typed `BenCommand`, or refuses it (a timer of 5000 minutes, a time in the past, a function that is not on the menu). Gemini's output is treated as untrusted text. |
| The decider | `BenController.kt` | Holds the sheet's state. `run` does the action; calls and alarms first show a **confirm card**, the rest run at once and show an **undo card**. |
| The hands | `AndroidBenHands.kt` | The real actions: tasks, alarm intent, contact lookup, dialer, templates, timer. The controller only sees the `BenHands` interface, so tests use a fake. |
| The words you see | `res/values/strings_v050.xml` (`ben_*`) | Every message. |
| The sheet | `ui/ben/BenSheet.kt` | The glass sheet, the cards, the avatar (`BenAvatar` is the one piece to swap for real artwork). |

## The six functions

| Function | Details Gemini fills in | What the app does | Safety |
|---|---|---|---|
| `completeTask` | `taskTitle` | Finds one of *today's* tasks that matches (fuzzy: "the milk one" finds "Buy milk"). Two or more close matches: a card asks which. | Runs at once, **Undo for 5 s** |
| `createReminder` | `text`, `time` | Adds a task with a time (the existing reminder and exact-alarm path). | Runs at once, **Undo for 5 s** |
| `setAlarm` | `hour`, `minute`, optional `label` | Sends it to the clock app (`ACTION_SET_ALARM`, no clock screen). | **Confirm card first**. Wording says "sent to your clock app" because Android does not tell us if it was kept. |
| `callContact` | `name` | Finds the contact on the phone, shows "Call Maya Chen?", then opens the dialer. | **Confirm card first**. Dialer only (`ACTION_DIAL`): AuraDock cannot place a call. |
| `switchTemplate` | `name` | Changes the dock look, fuzzy matched ("the solar one"). | Runs at once, **Undo for 5 s** |
| `startTimer` | `minutes` | The same timer as the dock's Timer button. | Runs at once, **Undo for 5 s** |

Anything else ("what's the weather"): Ben says in one short reply what he can do. The model is told to answer in one sentence and, when none of the six fits, to say so.

## What is sent to Gemini, and what is not

Sent: your text (up to 400 characters), the phone's local date and time, the fixed instructions, and the six declarations. Not sent: tasks, contacts, calendar, notifications, photos, and never any audio. Speech is turned into text by the phone first. When Gemini picks `completeTask`, the app looks at your tasks itself. The result of an action is never sent back to Gemini: one question, one answer, no memory between asks.

## Confirmation and undo

- **Confirm card** (`BenCard.Confirm`): used for the two things that reach outside AuraDock, a call and an alarm. Nothing happens until you tap the button. `BenController.confirm` then calls `doConfirmed`.
- **Undo card** (`BenCard.Undo`): used for the things that only change AuraDock. `offerUndo(message, action)` runs after the change, keeps the reverse action for `BenConfig.UNDO_MILLIS` (5 s), and drops it afterwards. Undo for a completed task marks it not done; for a reminder it deletes the task; for a template it puts the old one back; for a timer it cancels it.

## How to add a function (for example `snoozeAlarm`)

1. **Name.** Add `const val SNOOZE = "snooze"` to `BenFunctionNames` in `BenCommand.kt`.
2. **Declare.** Add a `FunctionDeclaration` to `BenFunctions.declarations()` in `BenBrain.kt`: the name, one plain sentence saying when to use it (this is the most important line: Gemini picks by reading it), and the details with a type each.
3. **Check.** Add a case in `BenCommands.parse` that reads the details and returns a new `BenCommand.Snooze(...)`, or a `BenParse.Refused` for nonsense. Add the new class to `sealed interface BenCommand`.
4. **Do.** Add the action to `BenHands` (interface in `BenHands.kt`, real version in `AndroidBenHands.kt`) and a branch in `BenController.run`. Decide: does it leave AuraDock? Then show a `BenCard.Confirm`. Does it only change AuraDock? Then `offerUndo`.
5. **Words.** Add the messages to `strings_v050.xml`, following `docs/copy/COPY_RULES.md`. Update `ben_intro` and `ben_cannot` so Ben still lists what he can do.
6. **Prompt.** If it needs a rule ("never snooze more than an hour"), add it to `BenSystemPrompt.kt`; put the real limit in `parse` too, because the prompt is a request and `parse` is the rule.
7. **Test.** Add cases to `BenCommandsTest` and `BenControllerTest` (a fake brain and fake hands make this quick; no phone needed).
8. **Privacy.** If it sends anything new to Gemini, or touches a new permission, update `PRIVACY.md`, `site/privacy/index.html`, `DATA_SAFETY.md` and `PLAY_DECLARATIONS.md`.

## Trying Ben without Gemini

The debug build has a fake brain, so you can test every card with no network (debug receiver, after the app is launched):

```bash
adb -s emulator-5554 shell am broadcast -a com.auradock.TEST_MEDIA -p com.auradock --es cmd ben_live
adb -s emulator-5554 shell am broadcast -a com.auradock.TEST_MEDIA -p com.auradock --es cmd ben_pick --es name startTimer --es args minutes=3
```

`ben_pick` makes the next ask answer with that function, as if Gemini had picked it. `ben_say` makes it answer with a sentence.
