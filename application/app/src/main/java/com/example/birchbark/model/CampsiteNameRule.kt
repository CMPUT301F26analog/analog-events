package com.example.birchbark.model

/**
 * US 02.01.01, 02.01.02: the campsite's name is required, so the owner gets
 * an error if it's missing. A name that's only spaces counts as missing too.
 *
 * Design pattern: one of the [CampsiteRule] strategies run by [CampsiteValidator].
 *
 * Outstanding issues. There's no maximum length, and two campsites can have
 * the same name.
 */
object CampsiteNameRule : CampsiteRule {
    /** Shown to the owner when the name is blank. */
    override val message = "Name is required"

    /**
     * Checks that the campsite has a name.
     *
     * @param campsite the campsite to check.
     * @return true if the name has at least one character that isn't a space.
     */
    override fun isValid(campsite: Campsite): Boolean =
        campsite.name.isNotBlank()
}