package com.example.birchbark

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.ColumnScope
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.Campsite
import com.example.birchbark.model.CampsiteRepository
import com.example.birchbark.model.CampsiteImage
import com.example.birchbark.model.ImageRepository
import com.example.birchbark.ui.theme.BirchBarkTheme
// Additional imports for filter
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.semantics.Role
import com.example.birchbark.model.Lottery
import com.example.birchbark.ui.theme.GlyphIcon
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource

/**
 * Loads and displays campsites for an admin to browse, filter, inspect, and remove
 * (US 03.01.01, US 03.04.01). Admins can also moderate ratings and written reviews
 * (US 03.09.01, US 03.10.01), and the displayed rating refreshes after removal.
 *
 * Campsite photos are loaded from the `images` collection and matched by `campsiteId`.
 * The screen tracks loading, errors, filter state, and the selected campsite locally.
 *
 * See prompts #022, #024, #026, and #042 in LLM.md (admin campsite browsing, cards, location filtering, and confirmed removal).
 */
@Composable
fun AdminCampsitesScreen() {


    var campsites by remember {
        mutableStateOf(emptyList<CampsitePreview>())
    }
    // Tracks whether the campsite request is still running.
    var isLoading by remember { mutableStateOf(true) }
    // Stores a message to show if Firebase cannot load the campsite list.
    var loadError by remember { mutableStateOf<String?>(null) }

    // Loads the campsite documents when this screen first appears.
    LaunchedEffect(Unit) {
        // Reads all campsite documents from the Firestore campsites collection.
        Firebase.firestore.collection("campsites")
            .get()
            .addOnSuccessListener { result ->
                // Turns each Firestore document into the smaller object used by the UI.
                // Documents without a name are skipped because the card needs a name.
                campsites = result.documents.mapNotNull { document ->
                    val name = document.getString("name") ?: return@mapNotNull null
                    val ratingCount =
                        (document.get("ratingCount") as? Number)?.toInt() ?: 0
                    val ratingTotal =
                        (document.get("ratingTotal") as? Number)?.toDouble() ?: 0.0

                    // Uses the Firestore field names to fill in the campsite card details.
                    CampsitePreview(
                        campsiteId = document.id,
                        coverImageId = document.getString("coverImageId"),
                        name = name,
                        location = document.getString("location") ?: "",
                        rating = if (ratingCount > 0) ratingTotal / ratingCount else 0.0,
                        ownerId = document.getString("ownerId") ?: "",
                        keywords = (document.get("tags") as? List<*>)
                            ?.filterIsInstance<String>()
                            ?.joinToString(" ") ?: "",
                        currentCapacity = ((document.get("currentCapacity") ?: document.get("maxOccupancy")) as? Number)?.toInt() ?: 0
                    )
                }
                // Loads uploaded images and attaches the first matching campsite photo.
                ImageRepository().getAllImages(object : ImageRepository.ListCallback {
                    override fun onLoaded(imagesFromFirestore: List<CampsiteImage>) {
                        val imagesByCampsite = imagesFromFirestore
                            .filter { it.campsiteId.isNotBlank() && it.data.isNotBlank() }
                            .groupBy { it.campsiteId }

                        campsites = campsites.map { campsite ->
                            val photos = imagesByCampsite[campsite.campsiteId].orEmpty()
                            val cover = ImageRepository.selectedCover(photos, campsite.coverImageId)
                                ?: photos.firstOrNull()?.data
                            campsite.copy(imageData = cover)
                        }
                    }

                    override fun onError(error: Exception) {
                        // Keep the campsite cards usable if the image query fails.
                    }
                })
                isLoading = false
            }
            .addOnFailureListener { error ->
                loadError = error.localizedMessage ?: "Could not load campsites."
                isLoading = false
            }
    }

    var appliedFilters by remember { mutableStateOf(CampsiteFilters()) }
    var draftFilters by remember { mutableStateOf(CampsiteFilters()) }
    var showFilters by remember { mutableStateOf(false) }
    var selectedCampsite by remember {
        mutableStateOf<CampsitePreview?>(null)
    }

    // functionality to have mutable list for lotteries and lottery error
    // Used for the active lottery campsite filter for admin camp searches
    var lotteries by remember { mutableStateOf<List<Lottery>?>(null) }
    var lotteryError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(appliedFilters.activeLotteryOnly) {
        lotteries = null
        lotteryError = null

        val listener = if (appliedFilters.activeLotteryOnly) {
            Firebase.firestore.collection("lotteries").addSnapshotListener { snapshot, error ->
                lotteryError = error?.localizedMessage
                lotteries = snapshot?.toObjects(Lottery::class.java)
            }
        } else null

        onDispose { listener?.remove() }
    }

    val now = System.currentTimeMillis()
    val activeCampsiteIds = lotteries.orEmpty()
        .filter { lottery ->
            !lottery.drawn &&
                    now >= lottery.registrationStart &&
                    now < lottery.registrationEnd
        }
        .flatMap { it.campsiteIds }
        .toSet()

    // Keeps only campsites that match every filter the admin has applied.
    val visibleCampsites = campsites.filter { campsite ->
        val minCurrentCapacity = appliedFilters.minCurrentCapacity.toIntOrNull()
        val maxCurrentCapacity = appliedFilters.maxCurrentCapacity.toIntOrNull()
        val minRating = appliedFilters.minRating.toDoubleOrNull()

        (appliedFilters.location.isBlank() ||
                campsite.location.contains(appliedFilters.location, true)) &&
                (appliedFilters.keywords.isBlank() ||
                        campsite.name.contains(appliedFilters.keywords, true) ||
                        campsite.location.contains(appliedFilters.keywords, true) ||
                        campsite.keywords.contains(appliedFilters.keywords, true)) &&
                (minCurrentCapacity == null || campsite.currentCapacity >= minCurrentCapacity) &&
                (maxCurrentCapacity == null || campsite.currentCapacity <= maxCurrentCapacity) &&
                (minRating == null || campsite.rating >= minRating) &&
                (!appliedFilters.activeLotteryOnly || campsite.campsiteId in activeCampsiteIds) }

    // Applies the same text, cursor, and border colors to the filter fields.
    val filterFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Cream,
        unfocusedTextColor = Cream,
        focusedLabelColor = Cream,
        unfocusedLabelColor = Cream.copy(alpha = 0.7f),
        cursorColor = Cream,
        focusedBorderColor = Cream,
        unfocusedBorderColor = Cream.copy(alpha = 0.5f))

