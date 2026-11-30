package com.example.birchbark

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.birchbark.model.AppNotification
import com.example.birchbark.model.Campsite
import com.example.birchbark.model.NotificationType
import com.example.birchbark.model.Reservation
import com.example.birchbark.model.ReservationStatus
import com.example.birchbark.ui.entrant.ReservationConfirmationScreen
import com.example.birchbark.ui.notifications.ReservationReceiptActions
import com.example.birchbark.ui.theme.BirchBarkTheme
import com.example.birchbark.util.Time
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * US 01.05.02: Tests reservation confirmation options
 * using a fake notification sender.
 */
@RunWith(AndroidJUnit4::class)
class ReservationReceiptActionsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val reservation = Reservation(
        id = "R1",
        lotteryId = "L1",
        entrantId = "E1",
        ownerId = "O1",
        campsiteId = "C1",
        status = ReservationStatus.CONFIRMED,
        startDate = Time.startOfDay(
            LocalDate.of(2026, 12, 1)
        ),
        endDate = Time.endOfDay(
            LocalDate.of(2026, 12, 5)
        )
    )

    private val campsite = Campsite(
        id = "C1",
        name = "Jasper",
        location = "Alberta"
    )

    /**
     * Renders receipt actions with a fake notification sender to simulate delivery outcomes.
     */
    private fun show(
        sender: (
            AppNotification,
            (Int) -> Unit,
            (Exception) -> Unit
        ) -> Unit = { _, onResult, _ ->
            onResult(1)
        }
    ) {
        composeRule.setContent {
            BirchBarkTheme {
                ReservationConfirmationScreen(
                    campsiteName = campsite.name,
                    dates = "Dec 1, 2026 to Dec 5, 2026",
                    onDone = {},
                    receiptActions = {
                        ReservationReceiptActions(
                            reservation = reservation,
                            campsite = campsite,
                            guestCount = 3,
                            sendNotification = sender
                        )
                    }
                )
            }
        }
    }

    /**
     * Checks that notification and CSV confirmation options are displayed.
     */
    @Test
    fun showsBothConfirmationOptions() {

        show()

        composeRule.onNodeWithText("Send notification")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Download CSV")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Guests: 3")
            .performScrollTo()
            .assertIsDisplayed()
    }

    /**
     * Checks that the sender receives a confirmation for the correct entrant and booking.
     */
    @Test
    fun sendsCorrectReservationNotification() {

        var sent: AppNotification? = null

        show { notification, onResult, _ ->
            sent = notification
            onResult(1)
        }

        composeRule.onNodeWithText("Send notification")
            .performScrollTo()
            .performClick()

        composeRule.runOnIdle {
            assertEquals("E1", sent?.recipientId)
            assertEquals("R1_confirmed", sent?.id)
            assertEquals(
                NotificationType.RESERVATION_CONFIRMED,
                sent?.type
            )
        }

        composeRule.onNodeWithText("Send notification")
            .assertIsNotEnabled()
    }

    /**
     * Checks that opting out of notifications does not remove the CSV option.
     */
    @Test
    fun optedOutEntrantCanStillDownloadCsv() {

        show { _, onResult, _ ->
            onResult(0)
        }

        composeRule.onNodeWithText("Send notification")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(
            "Notifications are disabled.",
            substring = true
        ).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Download CSV")
            .assertIsEnabled()
    }

    /**
     * Checks that a failed send reports an error and leaves the send action available.
     */
    @Test
    fun failedNotificationAllowsRetry() {

        show { _, _, onFailure ->
            onFailure(Exception("Connection failed"))
        }

        composeRule.onNodeWithText("Send notification")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText(
            "Sending failed: Connection failed"
        ).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Send notification")
            .assertIsEnabled()
    }
}