package com.example.birchbark.ui.notifications

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.platform.LocalContext
import com.example.birchbark.model.CancellationReceipt
import com.example.birchbark.model.NotificationRepository
import com.example.birchbark.model.Reservation
import com.example.birchbark.util.Time
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.birchbark.model.AppNotification

/**
 * US 01.07.02: Lets an entrant choose how to receive
 * confirmation after successfully cancelling a reservation.
 *
 * @param reservation the cancelled reservation.
 * @param campsiteName the display name used in the receipt.
 * @param onDismiss closes the confirmation dialog.
 * @param sendNotification saves the receipt and reports the number sent or an error;
 *   a fake sender may be supplied by UI tests.
 */
@Composable
fun CancellationConfirmationDialog(
    reservation: Reservation,
    campsiteName: String,
    onDismiss: () -> Unit,
    sendNotification: (
        AppNotification,
        (Int) -> Unit,
        (Exception) -> Unit
    ) -> Unit = { notification, onResult, onFailure ->
        NotificationRepository().send(
            listOf(notification),
            onResult,
            onFailure
        )
    }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var working by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->

        if (uri == null) {
            working = false
        } else {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val csv = CancellationReceipt.buildCsv(
                            reservation,
                            campsiteName
                        )

                        val output = context.contentResolver
                            .openOutputStream(uri)
                            ?: error("Unable to open file.")

                        output.bufferedWriter().use {
                            it.write(csv)
                        }
                    }

                    working = false

                    Toast.makeText(
                        context,
                        "CSV saved!",
                        Toast.LENGTH_SHORT
                    ).show()

                    onDismiss()

                } catch (error: Exception) {
                    working = false
                    message = "Download failed: ${error.message}"
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!working) onDismiss()
        },

        title = {
            Text("Reservation cancelled")
        },

        text = {
            Column {
                Text("How would you like to receive confirmation?")

                if (message.isNotBlank()) {
                    Text(message)
                }
            }
        },

        confirmButton = {
            TextButton(
                enabled = !working,
                onClick = {
                    working = true
                    message = ""

                    val notification =
                        CancellationReceipt.buildNotification(
                            reservation,
                            campsiteName,
                            Time.now()
                        )
                    sendNotification(
                        notification,

                        { count ->
                            working = false

                            if (count > 0) {
                                onDismiss()
                            } else {
                                message = "Notifications are disabled. " +
                                        "You can download a CSV instead."
                            }
                        },

                        { error ->
                            working = false
                            message = "Sending failed: ${error.message}"
                        }
                    )
                }
            ) {
                Text("Notification")
            }
        },

        dismissButton = {
            TextButton(
                enabled = !working,
                onClick = {
                    working = true
                    message = ""
                    csvLauncher.launch("cancellation.csv")
                }
            ) {
                Text("Download CSV")
            }
        }
    )
}