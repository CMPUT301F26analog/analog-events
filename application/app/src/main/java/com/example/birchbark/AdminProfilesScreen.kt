package com.example.birchbark
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.platform.testTag
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.birchbark.ui.theme.BirchBarkTheme
import com.example.birchbark.ui.theme.GlyphIcon
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource

/**
 * Displays user profiles from the Firestore `users` collection and lets an admin
 * browse, filter, sort, inspect, remove profiles, and block policy-violating owners
 * (US 03.02.01, US 03.05.01, US 03.07.01).
 *
 * Loads campsites from `campsites` to match each campsite's `ownerId` to a user
 * document ID, and matches profile photos from uploaded image records by `ownerId`
 * (falling back to initials when no photo is available).
 * The card reads photobytes from users/{fid}.profileImage, byteMap and decode was removed as it
 * was redundant.
 */
@Composable
fun AdminProfilesScreen() {
    // This holds the profile that the admin picked to delete.
    var profileToDelete by remember {
        mutableStateOf<ProfilePreview?>(null)
    }
    // Holds the owner selected for blocking and removal.
    var profileToBlock by remember {
        mutableStateOf<ProfilePreview?>(null)
    }
    // Displays errors from the owner-blocking operation.
    var blockError by remember { mutableStateOf<String?>(null) }
    // Prevents duplicate block requests while one is running.
    var isBlocking by remember { mutableStateOf(false) }
    // This is used to show an error if Firebase cannot delete the profile.
    var deleteError by remember { mutableStateOf<String?>(null) }
    var profiles by remember { mutableStateOf(emptyList<ProfilePreview>()) }
    var campsiteData by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    // Tracks whether the profile and campsite information is still being loaded.
    var isLoading by remember { mutableStateOf(true) }
    // Stores a message to show if either Firebase request fails.
    var loadError by remember { mutableStateOf<String?>(null) }
    // Runs the Firebase requests when this screen first appears.
    LaunchedEffect(Unit) {
        val db = Firebase.firestore

        // Campsites are loaded first so their owner IDs can be matched to users.
        db.collection("campsites")
            .get()
            .addOnSuccessListener { campsiteResult ->
                val campsiteByOwnerId = campsiteResult.documents.mapNotNull { campsite ->
                    val ownerId = campsite.getString("ownerId")
                        ?: return@mapNotNull null
                    val name = campsite.getString("name")
                        ?: return@mapNotNull null
                    val location = campsite.getString("location") ?: ""

                    ownerId to (name to location)
                }.toMap()

                campsiteData = campsiteResult.documents.mapNotNull { campsite ->
                    val name = campsite.getString("name")
                        ?: return@mapNotNull null
                    name to (campsite.getString("location") ?: "")
                }

                // Each users document ID is compared with campsite ownerId values.
                db.collection("users")
                    .get()
                    .addOnSuccessListener { userResult ->
                        profiles = userResult.documents.map { user ->
                            val ownedCampsite = campsiteByOwnerId[user.id]
                            val roles = (user.get("roles") as? List<*>)
                                ?.filterIsInstance<String>()
                                .orEmpty()

                            ProfilePreview(
                                userId = user.id,
                                authUid = user.getString("authUid").orEmpty(),
                                name = listOfNotNull(
                                    user.getString("firstName"),
                                    user.getString("lastName")
                                ).joinToString(" ").ifBlank { "Unnamed user" },
                                email = user.getString("email") ?: "",
                                phone = user.getString("phoneNumber") ?: "",
                                imageData = user.getBlob("profileImage")?.toBytes(),
                                role = roles.joinToString(", ").ifBlank { "Unknown" },
                                campsite = ownedCampsite?.first ?: "",
                                area = ownedCampsite?.second ?: ""
                            )
                        }
                        isLoading = false
                    }
                    .addOnFailureListener { error ->
                        loadError = error.localizedMessage ?: "Could not load profiles."
                        isLoading = false } }
            .addOnFailureListener { error ->
                loadError = error.localizedMessage ?: "Could not load campsites."
                isLoading = false } }

    // Builds the campsite and area choices shown in the filter dropdowns.
    val campsiteOptions = listOf("All campsites") +
            campsiteData.map { it.first }.distinct()

    val areaOptions = listOf("All areas") +
            campsiteData.map { it.second }.filter { it.isNotBlank() }.distinct()
    var appliedFilters by remember { mutableStateOf(ProfileFilters()) }
    var draftFilters by remember { mutableStateOf(ProfileFilters()) }
    var showFilters by remember { mutableStateOf(false) }
    var selectedProfile by remember {
        mutableStateOf<ProfilePreview?>(null) }



    // Keeps profiles that match the campsite and area filters selected by the admin.
    val matchingProfiles = profiles.filter { profile -> (appliedFilters.campsite == "All campsites" ||
            profile.campsite == appliedFilters.campsite) &&
            (appliedFilters.area == "All areas" ||
                    profile.area == appliedFilters.area) }

    // Sorts the filtered profiles by first or last name and applies the chosen order.
    val sortedProfiles = when (appliedFilters.sortBy) {
        "Last name" -> matchingProfiles.sortedBy { it.name.substringAfterLast(" ") }

        else -> matchingProfiles.sortedBy { it.name.substringBefore(" ") }
    }.let { profilesInOrder ->
        if (appliedFilters.sortOrder == "Z–A") { profilesInOrder.reversed() }
        else { profilesInOrder }
    }

    // Provides the screen background and the padding used by its content.
    Scaffold(containerColor = ProfileBackground) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 16.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) { Text(text = "Profiles",
            style = MaterialTheme.typography.titleLarge,
            color = ProfileGold)

            TextButton(onClick = {
                draftFilters = appliedFilters
                showFilters = true
            }) { Icon(
                painter = painterResource(R.drawable.ic_filter_tune),
                contentDescription = "Filter profiles",
                tint = ProfileGold
            ) } }

            if (isLoading) {
                Text("Loading profiles...", color = ProfileCream)
            } else if (loadError != null) {
                Text(loadError ?: "Could not load profiles.", color = ProfileCream)
            } else if (sortedProfiles.isEmpty()) {
                Text(
                    "No profiles match these filters.",
                    color = ProfileCream,
                    modifier = Modifier.padding(20.dp)
                )
            }
            else {AdminProfileBrowseContent(
                profiles = sortedProfiles,
                onProfileSelected = { selectedProfile = it }
            )
               }}}


    // Shows the filter dialog while the admin is choosing profile filters.
    if (showFilters) {
        AlertDialog(
            onDismissRequest = { showFilters = false },
            containerColor = ProfileCardColor,
            title = {
                Text("Filter profiles", color = ProfileCream) },
            text = { Column(
                modifier = Modifier
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Sort by", color = ProfileCream)

                ProfileFilterDropdown(
                    label = "Name",
                    value = draftFilters.sortBy,
                    options = listOf("First name", "Last name"),
                    onSelect = {
                        draftFilters = draftFilters.copy(sortBy = it) })

                ProfileFilterDropdown(
                    label = "Order",
                    value = draftFilters.sortOrder,
                    options = listOf("A–Z", "Z–A"),
                    onSelect = {
                        draftFilters = draftFilters.copy(sortOrder = it)})

                Text("Campsite", color = ProfileCream)

                ProfileFilterDropdown(
                    label = "Choose campsite",
                    value = draftFilters.campsite,
                    options = campsiteOptions,
                    onSelect = { draftFilters = draftFilters.copy(campsite = it) })

                Text("Area", color = ProfileCream)

                ProfileFilterDropdown(
                    label = "Choose area",
                    value = draftFilters.area,
                    options = areaOptions,
                    onSelect = {
                        draftFilters = draftFilters.copy(area = it) })} },
            confirmButton = {
                TextButton(onClick = {
                    appliedFilters = draftFilters
                    showFilters = false }) { Text("Apply Filters", color = ProfileGold) }
            },

            dismissButton = {
                TextButton(onClick = {
                    showFilters = false
                }) {
                    Text("Cancel", color = ProfileCream) } }) }

    // Shows details for the profile whose card was selected.
    selectedProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = { selectedProfile = null },
            containerColor = ProfileCardColor,
            title = {
                Text(profile.name, color = ProfileCream)
            },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Email: ${profile.email}", color = ProfileCream)
                Text("Phone: ${profile.phone}", color = ProfileCream)
                Text("Role: ${profile.role}", color = ProfileCream)
                Text("Campsite: ${profile.campsite}", color = ProfileCream)
                Text("Area: ${profile.area}", color = ProfileCream)

                // Only owners can be blocked through this action.
                if (profile.role.split(",").any {
                        it.trim().equals("owner", ignoreCase = true)
                    }) {
                    TextButton(onClick = {
                        selectedProfile = null
                        profileToBlock = profile
                        blockError = null
                    }) {
                        Text("Block owner and remove profile", color = ProfileGold)
                    }
                }
            } },

            dismissButton = {
                TextButton(onClick = {
                    // Opens the delete confirmation for this profile.
                    profileToDelete = profile
                    deleteError = null
                    selectedProfile = null }) {
                    Text("Delete profile", color = ProfileGold) } },
            confirmButton = {
                TextButton(onClick = { selectedProfile = null }) {
                    Text("Close", color = ProfileGold) } }) }
    // Confirms blocking the owner and removing their profile and related data.
    profileToBlock?.let { profile ->
        AlertDialog(
            onDismissRequest = {
                if (!isBlocking) {
                    profileToBlock = null
                    blockError = null
                }
            },
            containerColor = ProfileCardColor,
            title = { Text("Block owner?", color = ProfileCream) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Block ${profile.name} and remove their profile?",
                        color = ProfileCream
                    )
                    blockError?.let { error ->
                        Text(error, color = ProfileCream)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBlocking,
                    onClick = {
                        if (profile.authUid.isBlank()) {
                            blockError = "This profile has no authUid in Firestore."
                            return@TextButton
                        }

                        isBlocking = true
                        blockError = null
                        ViolatingOwnerRepository().blockOwnerAndRemoveProfile(
                            fid = profile.userId,
                            onSuccess = {
                                profiles = profiles.filterNot {
                                    it.userId == profile.userId
                                }
                                isBlocking = false
                                profileToBlock = null
                            },
                            onError = { error ->
                                isBlocking = false
                                blockError = error.localizedMessage
                                    ?: "Could not block this owner."
                            }
                        )
                    }
                ) {
                    Text(
                        if (isBlocking) "Blocking..." else "Block owner",
                        color = ProfileGold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isBlocking,
                    onClick = {
                        profileToBlock = null
                        blockError = null
                    }
                ) {
                    Text("Cancel", color = ProfileCream)
                }
            }
        )
    }

    // This dialog asks one more time before deleting the profile from Firebase.
    // profile is the profile selected in the details dialog for removal.
    profileToDelete?.let { profile ->
        AdminProfileDeleteConfirmationDialog(
            profileName = profile.name,
            deleteError = deleteError,
            onCancel = {
                profileToDelete = null
                deleteError = null
            },
            onDelete = {
                Firebase.firestore
                    .collection("users")
                    .document(profile.userId)
                    .delete()
                    .addOnSuccessListener {
                        profiles = profiles.filterNot {
                            it.userId == profile.userId
                        }
                        profileToDelete = null
                        deleteError = null
                    }
                    .addOnFailureListener { error ->
                        deleteError =
                            error.localizedMessage ?: "Could not delete profile."
                    }
            }
        )
    }}

