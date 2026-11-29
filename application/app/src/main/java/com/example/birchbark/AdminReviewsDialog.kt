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

/**
 * Loads reviews for the selected campsite and handles repository requests.
 */
@Composable
fun AdminReviewsRoute(
    campsiteId: String,
    campsiteName: String,
    onClose: () -> Unit
) {
    val repository = remember { ReviewRepository() }

    var campsiteReviews by remember(campsiteId) {
        mutableStateOf(emptyList<Review>())
    }

    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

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
        onRemoveReview = { review, finished ->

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
    )
}
/**
 * US 03.10.01: Allows an admin to view and remove written reviews.
 */
@Composable
fun AdminReviewsDialog(
    campsiteName: String,
    reviews: List<Review>,
    loading: Boolean,
    loadError: String?,
    onClose: () -> Unit,
    onRemoveReview: (Review, (Exception?) -> Unit) -> Unit
) {
    var pendingReview by remember {
        mutableStateOf<Review?>(null)
    }

    var removing by remember { mutableStateOf(false) }
    var removeError by remember { mutableStateOf<String?>(null) }

    val selected = pendingReview
    val writtenReviews = reviews.filter {
        it.comment.isNotBlank()
    }

    if (selected == null) {
        AlertDialog(
            onDismissRequest = onClose,
            containerColor = BirchBarkColors.TealCard,

            title = {
                Text(
                    "Reviews: $campsiteName",
                    color = BirchBarkColors.Cream
                )
            },

            text = {
                when {
                    loading -> {
                        Text("Loading reviews...")
                    }

                    loadError != null -> {
                        Text(
                            loadError,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    writtenReviews.isEmpty() -> {
                        Text("No written reviews.")
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                writtenReviews,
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
                                        review.comment,
                                        color = BirchBarkColors.Cream
                                    )

                                    TextButton(
                                        modifier = Modifier.testTag(
                                            "remove-review-${review.entrantId}"
                                        ),
                                        onClick = {
                                            pendingReview = review
                                            removeError = null
                                        }
                                    ) {
                                        Text("Remove review")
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
                Text("Remove review?")
            },

            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Remove this written review? Any star rating will be kept."
                    )

                    Text(selected.comment)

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
                    modifier = Modifier.testTag("confirm-review-removal"),

                    onClick = {
                        removing = true
                        removeError = null

                        onRemoveReview(selected) { error ->
                            removing = false

                            if (error == null) {
                                pendingReview = null
                            } else {
                                removeError = error.localizedMessage
                                    ?: "Could not remove review."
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
                    modifier = Modifier.testTag("cancel-review-removal"),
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