//Scaffold gives a screen a standard layout structure with places for things like a top bar,
// bottom bar, and floating button

    // Sets the screen background and gives the content padding around the scaffold.
    Scaffold(containerColor = DarkGreen) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 16.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) { Text(
                text = "Campsites",
                style = MaterialTheme.typography.titleLarge,
                color = Gold
            )

                TextButton(
                    modifier = Modifier.testTag("campsite-filter-button"),
                    // Starts a new filter edit using the filters that are already applied.
                    onClick = {
                        draftFilters = appliedFilters
                        showFilters = true
                    }) { Icon(
                    painter = painterResource(R.drawable.ic_filter_tune),
                    contentDescription = "Filter campsites",
                    tint = Gold
                ) } }

            // Shows different content depending on whether loading succeeded or found results.
            if (isLoading) {
                Text("Loading campsites...", color = Cream)
            } else if (loadError != null) {
                Text(loadError ?: "Could not load campsites.", color = Cream)
            } else if (appliedFilters.activeLotteryOnly && lotteryError != null) {
                Text("Could not load lotteries: $lotteryError", color = Cream)
            } else if (appliedFilters.activeLotteryOnly && lotteries == null) {
                Text("Loading lotteries...", color = Cream)
            } else if (visibleCampsites.isEmpty()) {
                Text(
                    text = "No campsites match these filters.",
                    color = Cream,
                    modifier = Modifier.padding(20.dp)
                )
            }
            else {
                AdminCampsiteBrowseContent(
                    campsites = visibleCampsites,
                    onCampsiteSelected = { selectedCampsite = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    // Shows the filter dialog while the admin chooses campsite search options.
    if (showFilters) {
        AlertDialog(
            onDismissRequest = { showFilters = false },
            containerColor = TealCard,
            title = {
                Text("Filter campsites", color = Cream)
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 450.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp))
                { OutlinedTextField(
                    modifier = Modifier.testTag("campsite-location-field"),
                    value = draftFilters.location,

                    onValueChange = {
                        draftFilters = draftFilters.copy(location = it)
                    },
                    label = { Text("Location") },
                    singleLine = true,colors = filterFieldColors)

                    OutlinedTextField(modifier = Modifier.testTag("campsite-keywords-field"),
                        value = draftFilters.keywords,
                        onValueChange = {
                            draftFilters = draftFilters.copy(keywords = it)
                        },
                        label = { Text("Keywords") },
                        singleLine = true,colors = filterFieldColors)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = draftFilters.minCurrentCapacity,
                            onValueChange = {
                                draftFilters = draftFilters.copy(minCurrentCapacity = it) },
                            label = { Text("Min current capacity") },
                            singleLine = true,colors = filterFieldColors)

                        OutlinedTextField(
                            modifier = Modifier.weight(1f),
                            value = draftFilters.maxCurrentCapacity,
                            onValueChange = {
                                draftFilters = draftFilters.copy(maxCurrentCapacity = it) },
                            label = { Text("Max current capacity") },
                            singleLine = true,colors = filterFieldColors) }

                    OutlinedTextField(
                        value = draftFilters.minRating,
                        onValueChange = { draftFilters = draftFilters.copy(minRating = it) },
                        label = { Text("Minimum rating (1–5)") },
                        singleLine = true,
                        colors = filterFieldColors
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = draftFilters.activeLotteryOnly,
                                role = Role.Checkbox,
                                onValueChange = {
                                    draftFilters = draftFilters.copy(activeLotteryOnly = it)
                                }
                            )
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = draftFilters.activeLotteryOnly,
                            onCheckedChange = null
                        )
                        Text("Active lotteries only", color = Cream)
                    }
                } // Column
            }, // AlertDialog text
            // Saves the draft values as the active filters when Apply is tapped.
            confirmButton = {
                TextButton(modifier = Modifier.testTag("apply-campsite-filters"),
                    onClick = {
                        appliedFilters = draftFilters
                        showFilters = false
                    }) {
                    Text("Apply Filters", color = Gold) } },
            dismissButton = {
                TextButton(onClick = { showFilters = false }) {
                    Text("Cancel", color = Cream) } }) }

    // US 01.12.01: reuse the same moderation dialog for ordinary browsing and QR scans.
    selectedCampsite?.let { campsite ->
        AdminCampsiteDetailsFlow(
            campsite = campsite,
            onClose = { selectedCampsite = null },
            onDeleted = {
                campsites = campsites.filterNot { it.campsiteId == campsite.campsiteId }
                selectedCampsite = null
            },
            onRatingChanged = { rating ->
                campsites = campsites.map {
                    if (it.campsiteId == campsite.campsiteId) {
                        it.copy(rating = rating)
                    } else {
                        it
                    }
                }

                selectedCampsite = selectedCampsite?.copy(rating = rating)
            }
        )
    }
}

