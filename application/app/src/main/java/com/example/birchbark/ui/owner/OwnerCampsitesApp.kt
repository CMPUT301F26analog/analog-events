package com.example.birchbark.ui.owner

import com.example.birchbark.ui.messaging.MessageCenter
import com.example.birchbark.model.MessageSide

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.GlyphIcon
import com.example.birchbark.ui.theme.UserHeader
import com.example.birchbark.model.Campsite
import com.example.birchbark.model.Lottery
import com.example.birchbark.ui.screens.EditLotteryRoute
import com.example.birchbark.waitlist.OwnerWaitlistScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.FirestoreMessageRepository
import com.example.birchbark.model.InviteStatus
import com.example.birchbark.model.NotificationRepository
import com.example.birchbark.ui.notifications.NotificationInboxScreen
import com.google.firebase.firestore.FirebaseFirestore

// See #112 in LLM.md

/**
 * Switches between the owner campsite screens. Starts on the list of the
 * owner's campsites (US 02.03.01). Tapping one opens its details (US 02.01.04),
 * the update button opens the edit screen (US 02.01.03), the Campsite Lottery
 * button opens the lottery form (US 02.04.01), the Edit Lottery button opens
 * the lottery edit screen (US 02.04.06), the View Gallery button opens the
 * campsite's photos (US 02.01.02), and the register button opens the
 * register form (US 02.01.01, US 02.01.02). My Reservations opens the owner's
 * reservations (US 02.07.01, 02.07.02, 02.07.03).
 * US 02.02.01: the QR screen can be opened from a campsite's details.
 * Invite Another Owner opens
 * the invite screen and Lottery Invites opens the owner's invites (US 02.04.08).
 * Sent Notifications opens everything the owner has sent (US 02.10.02).
 * View Waitlist opens the selected lottery's waitlist (US 02.09.01).
 *
 * The home screens (Campsites, Bookings, Messages, Sent) sit under a bottom
 * bar like the admin side; the other screens open full screen on top of them.
 *
 * Uses a few variables to remember which screen is open instead of a navigation
 * library, so nothing new had to be added to the build file. The phone's back
 * button goes back one screen.
 */

/**
 * The sections in the owner's bottom bar.
 **/
private enum class OwnerTab { CAMPSITES, BOOKINGS, MESSAGES }

/**
 * Screens opened from the owner's notification bell.
 **/
private enum class OwnerNoticePage { INBOX, NEW, SENT }

/**
 * Shows whichever owner campsite screen is open.
 *
 * @param ownerId the owner's ID, passed to the list and register screens.
 * @param ownerName shown in the header above the bottom-bar screens.
 * @param imageBytes saved profile photo shown in the owner header.
 * @param onProfileClick opens the signed-in user's profile from the welcome header.
 */
