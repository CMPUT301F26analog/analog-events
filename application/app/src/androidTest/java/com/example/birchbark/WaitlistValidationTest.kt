
package com.example.birchbark

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.birchbark.model.Lottery
import com.example.birchbark.model.RegistrationChecker
import com.example.birchbark.model.WaitlistChecker
import com.example.birchbark.model.WaitlistRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * US 01.02.01 and US 01.02.02: Tests input validation and lottery registration rules.
 * Checks invalid join/leave IDs, registration boundaries, and capacity helper logic.
 */
@RunWith(AndroidJUnit4::class)
class WaitlistValidationTest {

    private val repository = WaitlistRepository()

    /**
     * Verifies that joining with the supplied invalid IDs reports an argument error.
     */
    private fun assertInvalidJoin(lotteryId: String, userId: String) {
        var failure: Exception? = null

        repository.joinWaitlist(
            lotteryId = lotteryId,
            userId = userId,
            onResult = { fail("Invalid IDs must not allow joining") },
            onFailure = { failure = it }
        )

        assertTrue(failure is IllegalArgumentException)
    }

    /**
     * Verifies that leaving with the supplied invalid IDs reports an argument error.
     */
    private fun assertInvalidLeave(lotteryId: String, userId: String) {
        var failure: Exception? = null

        repository.leaveWaitlist(
            lotteryId = lotteryId,
            userId = userId,
            onResult = { fail("Invalid IDs must not allow leaving") },
            onFailure = { failure = it }
        )

        assertTrue(failure is IllegalArgumentException)
    }

    /**
     * Checks that a join request without a lottery ID is rejected.
     */
    @Test
    fun joinRejectsMissingLotteryId() {
        assertInvalidJoin("", "test-user")
    }

    /**
     * Checks that a join request without an entrant ID is rejected.
     */
    @Test
    fun joinRejectsMissingUserId() {
        assertInvalidJoin("test-lottery", "")
    }

    /**
     * Checks that a leave request without a lottery ID is rejected.
     */
    @Test
    fun leaveRejectsMissingLotteryId() {
        assertInvalidLeave("", "test-user")
    }

    /**
     * Checks that a leave request without an entrant ID is rejected.
     */
    @Test
    fun leaveRejectsMissingUserId() {
        assertInvalidLeave("test-lottery", "")
    }

    /**
     * Checks that registration is open within the registration window.
     */
    @Test
    fun registrationOpenDuringValidPeriod() {
        val lottery = Lottery(
            registrationStart = 1000L,
            registrationEnd = 2000L
        )

        assertTrue(RegistrationChecker.isOpen(lottery, 1500L))
    }

    /**
     * Checks that registration is unavailable before its start.
     */
    @Test
    fun registrationClosedBeforeStart() {
        val lottery = Lottery(
            registrationStart = 1000L,
            registrationEnd = 2000L
        )

        assertFalse(RegistrationChecker.isOpen(lottery, 999L))
    }

    /**
     * Checks that the registration end time is exclusive.
     */
    @Test
    fun registrationClosedAtEnd() {
        val lottery = Lottery(
            registrationStart = 1000L,
            registrationEnd = 2000L
        )

        assertFalse(RegistrationChecker.isOpen(lottery, 2000L))
    }

    /**
     * Checks that a lottery already drawn is not open for registration.
     */
    @Test
    fun drawnLotteryRejectsRegistration() {
        val lottery = Lottery(
            registrationStart = 1000L,
            registrationEnd = 2000L,
            drawn = true
        )

        assertFalse(RegistrationChecker.isOpen(lottery, 1500L))
    }

    /**
     * Checks that a waitlist at capacity is considered full.
     */
    @Test
    fun fullWaitlistRejectsNewEntrants() {
        val lottery = Lottery(waitlistCapacity = 1)

        assertTrue(WaitlistChecker.isFull(lottery, 1))
        assertFalse(WaitlistChecker.isFull(lottery, 0))
    }

    /**
     * Checks that an unlimited waitlist is not considered full.
     */
    @Test
    fun unlimitedWaitlistNeverFull() {
        val lottery = Lottery(waitlistCapacity = null)

        assertFalse(WaitlistChecker.isFull(lottery, 1000))
    }
}
