package com.example.birchbark.ui.entrant
import com.example.birchbark.ui.notifications.NotificationInboxScreen
import com.example.birchbark.ui.notifications.EntrantNotificationAlerts

import com.example.birchbark.ui.messaging.MessageCenter
import com.example.birchbark.model.MessageSide

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.birchbark.UserProfile
import com.example.birchbark.qr.QrCodeScanner
import com.example.birchbark.qr.QrScanResult
import com.example.birchbark.qr.rememberZXingQrCodeScanner
import com.example.birchbark.ui.theme.Avatar
import com.example.birchbark.ui.theme.EmptyState
import com.example.birchbark.ui.theme.MenuRow
import com.example.birchbark.ui.theme.ScreenTitle
import com.example.birchbark.ui.theme.UserHeader
import com.example.birchbark.ui.notifications.NotificationSettingsScreen
import com.example.birchbark.ui.qr.QrScanScreen
import com.example.birchbark.ui.screens.PolicyScreen
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.GlyphIcon
import com.example.birchbark.model.Campsite
import com.example.birchbark.model.ReviewRepository
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import com.example.birchbark.model.CampsiteRepository
import com.example.birchbark.model.Lottery
import com.example.birchbark.model.LotteryStatus
import com.example.birchbark.model.LotteryStatusCalculator
import com.example.birchbark.model.Reservation
import com.example.birchbark.model.ReservationRepository
import com.example.birchbark.model.ReservationStatus
import com.example.birchbark.model.WaitlistRepository
import com.example.birchbark.ui.theme.ChipKind
import com.example.birchbark.ui.theme.PhotoCard
import com.example.birchbark.ui.theme.StatusChip
import com.example.birchbark.ui.theme.birchBarkButtonColors
import com.example.birchbark.util.Time
import com.example.birchbark.util.ratingLabel
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color


/**
 * UI state model representing a single lottery entry displayed to an entrant, combining
 * domain models with derived status metadata and action labels.
 *
 * @property lottery The underlying [Lottery] domain object.
 * @property campsite The associated [Campsite] for the lottery, or `null` if unavailable.
 * @property reservation The entrant's resulting [Reservation] if one exists, or `null` otherwise.
 * @property statusLabel Short text displayed inside the status badge/chip.
 * @property statusKind Visual styling category ([ChipKind]) applied to the status badge.
 * @property statusMessage Detailed descriptive text explaining the entrant's current lottery status.
 * @property actionLabel Label for the primary interactive button, or `null` if no action is available.
 * @property allCampsites the full list of available campsites to display or browse through.
 * @property extraCampsiteCount the number of additional campsites beyond the previewed items (e.g., for a "+N" badge).
 */
private data class EntrantLotteryItem(
    val lottery: Lottery,
    val campsite: Campsite?,
    val allCampsites: List<Campsite> = emptyList(),
    val extraCampsiteCount: Int = 0,
    val reservation: Reservation?,
    val statusLabel: String,
    val statusKind: ChipKind,
    val statusMessage: String,
    val actionLabel: String?
)

// See #159 in LLM.md
/**
 * Represents a generic, immutable tuple of four values.
 *
 * @param A The type of the [first] value.
 * @param B The type of the [second] value.
 * @param C The type of the [third] value.
 * @param D The type of the [fourth] value.
 * @property first The first value in the tuple.
 * @property second The second value in the tuple.
 * @property third The third value in the tuple.
 * @property fourth The fourth value in the tuple.
 */
private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * The entrant's whole app: a header, the current tab, and the bottom navigation.
 * Use this in MainActivity instead of EntrantCampsitesApp. The Browse tab shows
 * EntrantCampsitesApp, so searching, filtering and campsite details work as before.
 *
 * Outstanding issues. The bell in the header is hidden until the
 * notifications screen exists. Reservations are loaded by [EntrantReservationsRoute].
 *
 * @param profile the signed-in entrant's profile.
 * @param onProfileDeleted called after the entrant deletes their profile.
 * @param onQrPayload raw scan callback for US 01.12.01 shared QR navigation.
 * @param qrScannerFactory injectable scanner factory for tests.
 * @param onProfileUpdated shares saved profile changes with the other role screens.
 */
