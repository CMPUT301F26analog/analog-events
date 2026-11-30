package com.example.birchbark.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.StatusChip
import com.example.birchbark.util.Time
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// See #118 in LLM.md

/**
 * Labels for a chat-style notification feed: which day a message belongs to
 * and the time it was sent. Pure logic, so it can be unit tested.
 */
object FeedDays {

    /**
     * @param millis when the message was sent (epoch ms).
     * @param today the current day.
     * @param zone the time zone to read the day in.
     * @return "Today", "Yesterday", or a date like "Nov 20, 2026".
     */
    fun dayLabel(millis: Long, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): String {
        return when (val day = Time.toLocalDate(millis, zone)) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> Time.format(day)
        }
    }

    /**
     * @param millis when the message was sent (epoch ms).
     * @param zone the time zone to read the time in.
     * @return the time like "3:05 PM".
     */
    fun timeLabel(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
            .format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
    }

    /**
     * Groups messages by the day they were sent, keeping their order.
     *
     * @param items the messages, already sorted.
     * @param millisOf when each one was sent.
     * @param zone the time zone to read the day in.
     * @return each day with its messages, in the same order as [items].
     */
    fun <T> byDay(items: List<T>, millisOf: (T) -> Long, zone: ZoneId = ZoneId.systemDefault()): List<Pair<LocalDate, List<T>>> {
        return items.groupBy { Time.toLocalDate(millisOf(it), zone) }.toList()
    }
}

/**
 * A centered day label between groups of messages, like a messaging app.
 *
 * @param label the day, from [FeedDays.dayLabel].
 */
@Composable
fun DaySeparator(label: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        StatusChip(label)
    }
}

/**
 * One message bubble. Received messages sit on the left in teal; ones the
 * owner sent sit on the right in gold, like a messaging app.
 *
 * @param fromMe true for messages this user sent.
 * @param header small line above the title, like the type or the lottery.
 * @param title the message's title.
 * @param body the message text.
 * @param footer small line under the text, like who it went to.
 * @param time when it was sent, from [FeedDays.timeLabel].
 * @param unread shows a gold dot until the message is opened.
 * @param modifier modifier from the parent layout (tests add a testTag here).
 * @param onClick called when the bubble is tapped, or null if it can't be.
 */
@Composable
fun MessageBubble(
    fromMe: Boolean,
    header: String?,
    title: String,
    body: String,
    footer: String?,
    time: String,
    unread: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val background = if (fromMe) BirchBarkColors.Gold else BirchBarkColors.TealCard
    val text = if (fromMe) BirchBarkColors.DarkGreen else BirchBarkColors.Cream
    val subText = if (fromMe) BirchBarkColors.DarkGreen.copy(alpha = 0.7f) else BirchBarkColors.MutedText
    //the corner nearest the sender is pointed, like a chat tail
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (fromMe) 18.dp else 4.dp,
        bottomEnd = if (fromMe) 4.dp else 18.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromMe) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(background)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            if (header != null || unread) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (header != null) {
                        Text(
                            header,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (fromMe) subText else BirchBarkColors.Gold
                        )
                    }
                    if (unread) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(modifier = Modifier.size(8.dp).background(BirchBarkColors.Gold, CircleShape))
                    }
                }
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = text)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = text)
            if (footer != null) {
                Text(footer, style = MaterialTheme.typography.bodySmall, color = subText)
            }
            Text(
                time,
                style = MaterialTheme.typography.labelSmall,
                color = subText,
                textAlign = TextAlign.End,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}
