package com.auradock.dock.notify

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.auradock.data.NotificationArrival
import com.auradock.ui.theme.AuraDockDockLayout
import com.auradock.ui.theme.AuraDockNotify
import java.util.Date

/** What the capsule says after the sender: the message when the user allowed message text, otherwise just the app's name. */
fun capsuleDetail(arrival: NotificationArrival, showText: Boolean): String {
    val text = arrival.content.trim()
    return if (showText && text.isNotEmpty()) text else arrival.appName
}

/**
 * A notification that just arrived, at the bottom of the dock: no pill, just a small glow in the app's blue that burns up from the bottom
 * edge, with one line on it in the Bold clock's face: the app's icon, the sender, the message (or the app's name when message text is off), and
 * the time. It fills the width so the glow runs edge to edge; the line stays within [AuraDockNotify.CapsuleMaxWidth]. No blur (burn-in, battery).
 */
@Composable
fun NotificationCapsule(arrival: NotificationArrival, showText: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val time = remember(arrival.postedAt) { DateFormat.getTimeFormat(context).format(Date(arrival.postedAt)) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(AuraDockNotify.CapsuleBurnHeight + AuraDockDockLayout.safeVertical)
            .background(Brush.verticalGradient(listOf(Color.Transparent, AuraDockNotify.CapsuleBurn.copy(alpha = AuraDockNotify.CapsuleBurnAlpha)))),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier.widthIn(max = AuraDockNotify.CapsuleMaxWidth).padding(bottom = AuraDockDockLayout.safeVertical + AuraDockNotify.CapsuleLift),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppChip(arrival.packageName, AuraDockNotify.CapsuleIcon, AuraDockNotify.ChipRing, label = arrival.appName)
            Text(
                arrival.title, style = AuraDockNotify.CapsuleNameStyle, color = AuraDockNotify.CapsuleName, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = AuraDockNotify.CapsuleGap).weight(1f, fill = false)
            )
            Text(
                capsuleDetail(arrival, showText), style = AuraDockNotify.CapsuleTextStyle, color = AuraDockNotify.CapsuleText, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = AuraDockNotify.CapsuleGap).weight(1f, fill = false)
            )
            Text(
                time, style = AuraDockNotify.CapsuleTextStyle, color = AuraDockNotify.CapsuleTime, maxLines = 1,
                modifier = Modifier.padding(start = AuraDockNotify.CapsuleGap)
            )
        }
    }
}