@Composable
fun EntrantApp(
    profile: UserProfile,
    onProfileUpdated: (UserProfile) -> Unit = {},
    onProfileDeleted: () -> Unit,
    onQrPayload: (String) -> Unit = {},
    qrScannerFactory: @Composable ((QrScanResult) -> Unit) -> QrCodeScanner =
        { callback -> rememberZXingQrCodeScanner(callback) }
) {
    var currentProfile by remember { mutableStateOf(profile) }
    EntrantNotificationAlerts(fid = currentProfile.fid)
    var hasUnreadNotifications by remember(currentProfile.fid) { mutableStateOf(false) }

    androidx.compose.runtime.DisposableEffect(currentProfile.fid) {
        if (currentProfile.fid.isBlank()) {
            hasUnreadNotifications = false
            onDispose {}
        } else {
            val listener = com.example.birchbark.model.NotificationRepository().observeInbox(
                recipientId = currentProfile.fid,
                onResult = { notifications, _ ->
                    hasUnreadNotifications = notifications.any { !it.read }
                },
                onFailure = {}
            )
            onDispose { listener.remove() }
        }
    }

    var hasUnreadMessages by remember(currentProfile.fid) { mutableStateOf(false) }

    androidx.compose.runtime.DisposableEffect(currentProfile.fid) {
        if (currentProfile.fid.isBlank()) {
            hasUnreadMessages = false
            onDispose {}
        } else {
            val sub = com.example.birchbark.model.FirestoreMessageRepository().inbox(
                currentProfile.fid,
                MessageSide.ENTRANT,
                { conversations ->
                    hasUnreadMessages = conversations.any { it.unread(currentProfile.fid) }
                },
                {}
            )
            onDispose { sub.cancel() }
        }
    }

    var messageBookingId by rememberSaveable { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(EntrantTab.HOME) }
    var profilePage by rememberSaveable { mutableStateOf(ProfilePage.MENU) }
    var viewingNotifications by rememberSaveable(profile.fid) {
        mutableStateOf(false)
    }

    // See #160 in LLM.md
    var browseInitialCampsite by remember { mutableStateOf<Campsite?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var loadingData by remember { mutableStateOf(true) }
    var campsitesById by remember { mutableStateOf<Map<String, Campsite>>(emptyMap()) }
    var lotteriesById by remember { mutableStateOf<Map<String, Lottery>>(emptyMap()) }
    var waitlistLotteryIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var rawReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    LaunchedEffect(currentProfile.fid, refreshTrigger) {
        if (currentProfile.fid.isBlank()) {
            loadingData = false
            return@LaunchedEffect
        }
        loadingData = true
        CampsiteRepository().getAllCampsites(object : CampsiteRepository.ListCallback {
            override fun onLoaded(campsites: List<Campsite>) {
                campsitesById = campsites.associateBy { it.id }
            }
            override fun onError(error: Exception) {}
        })
        FirebaseFirestore.getInstance().collection("lotteries").get()
            .addOnSuccessListener { snapshot ->
                lotteriesById = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Lottery::class.java)?.copy(id = doc.id)
                }.associateBy { it.id }
            }
        WaitlistRepository().getWaitlistLotteryIdsForEntrant(
            userId = currentProfile.fid,
            onResult = { ids ->
                waitlistLotteryIds = ids
                loadingData = false
            },
            onFailure = { loadingData = false }
        )
        ReservationRepository().getReservationsForEntrant(
            entrantId = currentProfile.fid,
            onResult = { list -> rawReservations = list },
            onFailure = {}
        )
    }
    val lotteryItems = remember(waitlistLotteryIds, rawReservations, lotteriesById, campsitesById) {
        val now = System.currentTimeMillis()
        val resByLottery = rawReservations.associateBy { it.lotteryId }
        val allLotteryIds = (waitlistLotteryIds + resByLottery.keys).distinct()
        allLotteryIds.mapNotNull { lotteryId ->
            val lottery = lotteriesById[lotteryId] ?: return@mapNotNull null
            val res = resByLottery[lotteryId]
            val distinctIds = lottery.campsiteIds.distinct()
            val allCamps = if (!res?.campsiteId.isNullOrBlank()) {
                listOfNotNull(campsitesById[res!!.campsiteId!!])
            } else {
                distinctIds.mapNotNull { campsitesById[it] }
            }
            val camp = allCamps.firstOrNull()
            val extraCount = (allCamps.size - 1).coerceAtLeast(0)
            val isMultiCampsite = allCamps.size > 1
            val viewCampsiteAction = if (isMultiCampsite) "View Campsites" else "View Campsite"
            val (label, kind, msg, action) = when {
                res?.status == ReservationStatus.PENDING -> Quad(
                    "Won", ChipKind.ACTIVE, "You won! Pick your dates", "Pick your dates"
                )
                res?.status == ReservationStatus.CONFIRMED -> {
                    val range = if (res.startDate != null && res.endDate != null) {
                        "Reserved ${Time.format(Time.toLocalDate(res.startDate))} to ${
                            Time.format(Time.toLocalDate(res.endDate))
                        }"
                    } else "Reservation confirmed"
                    Quad("Reserved", ChipKind.ACTIVE, range, "View Reservation")
                }
                res?.status == ReservationStatus.DECLINED -> Quad(
                    "Declined", ChipKind.NEUTRAL, "You declined this offer.", "View Reservation"
                )
                res?.status == ReservationStatus.CANCELLED || res?.status == ReservationStatus.REJECTED -> Quad(
                    "Cancelled",
                    ChipKind.CANCELLED,
                    "This reservation was cancelled.",
                    "View Reservation"
                )
                lottery.drawn -> Quad(
                    "Lost",
                    ChipKind.CANCELLED,
                    "You weren't selected this time.",
                    "View Reservation"
                )
                LotteryStatusCalculator.status(lottery, now) == LotteryStatus.SCHEDULED -> Quad(
                    "Waitlist", ChipKind.NEUTRAL, "You're on the waitlist.", viewCampsiteAction
                )
                else -> Quad(
                    "Waiting", ChipKind.ACTIVE,
                    "You're in the lottery. Draw after ${Time.format(Time.toLocalDate(lottery.registrationEnd))}",
                    viewCampsiteAction
                )
            }
            EntrantLotteryItem(lottery, camp, allCamps, extraCount, res, label, kind, msg, action)
        }
    }

    val name = listOf(currentProfile.firstName, currentProfile.lastName)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "Entrant" }

    // See #161 in LLM.md
    val photo = remember(currentProfile.profileImage) { currentProfile.profileImage?.toBytes() }
    // US 01.03.01, 01.03.02: displays the entrant's inbox.
    if (viewingNotifications) {
        BackHandler { viewingNotifications = false }

        NotificationInboxScreen(
            fid = currentProfile.fid,
            onBack = { viewingNotifications = false },
            onOpenReservations = {
                viewingNotifications = false
                tab = EntrantTab.PROFILE
                profilePage = ProfilePage.RESERVATIONS
            }
        )
        return
    }
    // See #162 in LLM.md
    Scaffold(
        containerColor = BirchBarkColors.DarkGreen,
        //MainActivity already leaves room for the status bar
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            EntrantBottomBar(
                selected = tab,
                hasUnreadMessages = hasUnreadMessages,
                onSelect = {
                    messageBookingId = null
                    tab = it
                    profilePage = ProfilePage.MENU
                    refreshTrigger++
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            //the profile tab shows who you are in its own page
            if (tab != EntrantTab.PROFILE) {
                UserHeader(
                    name = name,
                    imageBytes = photo,
                    onProfileClick = {
                        messageBookingId = null
                        tab = EntrantTab.PROFILE
                        profilePage = ProfilePage.EDIT
                    },
                    hasUnreadNotifications = hasUnreadNotifications,
                    onNotificationsClick = {
                        viewingNotifications = true
                    }
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    EntrantTab.HOME -> YourLotteries(
                        items = lotteryItems,
                        loading = loadingData,
                        onOpenCampsite = { camp ->
                            browseInitialCampsite = camp
                            tab = EntrantTab.BROWSE
                        },
                        onOpenReservations = {
                            tab = EntrantTab.PROFILE
                            profilePage = ProfilePage.RESERVATIONS
                        }
                    )
                    EntrantTab.BROWSE -> EntrantCampsitesApp(
                        entrantId = currentProfile.fid,
                        entrantName = name,
                        initialCampsite = browseInitialCampsite,
                        onInitialCampsiteConsumed = { browseInitialCampsite = null }
                    )
                    EntrantTab.SCAN -> QrScanScreen(onPayload = onQrPayload, qrScannerFactory)
                    EntrantTab.MESSAGES -> androidx.compose.runtime.key(messageBookingId) {
                        MessageCenter(currentProfile.fid, side = MessageSide.ENTRANT,
                            initialReservationId = messageBookingId, onBack = {
                                tab = if (messageBookingId == null) EntrantTab.HOME else EntrantTab.PROFILE
                                messageBookingId = null
                            })
                    }
                    EntrantTab.PROFILE -> ProfileTab(
                        profile = currentProfile,
                        name = name,
                        page = profilePage,
                        onOpenMessage = { id -> messageBookingId = id; tab = EntrantTab.MESSAGES },
                        onPage = {
                            profilePage = it
                            refreshTrigger++
                        },
                        onProfileUpdated = { updated ->
                            currentProfile = updated
                            onProfileUpdated(updated)
                        },
                        onProfileDeleted = onProfileDeleted
                    )
                }
            }
        }
    }
}

