package com.example.birchbark.model

import com.example.birchbark.util.Time

/**
 * US 01.05.02: Builds a confirmed reservation
 * as a notification or downloadable CSV.
 */
object ReservationReceipt {

    /**
     * Parses the guest count entered by the winner.
     *
     * @param text the guest-count field value.
     * @return a positive integer, or null if the input is invalid.
     */
    fun parseGuestCount(text: String): Int? {
        return text.trim().toIntOrNull()?.takeIf { it > 0 }
    }

    /**
     * Builds a confirmation notification addressed to the entrant using a stable ID.
     *
     * @param reservation the confirmed reservation.
     * @param campsite the campsite whose name and location are included.
     * @param guestCount the positive number of guests entered by the winner.
     * @param now the creation time in epoch milliseconds.
     * @return a notification containing the booking details.
     * @throws IllegalArgumentException if the guest count is not positive or either date is missing.
     */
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

    /**
     * Builds a downloadable confirmation with the same details as the notification.
     *
     * @param reservation the confirmed reservation.
     * @param campsite the campsite whose name and location are included.
     * @param guestCount the positive number of guests entered by the winner.
     * @return the CSV header and one reservation row.
     * @throws IllegalArgumentException if the guest count is not positive or either date is missing.
     */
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

    /**
     * Quotes a text field, escapes embedded quotes and prefixes leading formula
     * characters to reduce spreadsheet formula injection.
     *
     * @param value the original text field.
     * @return the escaped CSV cell.
     */
    private fun csvCell(value: String): String {

        val escaped = value.replace("\"", "\"\"")

        val safe = if (
            escaped.trimStart().firstOrNull() in
            listOf('=', '+', '-', '@')
        ) "'$escaped" else escaped

        return "\"$safe\""
    }
}