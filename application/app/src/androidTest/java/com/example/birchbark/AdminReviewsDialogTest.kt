package com.example.birchbark

import androidx.compose.runtime.*
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.birchbark.model.Review
import com.example.birchbark.model.ReviewModeration
import com.example.birchbark.ui.theme.BirchBarkTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
/**
 * Compose UI tests for US 03.09.01 and US 03.10.01.
 *
 * Verifies review filtering, removal confirmation, cancellation,
 * error handling and updates to the displayed list.
 * Uses in-memory reviews and a simulated removal callback
 * instead of Firestore.
 */
@RunWith(AndroidJUnit4::class)
class AdminReviewsDialogTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val violating = Review(
        campsiteId = "c1",
        entrantId = "u1",
        entrantName = "Camper One",
        rating = 4,
        comment = "Violating comment"
    )

    private val other = Review(
        campsiteId = "c1",
        entrantId = "u2",
        entrantName = "Camper Two",
        comment = "Nice campsite"
    )

    private var removalCalls = 0
    /**
 * Displays the moderation dialog with test data and simulates
 * successful or failed removal operations.
 *
 * @param fail true to simulate a removal error.
 * @param initialReviews the reviews supplied to the dialog.
 * @param ratingsMode true to test ratings, false to test reviews.
 */
    private fun show(
        fail: Boolean = false,
        initialReviews: List<Review> = listOf(violating, other),
        ratingsMode: Boolean = false
    ) {
        composeRule.setContent {

            var reviews by remember {
                mutableStateOf(initialReviews)
            }

            BirchBarkTheme {
                AdminReviewsDialog(
                    campsiteName = "Whistlers",
                    reviews = reviews,
                    loading = false,
                    loadError = null,
                    onClose = {},
                    onRemoveReview = { review, finished ->

                        removalCalls++

                        if (fail) {
                            finished(
                                IllegalStateException("Removal failed")
                            )
                        } else {
                            reviews = reviews.mapNotNull {
                                if (it.entrantId == review.entrantId) {
                                    if (ratingsMode) {
                                        ReviewModeration.removeRating(it)
                                    } else {
                                        ReviewModeration.removeComment(it)
                                    }
                                } else {
                                    it
                                }
                            }

                            finished(null)
                        }
                    },
                    ratingsMode = ratingsMode,
                )
            }
        }
    }
    /** US 03.10.01: Displays written reviews but excludes rating-only entries. */
    @Test
    fun writtenReviewsAreVisibleButRatingOnlyIsNot() {
        show(
            initialReviews = listOf(
                violating,
                other.copy(rating = 5, comment = "")
            )
        )

        composeRule.onNodeWithText("Violating comment")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("remove-review-u2")
            .assertDoesNotExist()
    }
    /** US 03.10.01: Cancelling confirmation does not remove the review. */
    @Test
    fun cancellingDoesNotRemoveReview() {
        show()

        composeRule.onNodeWithTag("remove-review-u1")
            .performClick()

        composeRule.onNodeWithText("Remove review?")
            .assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(0, removalCalls)
        }

        composeRule.onNodeWithTag("cancel-review-removal")
            .performClick()

        composeRule.onNodeWithText("Violating comment")
            .assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(0, removalCalls)
        }
    }
    /** US 03.10.01: Confirmation removes only the selected review. */
    @Test
    fun confirmationRemovesOnlySelectedReview() {
        show()

        composeRule.onNodeWithTag("remove-review-u1")
            .performClick()

        composeRule.onNodeWithTag("confirm-review-removal")
            .performClick()

        composeRule.onNodeWithText("Violating comment")
            .assertDoesNotExist()

        composeRule.onNodeWithText("Nice campsite")
            .assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(1, removalCalls)
        }
    }
    /** US 03.10.01: Failed removal displays an error and preserves the review. */
    @Test
    fun failedRemovalKeepsReview() {
        show(fail = true)

        composeRule.onNodeWithTag("remove-review-u1")
            .performClick()

        composeRule.onNodeWithTag("confirm-review-removal")
            .performClick()

        composeRule.onNodeWithText("Removal failed")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("cancel-review-removal")
            .performClick()

        composeRule.onNodeWithText("Violating comment")
            .assertIsDisplayed()
    }
    /** US 03.10.01: Removing the last review displays the empty state. */
    @Test
    fun emptyStateAfterRemovingLastReview() {
        show(
            initialReviews = listOf(
                violating.copy(rating = null)
            )
        )

        composeRule.onNodeWithTag("remove-review-u1")
            .performClick()

        composeRule.onNodeWithTag("confirm-review-removal")
            .performClick()

        composeRule.onNodeWithText("No written reviews.")
            .assertIsDisplayed()
    }
    /** US 03.09.01: Ratings mode excludes reviews without star ratings. */
    @Test
    fun ratingsModeDisplaysOnlyRatings() {
        show(ratingsMode = true)

        composeRule.onNodeWithText("★ 4/5")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("remove-rating-u2")
            .assertDoesNotExist()
    }
    /** US 03.09.01: Cancelling confirmation preserves the rating. */
    @Test
    fun cancellingRatingRemovalKeepsRating() {
        show(ratingsMode = true)

        composeRule.onNodeWithTag("remove-rating-u1")
            .performClick()

        composeRule.onNodeWithText("Remove rating?")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("cancel-rating-removal")
            .performClick()

        composeRule.onNodeWithText("★ 4/5")
            .assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(0, removalCalls)
        }
    }    
    /** US 03.09.01: Confirmed removal hides the selected rating. */
    @Test
    fun confirmingRatingRemovalRemovesSelectedRating() {
        show(ratingsMode = true)

        composeRule.onNodeWithTag("remove-rating-u1")
            .performClick()

        composeRule.onNodeWithTag("confirm-rating-removal")
            .performClick()

        composeRule.onNodeWithText("★ 4/5")
            .assertDoesNotExist()

        composeRule.onNodeWithText("No ratings.")
            .assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(1, removalCalls)
        }
    }
}