// See #163 in LLM.md
/** The bottom navigation bar, styled like the admin one (gold selected tab). */
@Composable
private fun EntrantBottomBar(
    selected: EntrantTab,
    onSelect: (EntrantTab) -> Unit,
    hasUnreadMessages: Boolean = false
) {
    NavigationBar(containerColor = BirchBarkColors.DarkGreen) {
        for (tab in EntrantTab.entries) {
            NavigationBarItem(
                modifier = Modifier.testTag("entrant-${tab.name.lowercase()}-tab"),
                selected = selected == tab,
                onClick = { onSelect(tab) },
                icon = {
                    Box {
                        GlyphIcon(
                            tab.icon,
                            color = if (selected == tab) BirchBarkColors.DarkGreen else BirchBarkColors.MutedText
                        )
                        if (tab == EntrantTab.MESSAGES && hasUnreadMessages) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = 2.dp)
                                    .border(
                                        width = 1.5.dp,
                                        color = BirchBarkColors.DarkGreen,
                                        shape = CircleShape
                                    )
                                    .clip(CircleShape)
                                    .background(BirchBarkColors.Gold)
                                    .testTag("unreadMessagesDot")
                            )
                        }
                    }
                },
                label = { Text(tab.label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = BirchBarkColors.DarkGreen,
                    selectedTextColor = BirchBarkColors.Gold,
                    indicatorColor = BirchBarkColors.Gold,
                    unselectedIconColor = BirchBarkColors.MutedText,
                    unselectedTextColor = BirchBarkColors.MutedText
                )
            )
        }
    }
}

