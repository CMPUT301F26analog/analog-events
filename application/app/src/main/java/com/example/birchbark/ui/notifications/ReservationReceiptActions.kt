package com.example.birchbark.ui.notifications

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.AppNotification
import com.example.birchbark.model.Campsite
import com.example.birchbark.model.NotificationRepository
import com.example.birchbark.model.Reservation
import com.example.birchbark.model.ReservationReceipt
import com.example.birchbark.util.Time
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * US 01.05.02: Allows an entrant to receive their
 * confirmed reservation as a notification or downloadable CSV.
 *
 * @param reservation the confirmed reservation.
 * @param campsite the reserved campsite.
 * @param guestCount the number of guests included in the receipt.
 * @param sendNotification saves the receipt and reports the number sent or an error;
 *   a fake sender may be passed by UI tests.
 */
@Composable
fun ReservationReceiptActions(
    reservation: Reservation,
    campsite: Campsite,
    guestCount: Int,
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

    var sending by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->

        if (uri == null) {
            downloading = false
        } else {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {

                        val csv = ReservationReceipt.buildCsv(
                            reservation,
                            campsite,
                            guestCount
                        )

                        val output = context.contentResolver
                            .openOutputStream(uri)
                            ?: error("Unable to open file.")

                        output.bufferedWriter().use {
                            it.write(csv)
                        }
                    }

                    message = "CSV saved successfully."

                } catch (error: Exception) {
                    message = "Download failed: ${error.message}"
                } finally {
                    downloading = false
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {

        Text("Guests: $guestCount")
        Text("Receive your reservation confirmation")

        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = !sending && !sent,
            onClick = {

                sending = true
                message = "Sending notification..."

                val notification = ReservationReceipt.buildNotification(
                    reservation,
                    campsite,
                    guestCount,
                    Time.now()
                )

                sendNotification(
                    notification,
                    { count ->
                        sending = false
                        sent = count > 0

                        message = if (sent) {
                            "Confirmation saved to notifications."
                        } else {
                            "Notifications are disabled. Download a CSV instead."
                        }
                    },
                    { error ->
                        sending = false
                        message = "Sending failed: ${error.message}"
                    }
                )
            }
        ) {
            Text("Send notification")
        }

        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            enabled = !downloading,
            onClick = {
                downloading = true
                csvLauncher.launch("reservation.csv")
            }
        ) {
            Text("Download CSV")
        }

        if (message.isNotBlank()) {
            Text(message)
        }
    }
}