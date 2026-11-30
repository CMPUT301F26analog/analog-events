package com.example.birchbark.model

import com.example.birchbark.util.Time
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/**
 * Unit tests for cancellation confirmations.
 * US 01.07.02.
 */
class CancellationReceiptTest {

    private val reservation = Reservation(
        id = "R1",
        lotteryId = "L1",
        entrantId = "E1",
        ownerId = "O1",
        startDate = Time.startOfDay(
            LocalDate.of(2026, 12, 1)
        ),
        endDate = Time.endOfDay(
            LocalDate.of(2026, 12, 5)
        )
    )

    /**
     * Checks the cancellation notification recipient, type and stable document ID.
     */
    @Test
    fun notificationGoesToEntrant() {
        val notification = CancellationReceipt.buildNotification(
            reservation, "Jasper", 1000L
        )

        assertEquals("E1", notification.recipientId)
        assertEquals("R1_cancelled", notification.id)
        assertEquals(
            NotificationType.RESERVATION_CANCELLED,
            notification.type
        )
    }

    /**
     * Checks that the receipt includes the campsite name and cancelled booking dates.
     */
    @Test
    fun notificationContainsReservationDetails() {
        val notification = CancellationReceipt.buildNotification(
            reservation, "Jasper", 1000L
        )

        assertTrue(notification.body.contains("Jasper"))
        assertTrue(notification.body.contains("Dec 1, 2026"))
        assertTrue(notification.body.contains("Dec 5, 2026"))
    }

    /**
     * Checks that the CSV has the expected booking details and cancellation status.
     */
    @Test
    fun csvContainsCancellationDetails() {
        val csv = CancellationReceipt.buildCsv(
            reservation, "Jasper"
        )

        assertEquals(
            "Campsite,Start Date,End Date,Status\n" +
                    "\"Jasper\",2026-12-01,2026-12-05,Cancelled\n",
            csv
        )
    }
}