/**
 * US 01.12.01, US 03.01.01, US 03.04.01, US 03.09.01, US 03.10.01:
 * Adapts a QR-resolved campsite to the shared admin details, deletion and
 * rating/review moderation UI. No entrant actions are exposed.
 * See prompt #042 in LLM.md (confirmed campsite removal).
 * @param campsite current campsite returned from the server.
 * @param onClose returns to the admin's previous screen.
 * @param onDeleted closes the QR dialog and refreshes admin data after deletion.
 */
@Composable
fun AdminScannedCampsiteDetails(
    campsite: Campsite,
    onClose: () -> Unit,
    onDeleted: () -> Unit = onClose
) {
    AdminCampsiteDetailsFlow(
        campsite = CampsitePreview(
            campsiteId = campsite.id,
            name = campsite.name,
            location = campsite.location,
            rating = campsite.averageRating() ?: 0.0,
            ownerId = campsite.ownerId,
            keywords = campsite.tags.joinToString(" "),
            currentCapacity = campsite.maxOccupancy
        ),
        onClose = onClose,
        onDeleted = onDeleted
    )
}

/**
 * US 03.01.01, US 03.04.01, US 03.09.01, US 03.10.01:
 * Shared admin campsite details, confirmed deletion and rating/review moderation flow.
 * See prompts #034 and #042 in LLM.md (owner profile lookup and confirmed campsite removal).
 * @param campsite preview of the selected campsite.
 * @param onClose closes the details without deletion.
 * @param onDeleted called after the server confirms deletion.
 * @param onRatingChanged receives the updated overall rating after rating removal.
 */
