package com.example.birchbark.model

/**
 * US 03.09.01, US 03.10.01: Determines what remains when an admin
 * removes a rating or written review without changing the other content.
 * These helpers do not access Firestore.
 */
object ReviewModeration {
/**
 * US 03.10.01: Clears the written comment and preserves any star rating.
 *
 * @param review the current review.
 * @return the remaining rating-only review, or null if no rating remains.
 */
    fun removeComment(review: Review): Review? {
        return if (review.rating == null) {
            null
        } else {
            review.copy(comment = "")
        }
    }
/**
 * US 03.09.01: Clears the star rating and preserves any written comment.
 *
 * @param review the current review.
 * @return the remaining written review, or null if no comment remains.
 */
    fun removeRating(review: Review): Review? {
        return if (review.comment.isBlank()) {
            null
        } else {
            review.copy(rating = null)
        }
    }
}
