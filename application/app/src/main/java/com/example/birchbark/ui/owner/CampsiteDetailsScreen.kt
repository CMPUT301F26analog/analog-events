package com.example.birchbark.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.PhotoCard
import com.example.birchbark.ui.theme.StatusChip
import com.example.birchbark.ui.theme.birchBarkButtonColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.Campsite
import com.example.birchbark.model.CampsiteRepository
import com.example.birchbark.model.CurrentLottery
import com.example.birchbark.model.Lottery
import com.example.birchbark.model.LotteryRepository
import com.example.birchbark.util.MapUtils
import com.example.birchbark.util.Time
import com.example.birchbark.model.BookedDates
import com.example.birchbark.model.Reservation
import com.example.birchbark.model.ReservationRepository
import android.util.Log
import com.example.birchbark.model.LotteryInviteRepository
import com.example.birchbark.model.OwnerWaitlistRepository

/**
 * US 02.01.04 View campsite details. The owner's campsite details screen from
 * the My Campgrounds mockup. Opens when the owner taps a campsite in their
 * list, shows all the saved details, and has a button to update them.
 * Also shows if the campsite has a lottery, and has a Campsite Lottery button
 * to create one (US 02.04.01) or an Edit Lottery button to update the current
 * one (US 02.04.06).
 *
 * CampsiteDetailsScreen loads the campsite and its lotteries from Firestore, and
 * CampsiteDetailsContent just draws what it's given so the intent tests can use
 * fake data.
 *
 * The View Gallery button opens the campsite's photos, where the owner can
 * add or remove them (US 02.01.02).
 *
 * US 02.02.01: opens the locally generated promotional QR code.
 * Outstanding issues. Map location just shows the coordinates for now.
 * If the owner set a map location, it shows on a small map with the camp pin
 * (US 02.01.02).
 *
 * Outstanding issues. The mockup also has a Generate QR Code button, that
 * belongs to another story so it isn't here yet.
 */

/**
 * Loads one campsite and its lotteries and shows its details. Loads again every
 * time the screen opens, so changes from other screens show up right away.
 *
 * @param campsiteId the Firestore ID of the campsite to show.
 * @param onEditClick called with the campsite when the owner taps update.
 * @param onBack called when the owner taps back.
 * @param onLotteryClick called with the campsite when the owner taps Campsite Lottery.
 * @param onEditLotteryClick called with the campsite when the owner taps Edit Lottery (US 02.04.06).
 * @param onGalleryClick called with the campsite when the owner taps View Gallery (US 02.01.02).
 * @param onQrClick called with the campsite when the owner taps View QR Code (US 02.02.01).
 * @param onInviteClick called with the current lottery when the owner taps Invite Another Owner (US 02.04.08).
 * @param onViewWaitlist opens the selected lottery waitlist (US 02.09.01).
 */