@Composable
private fun AdminCampsiteDetailsFlow(
    campsite: CampsitePreview,
    onClose: () -> Unit,
    onDeleted: () -> Unit,
    onRatingChanged: (Double) -> Unit = {}
) {
    val finishDeletion = onDeleted
    var confirming by remember(campsite.campsiteId) { mutableStateOf(false) }

    var showingReviews by remember(campsite.campsiteId) {
        mutableStateOf(false)
    }
    var ratingsMode by remember(campsite.campsiteId) {
        mutableStateOf(false)
    }
    var displayedRating by remember(campsite.campsiteId) {
        mutableStateOf(campsite.rating)
    }

    var deleting by remember(campsite.campsiteId) { mutableStateOf(false) }
    var deleteError by remember(campsite.campsiteId) { mutableStateOf<String?>(null) }
    var ownerName by remember(campsite.campsiteId) {
        mutableStateOf(if (campsite.ownerId.isBlank()) "Owner unavailable" else "Loading owner…")
    }

    // The campsite stores an owner profile ID. Resolve it to a readable name for the dialog.
    LaunchedEffect(campsite.ownerId) {
        if (campsite.ownerId.isBlank()) {
            ownerName = "Owner unavailable"
        } else {
            Firebase.firestore.collection("users").document(campsite.ownerId).get()
                .addOnSuccessListener { ownerDocument ->
                    val firstName = ownerDocument.getString("firstName").orEmpty()
                    val lastName = ownerDocument.getString("lastName").orEmpty()
                    val fullName = listOf(firstName, lastName)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    ownerName = ownerDocument.getString("userName")
                        ?.takeIf { it.isNotBlank() }
                        ?: fullName.takeIf { it.isNotBlank() }
                                ?: ownerDocument.getString("displayName")
                            ?.takeIf { it.isNotBlank() }
                                ?: "Owner name unavailable"
                }
                .addOnFailureListener {
                    ownerName = "Owner name unavailable"
                }
        }
    }

    if (showingReviews) {
        AdminReviewsRoute(
            campsiteId = campsite.campsiteId,
            campsiteName = campsite.name,
            ratingsMode = ratingsMode,
            onClose = {
                showingReviews = false
            },
            onRatingChanged = { rating ->
                displayedRating = rating
                onRatingChanged(rating)
            }
        )
        return
    }

    if (!confirming) {
        AlertDialog(
            onDismissRequest = onClose,
            containerColor = TealCard,
            title = { Text(campsite.name, color = Cream) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Location: ${campsite.location}", color = Cream)
                    Text("Owner: $ownerName", color = Cream)
                    Text("Rating: ★ $displayedRating", color = Gold)
                    Text("Current capacity: ${campsite.currentCapacity}", color = Cream)

                    TextButton(
                        modifier = Modifier.testTag("admin-view-reviews"),
                        onClick = {
                            ratingsMode = false
                            showingReviews = true
                        }
                    ) {
                        Text("View reviews", color = Gold)
                    }

                    TextButton(
                        modifier = Modifier.testTag("admin-view-ratings"),
                        onClick = {
                            ratingsMode = true
                            showingReviews = true
                        }
                    ) {
                        Text("View ratings", color = Gold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = true; deleteError = null },
                    modifier = Modifier.testTag("adminQrDeleteButton")) { Text("Delete campsite", color = Gold) }
            },
            confirmButton = {
                TextButton(onClick = onClose, modifier = Modifier.testTag("adminQrCloseButton")) { Text("Close", color = Gold) }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = { if (!deleting) { confirming = false; deleteError = null } },
            containerColor = TealCard,
            title = { Text("Delete campsite?", color = Cream) },
            text = { Column {
                Text("Delete ${campsite.name} from the campsites?", color = Cream)
                deleteError?.let { Text(it, color = Cream) }
            } },
            confirmButton = {
                TextButton(enabled = !deleting, onClick = {
                    deleting = true
                    deleteError = null
                    CampsiteRepository().deleteCampsite(campsite.campsiteId, object : CampsiteRepository.DeleteCallback {
                        override fun onDeleted() { deleting = false; finishDeletion() }
                        override fun onError(error: Exception) {
                            deleting = false
                            deleteError = error.localizedMessage ?: "Could not delete campsite."
                        }
                    })
                }) { Text("Delete", color = Gold) }
            },
            dismissButton = {
                TextButton(enabled = !deleting, onClick = { confirming = false; deleteError = null }) { Text("Cancel", color = Cream) }
            }
        )
    }
}
/**
 * Displays campsite cards for admin browsing without loading data from Firebase.
 *
 * @param campsites campsites to display.
 * @param onCampsiteSelected called when the admin opens a campsite's details.
 */
@Composable
internal fun ColumnScope.AdminCampsiteBrowseContent(
    campsites: List<CampsitePreview>,
    onCampsiteSelected: (CampsitePreview) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 20.dp,
            vertical = 12.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(campsites) { campsite ->
            CampsiteCard(campsite) {
                onCampsiteSelected(campsite)
            }
        }
    }
}
/**
 * Displays a campsite photo when one is available, with its rating, name, location, and details action.
 *
 * See prompt #024 in LLM.md (campsite card content and details action).
 * @param campsite campsite values displayed in the card.
 * @param onDetailsClick called when the admin opens the campsite details.
 */
