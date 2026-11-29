package com.example.birchbark.model

import com.example.birchbark.util.Time

/**
 * US 01.05.02: Builds a confirmed reservation
 * as a notification or downloadable CSV.
 */
object ReservationReceipt {

    fun parseGuestCount(text: String): Int? {
        return text.trim().toIntOrNull()?.takeIf { it > 0 }
    }

    fun buildNotification(
        reservation: Reservation,
        campsite: Campsite,
        guestCount: Int,
        now: Long
    ): AppNotification {

        require(guestCount > 0)

        val start = Time.toLocalDate(
            requireNotNull(reservation.startDate)
        )

        val end = Time.lastDayOf(
            requireNotNull(reservation.endDate)
        )

        return AppNotification(
            id = "${reservation.id}_confirmed",
            recipientId = reservation.entrantId,
            senderId = reservation.entrantId,
            type = NotificationType.RESERVATION_CONFIRMED,
            title = "Reservation confirmed",
            body = "Your reservation at ${campsite.name}, " +
                    "${campsite.location}, from " +
                    "${Time.format(start)} to ${Time.format(end)} " +
                    "for $guestCount guest(s) is confirmed.",
            lotteryId = reservation.lotteryId,
            createdAt = now
        )
    }

    fun buildCsv(
        reservation: Reservation,
        campsite: Campsite,
        guestCount: Int
    ): String {

        require(guestCount > 0)

        val start = Time.toLocalDate(
            requireNotNull(reservation.startDate)
        )

        val end = Time.lastDayOf(
            requireNotNull(reservation.endDate)
        )

        return "Campsite,Location,Start Date,End Date,Guests\n" +
                "${csvCell(campsite.name)}," +
                "${csvCell(campsite.location)}," +
                "$start,$end,$guestCount\n"
    }

    private fun csvCell(value: String): String {

        val escaped = value.replace("\"", "\"\"")

        val safe = if (
            escaped.trimStart().firstOrNull() in
            listOf('=', '+', '-', '@')
        ) "'$escaped" else escaped

        return "\"$safe\""
    }
}