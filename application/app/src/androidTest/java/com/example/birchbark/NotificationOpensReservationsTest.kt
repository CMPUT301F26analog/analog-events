package com.example.birchbark

import com.example.birchbark.model.NotificationType
import com.example.birchbark.ui.notifications.opensReservations
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [opensReservations]: which notifications open the
 * reservations page instead of a pop-up. Covers US 01.03.01 and 01.07.02.
 */
class NotificationOpensReservationsTest {

    @Test
    fun lotteryWon_opensReservations() {
        assertTrue(opensReservations(NotificationType.LOTTERY_WON))
    }

    @Test
    fun cancelledReservation_opensReservations() {
        assertTrue(opensReservations(NotificationType.RESERVATION_CANCELLED))
    }

    @Test
    fun confirmedReservation_opensReservations() {
        assertTrue(opensReservations(NotificationType.RESERVATION_CONFIRMED))
    }

    @Test
    fun otherNotifications_openPopUp() {
        assertFalse(opensReservations(NotificationType.LOTTERY_LOST))
        assertFalse(opensReservations(NotificationType.WAITLIST_MESSAGE))
        assertFalse(opensReservations(NotificationType.OWNER_MESSAGE))
        assertFalse(opensReservations(NotificationType.OWNER_REMOVED))
    }
}