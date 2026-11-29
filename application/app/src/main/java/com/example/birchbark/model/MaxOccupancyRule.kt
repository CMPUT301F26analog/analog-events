package com.example.birchbark.model

/**
 * US 02.01.01, 02.01.02: max occupancy is required and has to be at least 1,
 * since a campsite that fits nobody can't be booked.
 *
 * Design pattern: one of the [CampsiteRule] strategies run by [CampsiteValidator].
 *
 * Outstanding issues. There's no upper limit, so a very large number is accepted.
 */
object MaxOccupancyRule : CampsiteRule {
    /** Shown to the owner when max occupancy is missing or below 1. */
    override val message = "Max occupancy must be at least 1"

    /**
     * Checks that the campsite fits at least one person.
     *
     * @param campsite the campsite to check.
     * @return true if max occupancy is 1 or more.
     */
    override fun isValid(campsite: Campsite): Boolean =
        campsite.maxOccupancy >= 1
}