/**
 * Displays a read-only dropdown field for choosing a profile filter or sort option.
 *
 * @param label Text shown above the field.
 * @param value Option currently selected and displayed in the field.
 * @param options List of choices shown when the field is tapped.
 * @param onSelect Callback invoked with the chosen option so the caller can update its filter.
 */
@Composable
private fun ProfileFilterDropdown(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
)

{
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                GlyphIcon("⌄", color = ProfileCream)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = ProfileCream,
                unfocusedTextColor = ProfileCream,
                focusedLabelColor = ProfileCream,
                unfocusedLabelColor = ProfileCream.copy(alpha = 0.7f),
                cursorColor = ProfileCream,
                focusedBorderColor = ProfileCream,
                unfocusedBorderColor = ProfileCream.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // This layer opens the choices when you tap the field.
        Box(modifier = Modifier
            .matchParentSize()
            .clickable { expanded = true })

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(ProfileCardColor)
        ) { options.forEach { option ->
            DropdownMenuItem(
                text = { Text(option, color = ProfileCream) },
                onClick = {
                    onSelect(option)
                    expanded = false }) } } } }

/**
 * Displays a profile card with the user's uploaded photo (or initials fallback),
 * display name, and an action button to inspect profile details (US 03.05.01).
 *
 * See prompt #079 in LLM.md for the photo loading and fallback behavior.
 *
 * @param profile Profile information and optional Base64 photo data.
 * @param onDetailsClick Callback invoked when the admin opens the profile details dialog.
 */
