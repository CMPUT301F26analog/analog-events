package com.example.birchbark.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewModerationTest {

    private val review = Review(
        campsiteId = "c1",
        entrantId = "u1",
        entrantName = "Camper",
        rating = 4,
        comment = "Violating comment",
        postedAt = 123L
    )

    @Test
    fun removingCommentKeepsRatingAndOtherFields() {
        assertEquals(
            review.copy(comment = ""),
            ReviewModeration.removeComment(review)
        )
    }

    @Test
    fun removingCommentWithoutRatingDeletesReview() {
        assertNull(
            ReviewModeration.removeComment(
                review.copy(rating = null)
            )
        )
    }

    @Test
    fun removingCommentFromRatingOnlyLeavesItUnchanged() {
        val ratingOnly = review.copy(comment = "")

        assertEquals(
            ratingOnly,
            ReviewModeration.removeComment(ratingOnly)
        )
    }
    @Test
    fun removingRatingKeepsWrittenReview() {
        assertEquals(
            review.copy(rating = null),
            ReviewModeration.removeRating(review)
        )
    }

    @Test
    fun removingRatingWithoutCommentDeletesDocument() {
        assertNull(
            ReviewModeration.removeRating(
                review.copy(comment = "")
            )
        )
    }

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