@Composable
fun OwnerCampsitesApp(ownerId: String, ownerName: String = "", imageBytes: ByteArray? = null,
                      onProfileClick: (() -> Unit)? = null) {
    //which bottom-bar section is showing
    var tab by rememberSaveable { mutableStateOf(OwnerTab.CAMPSITES) }

    var hasUnreadMessages by remember(ownerId) { mutableStateOf(false) }

    // tracks the owner's notification screen and the unread badge on the header bell.
    var noticePage by rememberSaveable(ownerId) {
        mutableStateOf<OwnerNoticePage?>(null)
    }
    var hasUnreadNotices by remember(ownerId) { mutableStateOf(false) }

    var pendingInviteCount by remember(ownerId) { mutableStateOf(0) }

    DisposableEffect(ownerId) {
        // The bell shows received notices and pending invites; Messages has its own badge.
        val inbox = NotificationRepository().observeInbox(
            recipientId = ownerId,
            onResult = { notices, _ -> hasUnreadNotices = notices.any { !it.read } },
            onFailure = { android.util.Log.w("OwnerNotifications", "Inbox badge unavailable", it) }
        )
        val invites = FirebaseFirestore.getInstance().collection("lotteryInvites")
            .whereEqualTo("toOwnerId", ownerId)
            .whereEqualTo("status", InviteStatus.PENDING.name)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) pendingInviteCount = snapshot.size()
            }

        onDispose {
            inbox.remove()
            invites.remove()
        }
    }

    DisposableEffect(ownerId) {
        if (ownerId.isBlank()) {
            hasUnreadMessages = false
            onDispose {}
        } else {
            val sub = FirestoreMessageRepository().inbox(
                ownerId,
                MessageSide.OWNER,
                { conversations ->
                    hasUnreadMessages = conversations.any { it.unread(ownerId) }
                },
                {}
            )
            onDispose { sub.cancel() }
        }
    }

    //the reservation whose messages to open, when coming from Bookings
    var threadId by rememberSaveable { mutableStateOf<String?>(null) }
    //null or false means that screen isn't open
    var registering by remember { mutableStateOf(false) }
    var selectedCampsiteId by remember { mutableStateOf<String?>(null) }
    var editingCampsite by remember { mutableStateOf<Campsite?>(null) }
    var lotteryCampsite by remember { mutableStateOf<Campsite?>(null) }
    var editingLotteryFor by remember { mutableStateOf<Campsite?>(null) }
    var waitlistLotteryId by remember { mutableStateOf<String?>(null) }
    var galleryCampsite by remember { mutableStateOf<Campsite?>(null) }
    var qrCampsite by remember { mutableStateOf<Campsite?>(null) }
    //US 02.04.08: the lottery being invited into, and the invites screen
    var invitingInto by remember { mutableStateOf<Lottery?>(null) }
    var viewingInvites by remember { mutableStateOf(false) }
    val editing = editingCampsite
    val lotteryFor = lotteryCampsite
    val editLotteryFor = editingLotteryFor
    val selectedId = selectedCampsiteId
    val waitlistId = waitlistLotteryId
    val galleryFor = galleryCampsite
    val qrFor = qrCampsite
    val inviteLottery = invitingInto

    if (viewingInvites) {
        //lottery invites screen (US 02.04.08), back goes to the list
        BackHandler { viewingInvites = false }
        LotteryInvitesScreen(
            ownerId = ownerId,
            onBack = { viewingInvites = false }
        )
    } else if (inviteLottery != null) {
        //invite another owner (US 02.04.08), back goes to the details screen
        BackHandler { invitingInto = null }
        InviteCampsiteScreen(
            lottery = inviteLottery,
            onBack = { invitingInto = null }
        )
    } else if (waitlistId != null) {
        BackHandler { waitlistLotteryId = null }
        OwnerWaitlistScreen(
            lotteryId = waitlistId,
            viewerOwnerId = ownerId,
            onBack = { waitlistLotteryId = null }
        )

    } else if (noticePage != null) {
        fun backFromNotices() {
            noticePage = when (noticePage) {
                OwnerNoticePage.NEW, OwnerNoticePage.SENT -> OwnerNoticePage.INBOX
                else -> null
            }
        }

        BackHandler { backFromNotices() }

        when (noticePage) {
            OwnerNoticePage.INBOX -> NotificationInboxScreen(
                fid = ownerId,
                onBack = { backFromNotices() },
                onNew = { noticePage = OwnerNoticePage.NEW },
                ownerActions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewingInvites = true }) {
                            val label = if (pendingInviteCount > 0) {
                                "Lottery invites ($pendingInviteCount)"
                            } else "Lottery invites"
                            Text(label, color = BirchBarkColors.Gold)
                        }
                        TextButton(onClick = { noticePage = OwnerNoticePage.SENT }) {
                            Text("Sent", color = BirchBarkColors.Gold)
                        }
                    }
                }
            )

            OwnerNoticePage.NEW -> OwnerNotificationComposer(
                ownerId = ownerId,
                onBack = { noticePage = OwnerNoticePage.INBOX },
                onWaitlist = { lotteryId ->
                    // Reuse the organizer's existing waitlist notification form.
                    noticePage = OwnerNoticePage.INBOX
                    waitlistLotteryId = lotteryId
                }
            )

            OwnerNoticePage.SENT -> Box(Modifier.testTag("ownerSentNotificationsScreen")) {
                SentNotificationsScreen(
                    ownerId = ownerId,
                    onBack = { noticePage = OwnerNoticePage.INBOX }
                )
            }

            null -> Unit
        }

    } else if (qrFor != null) {
        BackHandler { qrCampsite = null }
        CampsiteQrCodeScreen(campsite = qrFor, onBack = { qrCampsite = null })
    } else if (galleryFor != null) {
        //gallery screen (US 02.01.02), back goes to the details screen
        BackHandler { galleryCampsite = null }
        CampsiteGalleryScreen(
            campsite = galleryFor,
            onBack = { galleryCampsite = null }
        )
    } else if (registering) {
        //register screen, back or finishing goes to the list
        BackHandler { registering = false }
        RegisterCampsiteScreen(
            ownerId = ownerId,
            onDone = { registering = false },
            onCancel = { registering = false }
        )
    } else if (editing != null) {
        //edit screen, back goes to the details screen
        BackHandler { editingCampsite = null }
        EditCampsiteScreen(
            campsite = editing,
            onSaved = { editingCampsite = null },
            onCancel = { editingCampsite = null }
        )
    } else if (lotteryFor != null) {
        //lottery screen, back or saving goes to the details screen
        BackHandler { lotteryCampsite = null }
        CreateLotteryScreen(
            campsite = lotteryFor,
            onCreated = { lotteryCampsite = null },
            onCancel = { lotteryCampsite = null }
        )
    } else if (editLotteryFor != null) {
        //edit lottery screen (US 02.04.06), back goes to the details screen
        BackHandler { editingLotteryFor = null }
        EditLotteryRoute(
            campsite = editLotteryFor,
            onBack = { editingLotteryFor = null }
        )
    } else if (selectedId != null) {
        //details screen, back goes to the list
        BackHandler { selectedCampsiteId = null }
        CampsiteDetailsScreen(
            campsiteId = selectedId,
            onEditClick = { campsite -> editingCampsite = campsite },
            onBack = { selectedCampsiteId = null },
            onLotteryClick = { campsite -> lotteryCampsite = campsite },
            onEditLotteryClick = { campsite -> editingLotteryFor = campsite },
            onViewWaitlist = { lotteryId -> waitlistLotteryId = lotteryId },
            onGalleryClick = { campsite -> galleryCampsite = campsite },
            onQrClick = { campsite ->
                if (campsite.ownerId == ownerId) qrCampsite = campsite
            },
            onInviteClick = { lottery -> invitingInto = lottery }
        )
    } else {
        //the bottom-bar screens; back from any of them goes to Campsites
        if (tab != OwnerTab.CAMPSITES) {
            BackHandler { tab = OwnerTab.CAMPSITES; threadId = null }
        }
        Scaffold(
            containerColor = BirchBarkColors.DarkGreen,
            bottomBar = {
                NavigationBar(containerColor = BirchBarkColors.DarkGreen) {
                    OwnerTabItem("⌂", "Campsites", OwnerTab.CAMPSITES, tab, "owner-campsites-tab") {
                        tab = it; threadId = null
                    }
                    OwnerTabItem("▦", "Bookings", OwnerTab.BOOKINGS, tab, "owner-bookings-tab") {
                        tab = it; threadId = null
                    }
                    OwnerTabItem(
                        icon = "✉",
                        label = "Messages",
                        tab = OwnerTab.MESSAGES,
                        selected = tab,
                        tag = "owner-messages-tab",
                        hasUnread = hasUnreadMessages
                    ) {
                        tab = it; threadId = null
                    }
                }
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (ownerName.isNotBlank()) {
                    UserHeader(
                        name = ownerName,
                        imageBytes = imageBytes,
                        hasUnreadNotifications = hasUnreadNotices || pendingInviteCount > 0,
                        onNotificationsClick = { noticePage = OwnerNoticePage.INBOX },
                        onProfileClick = onProfileClick,
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (tab) {
                        OwnerTab.CAMPSITES -> MyCampsitesScreen(
                            ownerId = ownerId,
                            onCampsiteClick = { campsite -> selectedCampsiteId = campsite.id },
                            onRegisterClick = { registering = true },
                            onMessagesClick = { tab = OwnerTab.MESSAGES }
                        )

                        //reservations (US 02.07.01-03)
                        OwnerTab.BOOKINGS -> OwnerReservationsScreen(
                            ownerId = ownerId,
                            onBack = { tab = OwnerTab.CAMPSITES },
                            onOpenMessage = { threadId = it; tab = OwnerTab.MESSAGES }
                        )

                        //reservation messages (US 02.12.01)
                        OwnerTab.MESSAGES -> key(threadId) {
                            MessageCenter(
                                ownerId, MessageSide.OWNER, initialReservationId = threadId,
                                onBack = { tab = OwnerTab.CAMPSITES; threadId = null },
                                onNotifications = { noticePage = OwnerNoticePage.INBOX }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One bottom-bar item, coloured like the admin side's. */
@Composable
private fun RowScope.OwnerTabItem(
    icon: String,
    label: String,
    tab: OwnerTab,
    selected: OwnerTab,
    tag: String,
    hasUnread: Boolean = false,
    onSelect: (OwnerTab) -> Unit
) {
    NavigationBarItem(
        modifier = Modifier.testTag(tag),
        selected = selected == tab,
        onClick = { onSelect(tab) },
        icon = {
            Box {
                GlyphIcon(icon)
                if (hasUnread) {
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
                            .testTag("ownerUnreadMessagesDot")
                    )
                }
            }
        },
        label = { Text(label) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = BirchBarkColors.DarkGreen,
            selectedTextColor = BirchBarkColors.Gold,
            indicatorColor = BirchBarkColors.Gold,
            unselectedIconColor = BirchBarkColors.MutedText,
            unselectedTextColor = BirchBarkColors.MutedText
        )
    )
}
