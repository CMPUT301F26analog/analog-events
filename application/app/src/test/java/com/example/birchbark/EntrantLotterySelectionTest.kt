
package com.example.birchbark

import com.example.birchbark.model.Lottery
import com.example.birchbark.ui.entrant.selectOpenLottery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * US 01.01.06: Unit tests for selecting the most recent lottery open for registration.
 * Uses fixed timestamps to test registration boundaries and ineligible lotteries.
 */
class EntrantLotterySelectionTest {

    private val now = 10_000L

    /**
     * Builds a lottery with configurable ID, registration boundaries and draw status.
     */
    private fun lottery(
        id: String,
        start: Long,
        end: Long,
        drawn: Boolean = false
    ) = Lottery(
        id = id,
        campsiteIds = listOf("c1"),
        registrationStart = start,
        registrationEnd = end,
        drawn = drawn
    )

    /**
     * Checks that an empty lottery list has no open lottery.
     */
    @Test
    fun noLotteries_returnsNull() {
        assertNull(selectOpenLottery(emptyList(), now))
    }

    /**
     * Checks that a lottery within its registration window is selected.
     */
    @Test
    fun openLottery_isSelected() {
        val open = lottery("open", 9_000L, 11_000L)

        assertEquals(
            "open",
            selectOpenLottery(listOf(open), now)?.id
        )
    }

    /**
     * Checks that registration has to start before the lottery can be selected.
     */
    @Test
    fun scheduledLottery_isNotSelected() {
        val scheduled = lottery("future", 12_000L, 15_000L)

        assertNull(selectOpenLottery(listOf(scheduled), now))
    }

    /**
     * Checks that closed lotteries are not selected.
     */
    @Test
    fun closedLottery_isNotSelected() {
        val closed = lottery("closed", 5_000L, 9_000L)

        assertNull(selectOpenLottery(listOf(closed), now))
    }

    /**
     * Checks that already-drawn lotteries are not selected.
     */
    @Test
    fun drawnLottery_isNotSelected() {
        val drawn = lottery(
            "drawn",
            9_000L,
            11_000L,
            drawn = true
        )

        assertNull(selectOpenLottery(listOf(drawn), now))
    }

    /**
     * Checks that lotteries with blank IDs are excluded.
     */
    @Test
    fun blankLotteryId_isNotSelected() {
        val invalid = lottery("", 9_000L, 11_000L)

        assertNull(selectOpenLottery(listOf(invalid), now))
    }

    /**
     * Checks that eligibility takes priority over a newer scheduled lottery.
     */
    @Test
    fun openLottery_preferredOverNewerScheduledLottery() {
        val open = lottery("open", 8_000L, 11_000L)
        val future = lottery("future", 12_000L, 15_000L)

        assertEquals(
            "open",
            selectOpenLottery(listOf(open, future), now)?.id
        )
    }

    /**
     * Checks that the latest registration start wins among eligible lotteries.
     */
    @Test
    fun multipleOpenLotteries_selectsMostRecentStart() {
        val older = lottery("older", 5_000L, 11_000L)
        val newer = lottery("newer", 9_000L, 12_000L)

        assertEquals(
            "newer",
            selectOpenLottery(listOf(older, newer), now)?.id
        )
    }

    /**
     * Checks that the end timestamp itself is outside the registration period.
     */
    @Test
    fun registrationEnd_isExclusive() {
        val ending = lottery("ending", 5_000L, 10_000L)

        assertNull(selectOpenLottery(listOf(ending), now))
    }
}
