package com.example.birchbark.ui.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.AppNotification
import com.example.birchbark.model.NotificationRepository
import com.example.birchbark.model.NotificationType

/**
 * US 01.03.01, 01.03.02, 02.10.01: Displays notifications
 * received by an entrant, including lottery results and
 * messages sent to waitlisted entrants.
 *
 * Observes Firestore for changes and marks notifications
 * as read when opened. Tapping a notification about a
 * reservation (won, confirmed or cancelled) opens the
 * reservations page, the same one the lotteries page leads to.
 * Any other notification opens in a pop-up.
 *
 * Outstanding issues. It opens the reservations list, not the
 * one reservation the notification is about.
 *
 * @param fid the entrant's FID.
 * @param onBack returns to the previous screen.
 * @param onOpenReservations opens the entrant's reservations page.
 */
@Composable
fun NotificationInboxScreen(
    fid: String,
    onBack: () -> Unit,
    onOpenReservations: () -> Unit = {}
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

    var selected by remember(fid) {
        mutableStateOf<AppNotification?>(null)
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
            .safeDrawingPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("Back")
        }

        Text(
            text = "Notifications",
            style = MaterialTheme.typography.headlineMedium
        )

        if (error != null) {
            Text(
                text = error.orEmpty(),
                color = MaterialTheme.colorScheme.error
            )
        }

        when {
            loading -> CircularProgressIndicator()

            notifications.isEmpty() && error == null -> {
                Text("No notifications yet.")
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { it.id }) { notification ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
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

                                    //reservation notifications go to the reservations page, the rest open in a pop-up
                                    if (opensReservations(notification.type)) {
                                        onOpenReservations()
                                    } else {
                                        selected = notification
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = notification.title,
                                    fontWeight = if (notification.read)
                                        FontWeight.Normal
                                    else FontWeight.Bold
                                )

                                Text(notification.body)

                                if (!notification.read) {
                                    Text("Unread")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selected?.let { notification ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(notification.title) },
            text = { Text(notification.body) },
            confirmButton = {
                TextButton(onClick = { selected = null }) {
                    Text("Close")
                }
            }
        )
    }
}

/**
 * Whether tapping a notification should open the entrant's reservations
 * page instead of a pop-up. True for notifications about a reservation.
 *
 * @param type what the notification is about.
 * @return true for a lottery win, a confirmed reservation or a cancelled one.
 */
fun opensReservations(type: NotificationType): Boolean {
    return type == NotificationType.LOTTERY_WON ||
            type == NotificationType.RESERVATION_CONFIRMED ||
            type == NotificationType.RESERVATION_CANCELLED
}