@Composable
fun CampsiteDetailsScreen(
    campsiteId: String,
    onEditClick: (Campsite) -> Unit,
    onBack: () -> Unit,
    onLotteryClick: (Campsite) -> Unit = {},
    onEditLotteryClick: (Campsite) -> Unit = {},
    onViewWaitlist: (String) -> Unit = {},
    onGalleryClick: (Campsite) -> Unit = {},
    onQrClick: ((Campsite) -> Unit)? = null,
    onInviteClick: (Lottery) -> Unit = {}
) {
    val repository = remember { CampsiteRepository() }
    val lotteryRepository = remember { LotteryRepository() }
    val inviteRepository = remember { LotteryInviteRepository() }
    var withdrawing by remember(campsiteId) { mutableStateOf(false) }
    val reservationRepository = remember { ReservationRepository() }
    var loadedCampsite by remember { mutableStateOf<Campsite?>(null) }
    // bug fix for multicampsite lottery detail view
    val waitlistRepository = remember { OwnerWaitlistRepository() }
    var waitlistError by remember(campsiteId) { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lotteries by remember { mutableStateOf<List<Lottery>?>(null) }
    var lotteryLoadFailed by remember { mutableStateOf(false) }
    //US 02.06.01: confirmed reservations for this campsite, null while loading
    var booked by remember { mutableStateOf<List<Reservation>?>(null) }

    //load every time the screen opens
    LaunchedEffect(campsiteId) {
        repository.getCampsite(campsiteId, object : CampsiteRepository.LoadCallback {
            override fun onLoaded(campsite: Campsite) {
                loadedCampsite = campsite
                //US 02.06.01: needs the owner's ID, so load once the campsite is here
                reservationRepository.getReservationsForOwner(
                    campsite.ownerId,
                    onResult = { found -> booked = BookedDates.forCampsite(found, campsite.id) },
                    onFailure = { booked = emptyList() }
                )
            }

            override fun onNotFound() {
                errorMessage = "This campsite doesn't exist anymore"
            }

            override fun onError(error: Exception) {
                errorMessage = "Couldn't load the campsite, check your connection and try again"
            }
        })
        lotteryRepository.getLotteriesForCampsite(campsiteId, object : LotteryRepository.ListCallback {
            override fun onLoaded(lotteries: List<Lottery>) {
                setLotteries(lotteries)
                drawDueLotteries(lotteries)
            }

            override fun onError(error: Exception) {
                lotteryLoadFailed = true
            }

            //the parameter is also called lotteries, so set the screen's one through this
            fun setLotteries(found: List<Lottery>) {
                lotteries = found
            }

            //US 02.05.01: run the draw for any lottery whose registration has closed
            fun drawDueLotteries(found: List<Lottery>) {
                val now = System.currentTimeMillis()
                for (lottery in found) {
                    reservationRepository.runDrawIfDue(
                        lottery,
                        now,
                        onResult = { result ->
                            if (result == ReservationRepository.DrawResult.DRAWN) {
                                //show it as drawn without reloading
                                lotteries = lotteries?.map {
                                    if (it.id == lottery.id) it.copy(drawn = true) else it
                                }
                            }
                        },
                        //nothing saved on failure, so it just tries again next time the screen opens
                        onFailure = { error -> Log.e("LotteryDraw", "Draw failed for ${lottery.id}", error) }
                    )
                }
            }
        })
    }

    val shown = loadedCampsite
    val error = errorMessage
    val lotteryList = lotteries

    if (error != null) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(error)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
    } else if (shown == null) {
        //still loading
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        val now = Time.now()
        val lotteryText = if (lotteryLoadFailed) {
            "Couldn't load the lottery"
        } else if (lotteryList == null) {
            "Loading..."
        } else {
            lotteryStatusText(lotteryList, now)
        }
        //only let them make a new lottery if there isn't one going already
        val canCreateLottery = lotteryList != null &&
                currentLottery(lotteryList, now) == null

        //US 02.04.08: the campsite could be in another owner's lottery, only the
        //owner who made it can edit it or invite more campsites
        val current = lotteryList?.let { CurrentLottery.pick(it) }
        val ownsLottery = current != null && current.ownerId == shown.ownerId

        // Bug fix to allow an owner to leave a multicampsite lottery depending
        // on campsite they are viewing.
        val withdrawableLottery = current?.takeIf {
            !ownsLottery && shown.id in it.campsiteIds && now < it.registrationEnd
        }

        val canEditLottery = ownsLottery

        val selectedLottery = lotteryList?.let { list ->
            currentLottery(list, now)
                ?: list.maxByOrNull { it.registrationStart }
        }

        CampsiteDetailsContent(
            campsite = shown,
            onEditClick = { onEditClick(shown) },
            onBack = onBack,
            lotteryText = lotteryText,
            canCreateLottery = canCreateLottery,
            onLotteryClick = { onLotteryClick(shown) },
            canEditLottery = canEditLottery,
            onEditLotteryClick = { onEditLotteryClick(shown) },
            onGalleryClick = { onGalleryClick(shown) },
            onQrClick = onQrClick?.let { callback -> { callback(shown) } },
            canInvite = ownsLottery,
            onInviteClick = { current?.let { onInviteClick(it) } },
            bookedDatesText = booked?.let { BookedDates.label(it) } ?: "Loading...",
            canViewWaitlist = selectedLottery?.id?.isNotBlank() == true,
          // Edited to handle invited owner access to view lottery details
            onViewWaitlist = {
                selectedLottery?.takeIf { it.id.isNotBlank() }?.let { lottery ->
                    if (lottery.ownerId == shown.ownerId) {
                        onViewWaitlist(lottery.id)
                    } else {
                        waitlistRepository.prepareInvitedRead(
                            lotteryId = lottery.id,
                            campsite = shown,
                            onReady = { onViewWaitlist(lottery.id) },
                            onFailure = {
                                waitlistError = it.localizedMessage ?: "Unable to open waitlist."
                            }
                        )
                    }
                }
            },
            // withdraw a specific campsite from a multi campsite lottery
            onWithdrawCampsite = withdrawableLottery?.let { lottery ->
                {
                    if (!withdrawing) {
                        withdrawing = true
                        inviteRepository.withdrawCampsite(
                            lottery.id,
                            shown.id,
                            object : LotteryInviteRepository.DoneCallback {
                                override fun onDone() {
                                    withdrawing = false
                                    lotteries = lotteries?.filterNot { it.id == lottery.id }
                                }

                                override fun onError(message: String) {
                                    withdrawing = false
                                    errorMessage = message
                                }
                            }
                        )
                    }
                }
            },
        )
        // Alert dialog box in case of not able to load a lottery detail
        waitlistError?.let { message ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { waitlistError = null },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { waitlistError = null }) { Text("OK") }
                }
            )
        }
    }
}

