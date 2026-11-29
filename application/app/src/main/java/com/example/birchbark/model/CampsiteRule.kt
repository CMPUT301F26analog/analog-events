package com.example.birchbark.model

/**
 * US 02.01.01, 02.01.02: one validation rule for a campsite's details, checked
 * before the campsite is registered or updated.
 *
 * Design pattern: Strategy. Each rule is its own small object that implements
 * this interface (like [CampsiteNameRule]), and [CampsiteValidator] runs all
 * of them and collects the messages of the ones that fail. A new check is
 * added by writing a new rule, without changing the validator or the screens.
 *
 * Outstanding issues. None.
 */
interface CampsiteRule {
    /** Error message shown to the owner when this rule fails. */
    val message: String

    /**
     * Checks one campsite against this rule.
     *
     * @param campsite the campsite to check.
     * @return true if the campsite passes this rule, false otherwise.
     */
    fun isValid(campsite: Campsite): Boolean
}