// See #164 in LLM.md
/** The Home tab, \"Your Lotteries\" in the mockup. Displays the entrant's joined lotteries and
 * their status badges." */
@Composable
private fun YourLotteries(
    items: List<EntrantLotteryItem>,
    loading: Boolean,
    onOpenCampsite: (Campsite) -> Unit,
    onOpenReservations: () -> Unit
) {
    // 1. Add state and dialog right here at the top of YourLotteries
    var pickCampsiteFor by remember { mutableStateOf<EntrantLotteryItem?>(null) }

    val choosingItem = pickCampsiteFor
    if (choosingItem != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pickCampsiteFor = null },
            title = { Text("Choose a campsite") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This lottery includes multiple campsites. Which one would you like to view?")
                    for (choice in choosingItem.allCampsites) {
                        Button(
                            onClick = {
                                pickCampsiteFor = null
                                onOpenCampsite(choice)
                            },
                            colors = birchBarkButtonColors(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(choice.name)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pickCampsiteFor = null }) {
                    Text("Cancel", color = BirchBarkColors.Gold)
                }
            }
        )
    }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenTitle("Your Lotteries")
        Spacer(modifier = Modifier.height(10.dp))

        when {
            loading && items.isEmpty() -> Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BirchBarkColors.Gold)
            }

            items.isEmpty() -> EmptyState(
                title = "No current lotteries",
                hint = "Try finding one to join",
                modifier = Modifier.weight(1f).fillMaxWidth()
            )

            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.lottery.id }) { item ->
                    val camp = item.campsite
                    val isMultiCampsite = item.allCampsites.size > 1
                    val openReservations = item.actionLabel == "View Reservation" ||
                            item.actionLabel == "Pick your dates"
                    PhotoCard(
                        height = 220.dp,
                        coverImageId = camp?.coverImageId,
                        imageUrl = camp?.allImages()?.firstOrNull(),
                        campsiteId = camp?.id,
                        onClick = {
                            if (openReservations) onOpenReservations()
                            else if (isMultiCampsite) pickCampsiteFor = item
                            else if (camp != null) onOpenCampsite(camp)
                        },
                        topRow = {
                            if (camp != null && !isMultiCampsite) {
                                StatusChip(camp.ratingLabel())
                            }
                            StatusChip(item.statusLabel, item.statusKind)
                        },
                        bottomStart = {
                            Text(
                                text = item.statusMessage,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BirchBarkColors.Gold
                            )
                            val title = when {
                                isMultiCampsite -> "Multi-Campsite Lottery"
                                camp != null -> camp.name
                                else -> "Campsite Lottery"
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = BirchBarkColors.Cream
                            )
                            if (isMultiCampsite) {
                                Text(
                                    text = item.allCampsites.joinToString(", ") { it.name },
                                    color = BirchBarkColors.Cream
                                )
                            } else if (camp != null) {
                                Text(camp.location, color = BirchBarkColors.Cream)
                            }
                        },
                        bottomEnd = {
                            val label = item.actionLabel
                            if (label != null) {
                                Button(
                                    // 3. Update Button's onClick right here
                                    onClick = {
                                        if (openReservations) onOpenReservations()
                                        else if (item.allCampsites.size > 1) pickCampsiteFor = item
                                        else if (camp != null) onOpenCampsite(camp)
                                    },
                                    colors = birchBarkButtonColors()
                                ) {
                                    Text(label)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

// See #165 in LLM.md
/**
 * Shows the profile menu and its pages. System back returns to the menu.
 *
 * @param onOpenMessage opens the shared Message Center for a reservation under US 01.14.01.
 */
@Composable
private fun ProfileTab(
    profile: UserProfile,
    name: String,
    page: ProfilePage,
    onOpenMessage: (String) -> Unit,
    onPage: (ProfilePage) -> Unit,
    onProfileUpdated: (UserProfile) -> Unit,
    onProfileDeleted: () -> Unit
) {
    var editingReviewItem by remember(page) {
        mutableStateOf<ReviewRepository.UserReviewItem?>(null)
    }

    BackHandler(enabled = page != ProfilePage.MENU) {
        if (editingReviewItem != null) {
            editingReviewItem = null
        } else {
            onPage(ProfilePage.MENU)
        }
    }

    when (page) {
        ProfilePage.MENU -> ProfileMenu(profile, name, onPage)
        ProfilePage.EDIT -> EditProfileScreen(
            onBack = { onPage(ProfilePage.MENU) },
            onProfileUpdated = onProfileUpdated,
            onDeleted = onProfileDeleted
        )
        //US 01.04.01, 01.04.03, 01.06.01, 01.06.02: wins to answer, then active / past stays
        ProfilePage.RESERVATIONS -> EntrantReservationsRoute(
            onOpenMessage = onOpenMessage,
            profile = profile,
            onBack = { onPage(ProfilePage.MENU) }
        )
        //US 01.10.01, the notifications on/off switch
        ProfilePage.SETTINGS -> Column(modifier = Modifier.fillMaxSize()) {
            TextButton(onClick = { onPage(ProfilePage.MENU) }) {
                Text("Back", color = BirchBarkColors.Gold)
            }
            NotificationSettingsScreen(fid = profile.fid)
        }
        ProfilePage.REVIEWS -> {
            val selectedItem = editingReviewItem
            if (selectedItem != null) {
                val targetCampsite = selectedItem.campsite
                    ?: Campsite(
                        id = selectedItem.review.campsiteId,
                        name = selectedItem.campsiteName
                    )
                ReviewRoute(
                    campsite = targetCampsite,
                    entrantId = profile.fid,
                    entrantName = name,
                    onBack = { editingReviewItem = null }
                )
            } else {
                UserReviewsRoute(
                    entrantId = profile.fid,
                    onBack = { onPage(ProfilePage.MENU) },
                    onReviewClick = { item -> editingReviewItem = item }
                )
            }
        }

        ProfilePage.POLICY -> PolicyScreen(
            onBack = { onPage(ProfilePage.MENU) }
        )
    }
}

/** The list of options on the profile page. */
@Composable
private fun ProfileMenu(profile: UserProfile, name: String, onPage: (ProfilePage) -> Unit) {
    val photo = remember(profile.profileImage) { profile.profileImage?.toBytes() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, size = 56.dp, imageBytes = photo)
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = BirchBarkColors.Cream
                )
                Text(profile.email, color = BirchBarkColors.MutedText)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        MenuRow("Your Profile") { onPage(ProfilePage.EDIT) }
        MenuRow("Reservations History") { onPage(ProfilePage.RESERVATIONS) }
        MenuRow("Ratings & Reviews") { onPage(ProfilePage.REVIEWS  ) }
        MenuRow("Settings") { onPage(ProfilePage.SETTINGS) }
        MenuRow("App Policy") { onPage(ProfilePage.POLICY) }
    }
}