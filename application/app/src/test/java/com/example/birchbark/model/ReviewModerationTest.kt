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
}