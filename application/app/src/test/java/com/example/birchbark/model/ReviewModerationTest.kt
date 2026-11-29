package com.example.birchbark.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
/**
 * Unit tests for US 03.09.01 and US 03.10.01.
 *
 * Verifies that removing one type of content preserves the other
 * and that campsite rating totals are updated correctly.
 * These tests do not require a Firestore connection.
 */
class ReviewModerationTest {

    private val review = Review(
        campsiteId = "c1",
        entrantId = "u1",
        entrantName = "Camper",
        rating = 4,
        comment = "Violating comment",
        postedAt = 123L
    )
    /** US 03.10.01: Removing a comment preserves the rating and other fields. */
    @Test
    fun removingCommentKeepsRatingAndOtherFields() {
        assertEquals(
            review.copy(comment = ""),
            ReviewModeration.removeComment(review)
        )
    }
    /** US 03.10.01: Removing a comment without a rating leaves no review. */
    @Test
    fun removingCommentWithoutRatingDeletesReview() {
        assertNull(
            ReviewModeration.removeComment(
                review.copy(rating = null)
            )
        )
    }
    /** US 03.10.01: A rating-only review remains unchanged. */
    @Test
    fun removingCommentFromRatingOnlyLeavesItUnchanged() {
        val ratingOnly = review.copy(comment = "")

        assertEquals(
            ratingOnly,
            ReviewModeration.removeComment(ratingOnly)
        )
    }
    /** US 03.09.01: Removing a rating preserves the written review. */
    @Test
    fun removingRatingKeepsWrittenReview() {
        assertEquals(
            review.copy(rating = null),
            ReviewModeration.removeRating(review)
        )
    }
    /** US 03.09.01: Removing a rating without a comment leaves no review. */
    @Test
    fun removingRatingWithoutCommentDeletesDocument() {
        assertNull(
            ReviewModeration.removeRating(
                review.copy(comment = "")
            )
        )
    }
    /** US 03.09.01: Rating removal recalculates the campsite average. */
    @Test
    fun removingRatingUpdatesCampsiteAverage() {
        val campsite = Campsite(
            ratingTotal = 12,
            ratingCount = 3
        )

        val updated = ReviewCalculator.update(
            campsite,
            oldRating = 3,
            newRating = null
        )

        assertEquals(9, updated.ratingTotal)
        assertEquals(2, updated.ratingCount)
        assertEquals(4.5, updated.averageRating()!!, 0.001)
    }
    /** US 03.09.01: Removing the last rating leaves no average. */
    @Test
    fun removingLastRatingLeavesNoAverage() {
        val campsite = Campsite(
            ratingTotal = 4,
            ratingCount = 1
        )

        val updated = ReviewCalculator.update(
            campsite,
            oldRating = 4,
            newRating = null
        )

        assertEquals(0, updated.ratingTotal)
        assertEquals(0, updated.ratingCount)
        assertNull(updated.averageRating())
    }
}