@Composable
private fun CampsiteCard(
    campsite: CampsitePreview,
    onDetailsClick: () -> Unit
) { Card(
    modifier = Modifier
        .width(290.dp)
        .height(460.dp),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = TealCard)) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF547B75),
                        Color(0xFF294B47),
                        Color(0xFF172D2C))))) {
        val campsiteBitmap = remember(campsite.imageData) {
            campsite.imageData?.let(::decodeCampsiteImage)
        }
        if (campsiteBitmap != null) {
            Image(
                bitmap = campsiteBitmap.asImageBitmap(),
                contentDescription = "Photo of ${campsite.name}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = "No photo available",
                color = Cream,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        Text(
            text = "★ ${campsite.rating}",
            color = DarkGreen,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .background(Gold, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp))
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Color(0x990F2221))
                .padding(18.dp))
        {  Text(
            text = campsite.name,
            style = MaterialTheme.typography.headlineSmall,
            color = Cream)

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = campsite.location,
                style = MaterialTheme.typography.bodyMedium,
                color = Cream)

            val detailsInteraction = remember { MutableInteractionSource() }
            val detailsPressed by detailsInteraction.collectIsPressedAsState()

            Button(
                onClick = onDetailsClick,
                interactionSource = detailsInteraction,
                modifier = Modifier
                    .testTag("campsite-details-${campsite.name}")
                    .align(Alignment.End)
                    .padding(top = 12.dp)
                    .width(48.dp)
                    .height(28.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (detailsPressed) Gold else DarkGreen.copy(alpha = 0.75f),
                    contentColor = if (detailsPressed) Color.Black else Gold
                )
            ) { GlyphIcon("→", modifier = Modifier.offset(y = (-6).dp)) } } } } }


/**
 * UI-ready campsite information loaded from Firestore or adapted from a [Campsite].
 *
 * @property campsiteId Firestore document ID used to remove the campsite.
 * @property name campsite name shown in the card and details dialog.
 * @property location campsite location shown and used by location filtering.
 * @property rating average rating shown in the card and details dialog.
 * @property ownerId campsite owner's profile document ID, used to look up the owner's name.
 * @property keywords searchable tags used by the keyword filter.
 * @property currentCapacity current capacity value used by capacity filters and details.
 * @property imageData Base64 image data for this campsite, if an uploaded photo is available.
 * @property coverImageId selected gallery photo for this campsite.
 */
internal data class CampsitePreview(
    val campsiteId: String,
    val name: String,
    val location: String,
    val rating: Double,
    val ownerId: String,
    val keywords: String = "",
    val currentCapacity: Int = 0,
    val imageData: String? = null,
    val coverImageId: String? = null
)

/**
 * Decodes an uploaded Base64 image so Compose can render it in a campsite card.
 * Returns null when the stored image data is missing or invalid.
 */
private fun decodeCampsiteImage(data: String): Bitmap? =
    runCatching {
        val encodedData = data.substringAfter(",", data)
        val bytes = Base64.decode(encodedData, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()

/**
 * Draft or applied filter values entered by the admin.
 * Blank values do not restrict results. Numeric inputs remain strings while being edited.
 *
 * See prompt #026 in LLM.md (location filtering).
 * @property location case-insensitive location text to match.
 * @property keywords text matched against campsite name, location, and tags.
 * @property minCurrentCapacity lower bound for current capacity, when entered.
 * @property maxCurrentCapacity upper bound for current capacity, when entered.
 * @property minRating minimum average rating, when entered.
 * @property activeLotteryOnly shows campsites with open lottery registration.
 */
private data class CampsiteFilters(
    val location: String = "",
    val keywords: String = "",
    val minCurrentCapacity: String = "",
    val maxCurrentCapacity: String = "",
    val minRating: String = "",
    val activeLotteryOnly: Boolean = false
)

/** Renders campsite cards independently so tests can supply sample data without Firebase. */
@Composable
internal fun AdminCampsiteBrowseContent(
    campsites: List<CampsitePreview>,
    onCampsiteSelected: (CampsitePreview) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(campsites) { campsite ->
            CampsiteCard(campsite) { onCampsiteSelected(campsite) }
        }
    }
}

private val DarkGreen = Color(0xFF1B3232)
private val TealCard = Color(0xFF244746)
private val Gold = Color(0xFFD6A266)
private val Cream = Color(0xFFFFFBF5)
/**
 * Renders the admin campsite screen in Android Studio's preview.
 * The screen uses Firestore for its data, so a successful preview requires Firebase setup.
 */
@Preview(showBackground = true)
@Composable
internal fun AdminCampsitesScreenPreview() {
    BirchBarkTheme {
        AdminCampsitesScreen()
    }
}