@Composable
private fun ProfileCard(
    profile: ProfilePreview,
    onDetailsClick: () -> Unit
) { Card(   modifier = Modifier
    .width(290.dp)
    .height(460.dp),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(
        containerColor = ProfileTeal)) {
    Box(modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally) {
                      val profileBitmap = remember(profile.imageData) {
            profile.imageData?.let { bytes ->
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }
            // a soft gold halo frames both the profile photo and the initials fallback. as seen in
            // mockup
            val avatarModifier = Modifier.size(110.dp).drawBehind {
                val edge = size.minDimension / 2f
                val radius = edge + 45.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to ProfileGold.copy(alpha = 0.45f),
                        (edge / radius) to ProfileGold.copy(alpha = 0.45f),
                        1f to ProfileGold.copy(alpha = 0f),
                        center = center,
                        radius = radius
                    ),
                    radius = radius
                )
            }

            if (profileBitmap != null) {
                Image(
                    bitmap = profileBitmap.asImageBitmap(),
                    contentDescription = "Profile photo of ${profile.name}",
                    modifier = avatarModifier.clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = avatarModifier.background(ProfileCream, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.name
                            .split(" ")
                            .mapNotNull { it.firstOrNull() }
                            .joinToString(""),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ProfileBackground
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleLarge,
                color = ProfileCream)

            val detailsInteraction = remember { MutableInteractionSource() }
            val detailsPressed by detailsInteraction.collectIsPressedAsState()

            Button(
                onClick = onDetailsClick,
                interactionSource = detailsInteraction,
                modifier = Modifier.padding(top = 24.dp).width(48.dp).height(28.dp).testTag("admin-profile-details-${profile.userId}"),
                contentPadding = PaddingValues(0.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = if (detailsPressed) ProfileGold else ProfileBackground.copy(alpha = 0.75f),
                    contentColor = if (detailsPressed) Color.Black else ProfileGold
                )
            ) { GlyphIcon("→", modifier = Modifier.offset(y = (-6).dp)) } } } } }

