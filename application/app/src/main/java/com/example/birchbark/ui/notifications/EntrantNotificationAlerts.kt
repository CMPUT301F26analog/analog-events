package com.example.birchbark.ui.notifications

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.birchbark.model.NotificationRepository

/**
 * US 01.03.01, 01.03.02, 01.10.01:
 * Observes an entrant's inbox and displays unread notifications
 * through Android while the entrant app is active.
 *
 * Checks the saved opt-out preference before alerting and removes its listener
 * when leaving composition. This does not provide background FCM delivery.
 *
 * @param fid the signed-in entrant FID.
 */
@Composable
fun EntrantNotificationAlerts(fid: String) {

    val context = LocalContext.current
    val repository = remember { NotificationRepository() }

    val delivery = remember(context) {
        AndroidNotificationDelivery(context)
    }

    DisposableEffect(fid) {

        var active = true
        var revision = 0

        val listener = repository.observeInbox(
            recipientId = fid,

            onResult = { notifications, fromCache ->

                val currentRevision = ++revision

                if (!fromCache && notifications.any { !it.read }) {

                    repository.isEnabled(
                        fid = fid,

                        onResult = { enabled ->

                            if (active && enabled &&
                                currentRevision == revision
                            ) {
                                notifications.forEach {
                                    delivery.show(it)
                                }
                            }
                        },

                        onFailure = { error ->
                            Log.e("Notifications", "Preference check failed", error)
                        }
                    )
                }
            },

            onFailure = { error ->
                Log.e("Notifications", "Inbox listener failed", error)
            }
        )

        onDispose {
            active = false
            listener.remove()
        }
    }
}