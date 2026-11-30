package com.example.birchbark.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.AppNotification
import com.example.birchbark.model.NotificationLogs
import com.example.birchbark.model.NotificationRepository
import com.example.birchbark.model.NotificationType
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.ScreenTitle
import java.time.LocalDate

/**
 * US 01.03.01, 01.03.02, 02.10.01: Displays notifications
 * received by an entrant, including lottery results and
 * messages sent to waitlisted entrants.
 *
 * Observes Firestore for changes and marks notifications
 * as read when opened. Drawn like a messaging app: bubbles
 * grouped by day, newest at the bottom (see #118 in LLM.md).
 * Tapping a notification about a reservation (won, confirmed
 * or cancelled) opens the reservations page, the same one the
 * lotteries page leads to. Other bubbles already show their
 * full text, so tapping just marks them read.
 *
 * Outstanding issues. It opens the reservations list, not the
 * one reservation the notification is about.
 *
 * @param fid the entrant's FID.
 * @param onBack returns to the previous screen.
 * @param onOpenReservations opens the entrant's reservations page.
 * @param fid FID of the user whose received notifications are displayed.
 * @param onNew opens the owner's notification composer when supplied.
 * @param ownerActions owner shortcuts for lottery invitations and sent history.
 */
@Composable
fun NotificationInboxScreen(
    fid: String,
    onBack: () -> Unit,
    onOpenReservations: () -> Unit = {},
    onNew: (() -> Unit)? = null,
    ownerActions: (@Composable () -> Unit)? = null
) {
    val repository = remember { NotificationRepository() }

    var notifications by remember(fid) {
        mutableStateOf<List<AppNotification>>(emptyList())
    }

    var loading by remember(fid) {
        mutableStateOf(true)
    }

    var error by remember(fid) {
        mutableStateOf<String?>(null)
    }

    DisposableEffect(fid) {
        val listener = repository.observeInbox(
            recipientId = fid,
            onResult = { received, _ ->
                notifications = received
                loading = false
                error = null
            },
            onFailure = { exception ->
                loading = false
                error = exception.message
                    ?: "Unable to load notifications."
            }
        )

        onDispose {
            listener.remove()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BirchBarkColors.DarkGreen)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("‹ Back", color = BirchBarkColors.Gold)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            ScreenTitle("Notifications", Modifier.weight(1f))

            if (onNew != null) {
                Button(
                    onClick = onNew,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(50),
                    colors = com.example.birchbark.ui.theme.birchBarkButtonColors(),
                    modifier = Modifier.testTag("newOwnerNotification")
                ) {
                    Text("✎ New")
                }
            }
        }

        ownerActions?.invoke()

        if (error != null) {
            Text(
                text = error.orEmpty(),
                color = MaterialTheme.colorScheme.error
            )
        }

        when {
            loading -> CircularProgressIndicator(color = BirchBarkColors.Gold)

            notifications.isEmpty() && error == null -> {
                Text("No notifications yet.", color = BirchBarkColors.MutedText)
            }

            else -> {
                val today = LocalDate.now()
                //newest at the bottom, and the list starts there, like a messaging app
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    reverseLayout = true,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for ((_, dayMessages) in FeedDays.byDay(notifications.sortedByDescending { it.createdAt }, { it.createdAt })) {
                        items(dayMessages, key = { it.id }) { notification ->
                            MessageBubble(
                                fromMe = false,
                                header = NotificationLogs.typeLabel(notification.type),
                                title = notification.title,
                                body = notification.body,
                                footer = null,
                                time = FeedDays.timeLabel(notification.createdAt),
                                unread = !notification.read,
                                modifier = Modifier.testTag("inboxMessage"),
                                onClick = {
                                    //opening a message marks it read
                                    if (!notification.read) {
                                        repository.markRead(
                                            id = notification.id,
                                            onSuccess = {},
                                            onFailure = { exception ->
                                                error = exception.message
                                                    ?: "Unable to mark as read."
                                            }
                                        )
                                    }
                                    //reservation notifications go to the reservations page
                                    if (opensReservations(notification.type)) {
                                        onOpenReservations()
                                    }
                                }
                            )
                        }
                        //reverse layout: added after the day's messages so it shows above them
                        item(key = "day-" + dayMessages.first().id) {
                            DaySeparator(FeedDays.dayLabel(dayMessages.first().createdAt, today))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Whether tapping a notification should open the entrant's reservations
 * page. True for notifications about a reservation.
 *
 * @param type what the notification is about.
 * @return true for a lottery win, a confirmed reservation or a cancelled one.
 */
fun opensReservations(type: NotificationType): Boolean {
    return type == NotificationType.LOTTERY_WON ||
            type == NotificationType.RESERVATION_CONFIRMED ||
            type == NotificationType.RESERVATION_CANCELLED
}