/**
 * Holds UI-ready profile details displayed on the admin profiles screen.
 *
 * @property userId Firestore document ID used to identify this user.
 * @property authUid Firebase Authentication UID associated with the user.
 * @property name Full display name shown on the card and details dialog.
 * @property email Contact email address shown in the details dialog.
 * @property phone Contact phone number shown in the details dialog.
 * @property role Comma-separated role(s) assigned to the user.
 * @property campsite Name of the campsite owned by this user, if any.
 * @property area Location/area of the owned campsite, if any.
 * @property imageData saved profile photo bytes, or null when no photo is set.
 */
internal data class ProfilePreview(
    val userId: String,
    val authUid: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: String,
    val campsite: String,
    val area: String,
    val imageData: ByteArray? = null
)

/**
 * Holds the active or draft campsite, area, and sorting choices for the profiles list.
 *
 * @property campsite Selected campsite filter, or `"All campsites"` for no restriction.
 * @property area Selected area filter, or `"All areas"` for no restriction.
 * @property sortBy Field used to sort profiles (`"First name"` or `"Last name"`).
 * @property sortOrder Sort direction (`"A–Z"` or `"Z–A"`).
 */
private data class ProfileFilters(
    val campsite: String = "All campsites",
    val area: String = "All areas",
    val sortBy: String = "First name",
    val sortOrder: String = "A–Z"
)

private val ProfileBackground = Color(0xFF1B3232)
private val ProfileCardColor = Color(0xFF244746)
private val ProfileTeal = Color(0xFF168F83)
private val ProfileGold = Color(0xFFD6A266)
private val ProfileCream = Color(0xFFFFFBF5)
//Previews the admin profiles screen in Android Studio.
// It uses the screen's normal default state without needing a signed-in Firebase user.
@Preview(showBackground = true)
@Composable
private fun AdminProfilesScreenPreview() {
    BirchBarkTheme { AdminProfilesScreen() } }
/**
 * Shows the confirmation dialog before an admin deletes a profile.
 *
 * @param profileName name shown in the confirmation message.
 * @param deleteError optional error shown if deletion fails.
 * @param onDelete called when the admin confirms deletion.
 * @param onCancel called when the admin cancels or dismisses the dialog.
 */
@Composable
internal fun AdminProfileDeleteConfirmationDialog(
    profileName: String,
    deleteError: String? = null,
    onDelete: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = ProfileCardColor,
        title = { Text("Delete profile?", color = ProfileCream) },
        text = {
            Column {
                Text("Delete $profileName from the profiles?", color = ProfileCream)
                deleteError?.let { Text(it, color = ProfileCream) }
            }
        },
        confirmButton = {
            TextButton(
                modifier = Modifier.testTag("admin-profile-delete-confirm"),
                onClick = onDelete
            ) {
                Text("Delete", color = ProfileGold)
            }
        },
        dismissButton = {
            TextButton(
                modifier = Modifier.testTag("admin-profile-delete-cancel"),
                onClick = onCancel
            ) {
                Text("Cancel", color = ProfileCream)
            }
        }
    )
}
/**
 * Displays profile cards for admin browsing without loading profiles from Firebase.
 *
 * @param profiles profiles to display.
 * @param onProfileSelected called when the admin opens a profile's details.
 */
@Composable
internal fun ColumnScope.AdminProfileBrowseContent(
    profiles: List<ProfilePreview>,
    onProfileSelected: (ProfilePreview) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 12.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(profiles) { profile ->
            ProfileCard(profile) {
                onProfileSelected(profile)
            }
        }

      }
    }
