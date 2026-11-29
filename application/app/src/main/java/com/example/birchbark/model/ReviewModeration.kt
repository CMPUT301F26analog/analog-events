package com.example.birchbark.model

/** Determines what remains after an admin moderates a review. */
object ReviewModeration {

    fun removeComment(review: Review): Review? {
        return if (review.rating == null) {
            null
        } else {
            review.copy(comment = "")
        }
    }
    fun removeRating(review: Review): Review? {
        return if (review.comment.isBlank()) {
            null
        } else {
            review.copy(rating = null)
        }
    }
}