/**
 * Draws every saved detail of a campsite: a photo header, then the details
 * grouped in cards like the admin screens, then the actions. Anything the
 * owner left empty says "Not set" so it's clear it's missing. See #114 in LLM.md.
 *
 * @param campsite the campsite to show.
 * @param onEditClick called when the owner taps update.
 * @param onBack called when the owner taps back.
 * @param lotteryText what to show for the campsite's lottery, like "No lottery yet".
 * @param canCreateLottery true to show the Campsite Lottery button.
 * @param onLotteryClick called when the owner taps Campsite Lottery.
 * @param canEditLottery true to show the Edit Lottery button.
 * @param onEditLotteryClick called when the owner taps Edit Lottery.
 * @param onGalleryClick called when the owner taps View Gallery (US 02.01.02).
 * @param canInvite true to show the Invite Another Owner button (US 02.04.08).
 * @param onInviteClick called when the owner taps Invite Another Owner.
 * @param bookedDatesText the campsite's booked date ranges, one per line (US 02.06.01).
 * @param onQrClick optional action for viewing the campsite QR code (US 02.02.01).
 * @param onWithdrawCampsite removes the displayed invited campsite from its lottery.
 * @param canViewWaitlist true when a lottery waitlist can be viewed (US 02.09.01).
 * @param onViewWaitlist called when the owner taps View Waitlist.
 */
