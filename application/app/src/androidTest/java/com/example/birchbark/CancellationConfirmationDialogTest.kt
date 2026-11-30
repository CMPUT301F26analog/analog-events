package com.example.birchbark

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.birchbark.model.AppNotification
import com.example.birchbark.model.Reservation
import com.example.birchbark.model.ReservationStatus
import com.example.birchbark.ui.notifications.CancellationConfirmationDialog
import com.example.birchbark.util.Time
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * UI tests for cancellation confirmation.
 * US 01.07.02.
 *
 * Uses a fake notification sender so tests do not
 * modify Firestore.
 */
@RunWith(AndroidJUnit4::class)
class CancellationConfirmationDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val reservation = Reservation(
        id = "R1",
        entrantId = "E1",
        lotteryId = "L1",
        ownerId = "O1",
        status = ReservationStatus.CANCELLED,
        startDate = Time.startOfDay(
            LocalDate.of(2026, 12, 1)
        ),
        endDate = Time.endOfDay(
            LocalDate.of(2026, 12, 5)
        )
    )

    /**
     * Checks that the cancelled reservation can be received as a notification or a CSV.
     */
    @Test
    fun showsBothConfirmationOptions() {
        composeRule.setContent {
            CancellationConfirmationDialog(
                reservation = reservation,
                campsiteName = "Jasper",
                onDismiss = {}
            )
        }

        composeRule.onNodeWithText("Reservation cancelled")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Notification")
            .assertIsDisplayed()

        composeRule.onNodeWithText("Download CSV")
            .assertIsDisplayed()
    }

    /**
     * Checks that requesting a notification sends the cancellation receipt to the entrant.
     */
    @Test
    fun notificationOptionSendsConfirmation() {

        var sent: AppNotification? = null
        var dismissed = false

        composeRule.setContent {
            CancellationConfirmationDialog(
                reservation = reservation,
                campsiteName = "Jasper",
                onDismiss = { dismissed = true },

                sendNotification = { notification, onResult, _ ->
                    sent = notification
                    onResult(1)
                }
            )
        }

        composeRule.onNodeWithText("Notification")
            .performClick()

        composeRule.runOnIdle {
            assertEquals("E1", sent?.recipientId)
            assertEquals("R1_cancelled", sent?.id)
            assertTrue(dismissed)
        }
    }

    /**
     * Checks that a skipped notification leaves the CSV option available.
     */
    @Test
    fun optedOutEntrantCanStillDownloadCsv() {

        composeRule.setContent {
            CancellationConfirmationDialog(
                reservation = reservation,
                campsiteName = "Jasper",
                onDismiss = {},

                sendNotification = { _, onResult, _ ->
                    onResult(0)
                }
            )
        }

        composeRule.onNodeWithText("Notification")
            .performClick()

        composeRule.onNodeWithText(
            "Notifications are disabled.",
            substring = true
        ).assertIsDisplayed()

        composeRule.onNodeWithText("Download CSV")
            .assertIsEnabled()
    }
}