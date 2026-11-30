package com.example.birchbark.model

import com.example.birchbark.util.Time
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

/**
 * US 01.05.02: Unit tests for reservation
 * confirmation notifications and CSV receipts.
 */
class ReservationReceiptTest {

    private val reservation = Reservation(
        id = "R1",
        lotteryId = "L1",
        entrantId = "E1",
        ownerId = "O1",
        status = ReservationStatus.CONFIRMED,
        startDate = Time.startOfDay(
            LocalDate.of(2026, 12, 1)
        ),
        endDate = Time.endOfDay(
            LocalDate.of(2026, 12, 5)
        )
    )

    private val campsite = Campsite(
        name = "Jasper",
        location = "Alberta"
    )

    /**
     * Checks that the confirmation has the correct recipient, type and stable document ID.
     */
    @Test
    fun notificationGoesToEntrant() {
        val notification = ReservationReceipt.buildNotification(
            reservation, campsite, 3, 1000L
        )

        assertEquals("E1", notification.recipientId)
        assertEquals("R1_confirmed", notification.id)
        assertEquals(
            NotificationType.RESERVATION_CONFIRMED,
            notification.type
        )
    }

    /**
     * Checks that the confirmation text contains the campsite, dates and guest count.
     */
    @Test
    fun notificationContainsReservationDetails() {
        val notification = ReservationReceipt.buildNotification(
            reservation, campsite, 3, 1000L
        )

        assertTrue(notification.body.contains("Jasper"))
        assertTrue(notification.body.contains("Alberta"))
        assertTrue(notification.body.contains("Dec 1, 2026"))
        assertTrue(notification.body.contains("Dec 5, 2026"))
        assertTrue(notification.body.contains("3 guest(s)"))
    }

    /**
     * Checks the CSV header and booking details.
     */
    @Test
    fun csvContainsReservationDetails() {
        val csv = ReservationReceipt.buildCsv(
            reservation, campsite, 3
        )

        assertEquals(
            "Campsite,Location,Start Date,End Date,Guests\n" +
                    "\"Jasper\",\"Alberta\",2026-12-01,2026-12-05,3\n",
            csv
        )
    }

    /**
     * Checks that non-positive or invalid guest counts are rejected.
     */
    @Test
    fun guestCountMustBePositive() {
        assertEquals(3, ReservationReceipt.parseGuestCount("3"))
        assertNull(ReservationReceipt.parseGuestCount("0"))
        assertNull(ReservationReceipt.parseGuestCount("-2"))
        assertNull(ReservationReceipt.parseGuestCount("abc"))
        assertNull(ReservationReceipt.parseGuestCount("2.5"))
    }
}