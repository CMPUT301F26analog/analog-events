package com.example.birchbark

import com.example.birchbark.model.ProfileDeletionCoordinator
import org.junit.Assert.*
import org.junit.Test

// See [41] in LLM.md

/**
 * Unit tests for [ProfileDeletionCoordinator].
 * Covers US 01.02.04: as an entrant, I want to delete my profile.
 *
 * Verifies client-side guardrails before Firestore or Firebase Auth are touched—
 * ensuring incomplete profile identities are rejected and users cannot trigger
 * deletion for an account that does not match the signed-in user.
 */
class ProfileDeletionCoordinatorTest {

    /**
     * Ensures [ProfileDeletionCoordinator.deleteProfile] immediately fails with an
     * [IllegalArgumentException] when both `fid` and `authUid` are blank.
     */
    @Test
    fun deleteProfile_failsWhenProfileIdentityMissing() {
        val coordinator = ProfileDeletionCoordinator()

        var error: Exception? = null

        coordinator.deleteProfile(
            profile = UserProfile(
                fid = "",
                authUid = ""
            ),
            onSuccess = {},
            onFailure = { error = it }
        )

        assertNotNull(error)
        assertTrue(error is IllegalArgumentException)
        assertEquals(
            "Profile identity is incomplete.",
            error?.message
        )
    }

    /**
     * Ensures deletion is refused when the Firestore document ID (`fid`) is missing,
     * even if `authUid` is present.
     */
    @Test
    fun deleteProfile_failsWhenFidMissing() {
        val coordinator = ProfileDeletionCoordinator()

        var error: Exception? = null

        coordinator.deleteProfile(
            profile = UserProfile(
                fid = "",
                authUid = "auth123"
            ),
            onSuccess = {},
            onFailure = { error = it }
        )

        assertNotNull(error)
        assertTrue(error is IllegalArgumentException)
    }

    /**
     * Ensures deletion is refused when `authUid` is missing, even if `fid` is present.
     */
    @Test
    fun deleteProfile_failsWhenAuthUidMissing() {
        val coordinator = ProfileDeletionCoordinator()

        var error: Exception? = null

        coordinator.deleteProfile(
            profile = UserProfile(
                fid = "user123",
                authUid = ""
            ),
            onSuccess = {},
            onFailure = { error = it }
        )

        assertNotNull(error)
        assertTrue(error is IllegalArgumentException)
    }

    /**
     * Ensures a user cannot delete a profile whose `authUid` does not match the
     * currently authenticated Firebase user.
     */
    @Test
    fun deleteProfile_failsWhenDeletingOtherUsersProfile() {
        val coordinator = ProfileDeletionCoordinator()

        var error: Exception? = null

        coordinator.deleteProfile(
            profile = UserProfile(
                fid = "user123",
                authUid = "someOtherUid"
            ),
            onSuccess = {
                fail("Should not succeed")
            },
            onFailure = {
                error = it
            }
        )

        assertNotNull(error)
    }
}