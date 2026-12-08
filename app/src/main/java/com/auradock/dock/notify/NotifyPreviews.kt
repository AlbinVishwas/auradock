package com.auradock.dock.notify

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.auradock.ui.theme.AuraDockDockLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.auradock.data.IncomingCall
import com.auradock.data.NotificationArrival
import com.auradock.data.NotificationItem
import com.auradock.dock.NotificationStrip
import com.auradock.ui.preview.PreviewLandscape
import com.auradock.ui.preview.PreviewPortrait
import com.auradock.ui.theme.AuraDockColors
import com.auradock.ui.theme.AuraDockNotify
import com.auradock.ui.theme.AuraDockTheme

// Sample data only: previews never show a real message, name or number.
private val sampleArrival = NotificationArrival(
    key = "preview", packageName = "com.example.chat", appName = "Chat", title = "Sam Example",
    content = "Sample message text for the preview. It runs long enough to show how the details view wraps and stops at five lines.",
    postedAt = 0L
)
private val sampleCall = IncomingCall(key = "call", packageName = "com.example.dialer", callerName = "Sam Example", subtitle = "Calling mobile…")
private val sampleItems = listOf(
    NotificationItem("a", "com.example.chat", "Chat", "Sam Example", "Sample text", 3),
    NotificationItem("b", "com.example.mail", "Mail", "Alex Sample", "Sample text", 2),
    NotificationItem("c", "com.example.team", "Team", "Jo Placeholder", "Sample text", 1)
)

@Composable
private fun Stage(content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) = AuraDockTheme {
    Box(Modifier.fillMaxSize().background(AuraDockColors.Background)) { content() }
}

/** The arrival capsule at the bottom of the dock, message text off. */
@PreviewLandscape @Composable private fun ArrivalFull() = Stage {
    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = AuraDockDockLayout.safeVertical)) { NotificationCapsule(sampleArrival, showText = false) }
}

/** The arrival capsule with message text allowed. */
@PreviewLandscape @Composable private fun ArrivalWithText() = Stage {
    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = AuraDockDockLayout.safeVertical)) { NotificationCapsule(sampleArrival, showText = true) }
}

/** The details view with message text allowed. */
@PreviewLandscape @Composable private fun ArrivalDetailsText() = Stage { ArrivalDetails(sampleArrival, showText = true, accent = AuraDockColors.Coral, onOpen = {}, onClose = {}) }

/** The details view with no message text (empty): who, and Open. */
@PreviewLandscape @Composable private fun ArrivalDetailsEmpty() =
    Stage { ArrivalDetails(sampleArrival.copy(content = ""), showText = true, accent = AuraDockColors.Coral, onOpen = {}, onClose = {}) }

@PreviewPortrait @Composable private fun ArrivalDetailsPortrait() = Stage { ArrivalDetails(sampleArrival, showText = true, accent = AuraDockColors.Coral, onOpen = {}, onClose = {}) }

/** The strip: three chips, "+N", the counts. */
@PreviewLandscape @Composable private fun StripFull() = Stage {
    NotificationStrip(sampleItems, showText = false, caption = "2 silenced · 3 allowed", modifier = Modifier.align(Alignment.BottomCenter))
}

/** The strip with only the counts (no notifications). */
@PreviewLandscape @Composable private fun StripEmpty() = Stage {
    NotificationStrip(emptyList(), showText = false, caption = "4 silenced · 0 allowed", modifier = Modifier.align(Alignment.BottomCenter))
}

/** The call screen with no photo: the accent gradient and the initial. */
@PreviewLandscape @Composable private fun CallFull() = Stage { IncomingCallScreen(sampleCall, AuraDockColors.Coral, onAnswer = {}, onDecline = {}) }

@PreviewPortrait @Composable private fun CallPortrait() = Stage { IncomingCallScreen(sampleCall, AuraDockColors.Coral, onAnswer = {}, onDecline = {}) }

/** The call with the phone app's default subtitle. */
@PreviewLandscape @Composable private fun CallNoSubtitle() =
    Stage { IncomingCallScreen(sampleCall.copy(subtitle = com.auradock.data.DEFAULT_CALL_SUBTITLE), AuraDockColors.Coral, onAnswer = {}, onDecline = {}) }

/** The minimised call pill. */
@PreviewLandscape @Composable private fun CallMinimised() = Stage { CallPill("Sam Example", onClick = {}, modifier = Modifier.align(Alignment.TopCenter)) }