@Composable
fun CampsiteDetailsContent(
    campsite: Campsite,
    onEditClick: () -> Unit,
    onBack: () -> Unit,
    lotteryText: String = "No lottery yet",
    canCreateLottery: Boolean = false,
    onLotteryClick: () -> Unit = {},
    canEditLottery: Boolean = false,
    onEditLotteryClick: () -> Unit = {},
    onGalleryClick: () -> Unit = {},
    canInvite: Boolean = false,
    onInviteClick: () -> Unit = {},
    bookedDatesText: String = "No booked dates yet",
    canViewWaitlist: Boolean = false,
    onViewWaitlist: () -> Unit = {},
    onQrClick: (() -> Unit)? = null,
    onWithdrawCampsite: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BirchBarkColors.DarkGreen)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹ Back", color = BirchBarkColors.Gold) }

        //photo header with the name and location, like the admin and entrant cards
        PhotoCard(
            height = 220.dp,
            coverImageId = campsite.coverImageId,
            imageUrl = campsite.allImages().firstOrNull(),
            campsiteId = campsite.id,
            topRow = {
                StatusChip(if (campsite.maxOccupancy == 1) "Up to 1 party" else "Up to ${campsite.maxOccupancy} parties")
            },
            bottomStart = {
                Text(
                    campsite.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = BirchBarkColors.Cream,
                    modifier = Modifier.testTag("detailsName")
                )
                Text(campsite.location, color = BirchBarkColors.Cream)
            }
        )

        DetailsSection("About") {
            DetailRow("Description", campsite.description)
            DetailRow("Max occupancy", campsite.maxOccupancy.toString())
            DetailRow("Tags", campsite.tags.joinToString(", "))
            DetailRow("Price per night", campsite.price?.let { "$" + String.format("%.2f", it) } ?: "")
            DetailRow(
                "Rating",
                campsite.averageRating()?.let { String.format("%.1f", it) } ?: "No ratings"
            )
        }

        DetailsSection("Policies") {
            DetailRow("Rules", campsite.rules)
            DetailRow("Cancellation policy", campsite.cancellationPolicy)
        }

        DetailsSection("Location") {
            //US 02.01.02: the camp pin on a map, or Not set if there isn't one
            if (MapUtils.isValidLocation(campsite.latitude, campsite.longitude)) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text("Map location", style = MaterialTheme.typography.labelMedium, color = BirchBarkColors.MutedText)
                    Text(
                        MapUtils.locationText(campsite.latitude, campsite.longitude),
                        color = BirchBarkColors.Cream,
                        modifier = Modifier.testTag("mapLocationText")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CampsiteMap(
                        latitude = campsite.latitude,
                        longitude = campsite.longitude,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .testTag("detailsMap")
                    )
                }
            } else {
                DetailRow("Map location", "")
            }
        }

        DetailsSection("Lottery and bookings") {
            DetailRow("Lottery", lotteryText)
            DetailRow("Booked dates", bookedDatesText)
            if (canViewWaitlist) {
                OutlinedButton(
                    onClick = onViewWaitlist,
                    border = BorderStroke(1.dp, BirchBarkColors.Gold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .testTag("viewWaitlistButton")
                ) {
                    Text("View Waitlist", color = BirchBarkColors.Gold)
                }
                // allow to withdraw specified campsite from multi camp lottery
                if (onWithdrawCampsite != null) {
                    OutlinedButton(
                        onClick = onWithdrawCampsite,
                        modifier = Modifier.fillMaxWidth().testTag("withdrawCampsiteButton")
                    ) {
                        Text("Remove this campsite from lottery", color = BirchBarkColors.Gold)
                    }
                }
            }
        }

        //main actions in gold, the rest outlined, like the admin screens
        Button(
            onClick = onEditClick,
            colors = birchBarkButtonColors(),
            modifier = Modifier.fillMaxWidth().testTag("editButton")
        ) {
            Text("Update Campsite Details")
        }
        if (canCreateLottery) {
            Button(
                onClick = onLotteryClick,
                colors = birchBarkButtonColors(),
                modifier = Modifier.fillMaxWidth().testTag("lotteryButton")
            ) {
                Text("Campsite Lottery")
            }
        }
        //US 02.04.06: edit the current lottery
        if (canEditLottery) {
            Button(
                onClick = onEditLotteryClick,
                colors = birchBarkButtonColors(),
                modifier = Modifier.fillMaxWidth().testTag("editLotteryButton")
            ) {
                Text("Edit Lottery")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            //US 02.01.02: the campsite's photos
            OutlinedButton(
                onClick = onGalleryClick,
                border = BorderStroke(1.dp, BirchBarkColors.Gold),
                modifier = Modifier.weight(1f).testTag("viewGalleryButton")
            ) {
                Text("View Gallery", color = BirchBarkColors.Gold)
            }
            if (onQrClick != null) {
                OutlinedButton(
                    onClick = onQrClick,
                    border = BorderStroke(1.dp, BirchBarkColors.Gold),
                    modifier = Modifier.weight(1f).testTag("viewQrButton")
                ) {
                    Text("View QR Code", color = BirchBarkColors.Gold)
                }
            }
        }
        //US 02.04.08: invite other owners' campsites into this lottery
        if (canInvite) {
            OutlinedButton(
                onClick = onInviteClick,
                border = BorderStroke(1.dp, BirchBarkColors.Gold),
                modifier = Modifier.fillMaxWidth().testTag("inviteOwnerButton")
            ) {
                Text("Invite Another Owner", color = BirchBarkColors.Gold)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

/**
 * A rounded card with a gold heading, grouping related details like the
 * admin screens' cards.
 *
 * @param title the section heading, like "Policies".
 * @param content the rows inside the card.
 */
@Composable
private fun DetailsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BirchBarkColors.TealCard)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = BirchBarkColors.Gold
            )
            Spacer(modifier = Modifier.height(4.dp))
            content()
        }
    }
}

/**
 * One label and value on the details screen.
 *
 * @param label what the value is, like "Rules".
 * @param value the value, or empty to show "Not set".
 */
@Composable
private fun DetailRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = BirchBarkColors.MutedText)
        Text(if (value.isBlank()) "Not set" else value, color = BirchBarkColors.Cream)
    }
}