package com.example.birchbark.model

import com.example.birchbark.util.Time

/**
 * US 01.07.02: Builds a cancellation confirmation as an
 * in-app notification or a downloadable CSV.
 *
 * Pure logic with no Firestore calls, so it can be unit tested.
 */
object CancellationReceipt {

    /**
     * Builds a cancellation notification for the entrant.
     *
     * @param reservation the cancelled reservation.
     * @param campsiteName the name of the cancelled campsite.
     * @param now current time in epoch milliseconds.
     *
     * @return an inbox notification addressed to the entrant, with a stable cancellation ID.
     * @throws IllegalArgumentException if either reservation date is missing.
     */
    fun buildNotification(
        reservation: Reservation,
        campsiteName: String,
        now: Long
    ): AppNotification {

        val start = Time.toLocalDate(
            requireNotNull(reservation.startDate)
        )

        val end = Time.lastDayOf(
            requireNotNull(reservation.endDate)
        )

        return AppNotification(
            id = "${reservation.id}_cancelled",
            recipientId = reservation.entrantId,
            senderId = reservation.entrantId,
            type = NotificationType.RESERVATION_CANCELLED,
            title = "Reservation cancelled",
            body = "Your reservation at $campsiteName from " +
                    "${Time.format(start)} to ${Time.format(end)} " +
                    "has been cancelled.",
            lotteryId = reservation.lotteryId,
            createdAt = now
        )
    }

    /**
     * Builds a CSV containing the cancelled reservation details.
     *
     * @param reservation the cancelled reservation.
     * @param campsiteName the name of its campsite.
     * @return a CSV with the campsite, booking dates and Cancelled status.
     * @throws IllegalArgumentException if either reservation date is missing.
     */
    fun buildCsv(
        reservation: Reservation,
        campsiteName: String
    ): String {

        val start = Time.toLocalDate(
            requireNotNull(reservation.startDate)
        )

        val end = Time.lastDayOf(
            requireNotNull(reservation.endDate)
        )

        val safeName = campsiteName.replace("\"", "\"\"")
        val csvName = if (safeName.trimStart().firstOrNull() in
            listOf('=', '+', '-', '@')) "'$safeName" else safeName

        return "Campsite,Start Date,End Date,Status\n" +
                "\"$csvName\",$start,$end,Cancelled\n"
    }
}