package com.example.birchbark

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.Review
import com.example.birchbark.model.ReviewModeration
import com.example.birchbark.model.ReviewRepository
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.model.Campsite

 /**
 * US 03.09.01, US 03.10.01: Loads the selected campsite's reviews
 * and handles confirmed rating or comment removals through
 * [ReviewRepository].
 *
 * Updates the displayed list after a successful removal
 * and reports failures to the dialog.
 *
 * @param campsiteId the Firestore ID of the selected campsite.
 * @param campsiteName the name displayed in the dialog.
 * @param onClose called when the admin closes the dialog.
 * @param ratingsMode true to moderate star ratings, false for reviews.
 * @param onRatingChanged receives the updated overall rating,
 * or 0.0 if no ratings remain.
 */
@Composable
fun AdminReviewsRoute(
    campsiteId: String,
    campsiteName: String,
    onClose: () -> Unit,
    ratingsMode: Boolean = false,
    onRatingChanged: (Double) -> Unit = {}
) {
    val repository = remember { ReviewRepository() }

    var campsiteReviews by remember(campsiteId) {
        mutableStateOf(emptyList<Review>())
    }

    var loading by remember(campsiteId) {
        mutableStateOf(true)
    }

    var loadError by remember(campsiteId) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(campsiteId) {
        repository.getAllReviews(
            campsiteId,
            object : ReviewRepository.LoadAllCallback {

                override fun onLoaded(reviews: List<Review>) {
                    campsiteReviews = reviews.map {
                        it.copy(campsiteId = campsiteId)
                    }
                    loading = false
                }

                override fun onError(error: Exception) {
                    loading = false
                    loadError = "Could not load reviews."
                }
            }
        )
    }

    AdminReviewsDialog(
        campsiteName = campsiteName,
        reviews = campsiteReviews,
        loading = loading,
        loadError = loadError,
        onClose = onClose,
        ratingsMode = ratingsMode,



        onRemoveReview = { review, finished ->

            if (ratingsMode) {
                repository.removeRating(
                    review,
                    object : ReviewRepository.RemoveRatingCallback {

                        override fun onRemoved(
                            remainingReview: Review?,
                            campsite: Campsite
                        ) {
                            campsiteReviews = campsiteReviews.mapNotNull {
                                if (it.entrantId == review.entrantId) {
                                    remainingReview
                                } else {
                                    it
                                }
                            }

                            onRatingChanged(
                                campsite.averageRating() ?: 0.0
                            )

                            finished(null)
                        }

                        override fun onError(error: Exception) {
                            finished(error)
                        }
                    }
                )
            } else {
                repository.removeComment(
                    review,
                    object : ReviewRepository.RemoveCallback {

                        override fun onRemoved() {
                            campsiteReviews = campsiteReviews.mapNotNull {
                                if (it.entrantId == review.entrantId) {
                                    ReviewModeration.removeComment(it)
                                } else {
                                    it
                                }
                            }

                            finished(null)
                        }

                        override fun onError(error: Exception) {
                            finished(error)
                        }
                    }
                )
            }
        }
    )
}
@Composable
/**
 * US 03.09.01, US 03.10.01: Displays campsite ratings or written
 * reviews and asks the admin to confirm before removing content.
 *
 * Handles loading, empty and error states without performing
 * Firestore operations directly.
 *
 * @param campsiteName the name displayed in the dialog.
 * @param reviews the campsite's loaded reviews.
 * @param loading whether reviews are still being loaded.
 * @param loadError the loading error, or null if there is no error.
 * @param onClose called when the admin closes the list.
 * @param onRemoveReview called with the selected review after
 * confirmation. The completion callback receives null on success
 * or an exception on failure.
 * @param ratingsMode true to display ratings, false for reviews.
 */
fun AdminReviewsDialog(
    campsiteName: String,
    reviews: List<Review>,
    loading: Boolean,
    loadError: String?,
    onClose: () -> Unit,
    onRemoveReview: (Review, (Exception?) -> Unit) -> Unit,
    ratingsMode: Boolean = false
) {
    var pendingReview by remember {
        mutableStateOf<Review?>(null)
    }

    var removing by remember { mutableStateOf(false) }
    var removeError by remember { mutableStateOf<String?>(null) }

    val selected = pendingReview
    val contentType = if (ratingsMode) "rating" else "review"

    val visibleReviews = reviews.filter {
        if (ratingsMode) {
            it.rating != null
        } else {
            it.comment.isNotBlank()
        }
    }

    if (selected == null) {
        AlertDialog(
            onDismissRequest = onClose,
            containerColor = BirchBarkColors.TealCard,

            title = {
                Text(
                    if (ratingsMode) {
                        "Ratings: $campsiteName"
                    } else {
                        "Reviews: $campsiteName"
                    },
                    color = BirchBarkColors.Cream
                )
            },

            text = {
                when {
                    loading -> {
                        Text("Loading ${contentType}s...")
                    }

                    loadError != null -> {
                        Text(
                            loadError,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    visibleReviews.isEmpty() -> {
                        Text(
                            if (ratingsMode) {
                                "No ratings."
                            } else {
                                "No written reviews."
                            }
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                visibleReviews,
                                key = { it.entrantId }
                            ) { review ->

                                Column(
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        review.entrantName.ifBlank {
                                            "Anonymous Camper"
                                        },
                                        color = BirchBarkColors.Gold
                                    )

                                    Text(
                                        if (ratingsMode) {
                                            "★ ${review.rating}/5"
                                        } else {
                                            review.comment
                                        },
                                        color = BirchBarkColors.Cream
                                    )

                                    TextButton(
                                        modifier = Modifier.testTag(
                                            "remove-$contentType-${review.entrantId}"
                                        ),
                                        onClick = {
                                            pendingReview = review
                                            removeError = null
                                        }
                                    ) {
                                        Text("Remove $contentType")
                                    }
                                }
                            }
                        }
                    }
                }
            },

            confirmButton = {
                TextButton(onClick = onClose) {
                    Text("Close")
                }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = {
                if (!removing) {
                    pendingReview = null
                }
            },

            containerColor = BirchBarkColors.TealCard,

            title = {
                Text("Remove $contentType?")
            },

            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (ratingsMode) {
                            "Remove this rating? Any written review will be kept."
                        } else {
                            "Remove this written review? Any star rating will be kept."
                        }
                    )

                    Text(
                        if (ratingsMode) {
                            "★ ${selected.rating}/5"
                        } else {
                            selected.comment
                        }
                    )

                    removeError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },

            confirmButton = {
                TextButton(
                    enabled = !removing,
                    modifier = Modifier.testTag(
                        "confirm-$contentType-removal"
                    ),

                    onClick = {
                        removing = true
                        removeError = null

                        onRemoveReview(selected) { error ->
                            removing = false

                            if (error == null) {
                                pendingReview = null
                            } else {
                                removeError = error.localizedMessage
                                    ?: "Could not remove $contentType."
                            }
                        }
                    }
                ) {
                    Text(if (removing) "Removing..." else "Remove")
                }
            },

            dismissButton = {
                TextButton(
                    enabled = !removing,
                    modifier = Modifier.testTag(
                        "cancel-$contentType-removal"
                    ),
                    onClick = {
                        pendingReview = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
