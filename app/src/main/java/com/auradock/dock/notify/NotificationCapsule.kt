package com.auradock.dock.notify

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import com.auradock.data.NotificationArrival
import com.auradock.ui.theme.AuraDockNotify
import java.util.Date

/** What the capsule says after the sender: the message when the user allowed message text, otherwise just the app's name. */
fun capsuleDetail(arrival: NotificationArrival, showText: Boolean): String {
    val text = arrival.content.trim()
    return if (showText && text.isNotEmpty()) text else arrival.appName
}

/**
 * One slim glass capsule for a notification that just arrived: the app's icon, the sender, one line of the message (or the app's name when
 * message text is off), and the time on the right. A dark translucent fill with a hairline, no blur (burn-in, battery).
 */
@Composable
fun NotificationCapsule(arrival: NotificationArrival, showText: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val time = remember(arrival.postedAt) { DateFormat.getTimeFormat(context).format(Date(arrival.postedAt)) }
    val icon = rememberAppIcon(arrival.packageName)
    Row(
        modifier = modifier
            .widthIn(max = AuraDockNotify.CapsuleMaxWidth)
            .clip(CircleShape)
            .background(AuraDockNotify.CapsuleFill)
            .border(AuraDockNotify.CapsuleHairlineWidth, AuraDockNotify.CapsuleHairline, CircleShape)
            .padding(
                start = AuraDockNotify.CapsulePaddingStart,
                end = AuraDockNotify.CapsulePaddingEnd,
                top = AuraDockNotify.CapsulePaddingVertical,
                bottom = AuraDockNotify.CapsulePaddingVertical
            ),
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
