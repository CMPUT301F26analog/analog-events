package com.example.birchbark.model

/**
 * US 02.01.01, 02.01.02: the campsite's location is required, so the owner
 * gets an error if it's missing. A location that's only spaces counts as
 * missing too.
 *
 * Design pattern: one of the [CampsiteRule] strategies run by [CampsiteValidator].
 *
 * Outstanding issues. The location is free text, so it isn't checked against
 * the map pin or a real place.
 */
object CampsiteLocationRule : CampsiteRule {
    /** Shown to the owner when the location is blank. */
    override val message = "Location is required"

    /**
     * Checks that the campsite has a location.
     *
     * @param campsite the campsite to check.
     * @return true if the location has at least one character that isn't a space.
     */
    override fun isValid(campsite: Campsite): Boolean =
        campsite.location.isNotBlank()
}