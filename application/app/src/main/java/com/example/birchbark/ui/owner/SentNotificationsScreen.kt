package com.example.birchbark.ui.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.example.birchbark.model.AppNotification
import com.example.birchbark.model.Campsite
import com.example.birchbark.model.CampsiteRepository
import com.example.birchbark.model.Lottery
import com.example.birchbark.model.LotteryRepository
import com.example.birchbark.model.NotificationRepository
import com.example.birchbark.model.SentNotifications
import com.example.birchbark.ui.notifications.DaySeparator
import com.example.birchbark.ui.notifications.FeedDays
import com.example.birchbark.ui.notifications.MessageBubble
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.ScreenTitle
import com.example.birchbark.util.Time
import java.time.LocalDate
import androidx.activity.compose.BackHandler
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.birchbark.model.RegistrationChecker
import com.example.birchbark.model.WaitlistMessage
import com.example.birchbark.util.datesLabel
import com.google.firebase.firestore.FirebaseFirestore

/**
 * US 02.10.02 View sent notifications. Shows the owner every notification they
 * sent, newest first, with the message, which lottery it went to and the date.
 * Opens from the Sent Notifications button on Your Campsites.
 *
 * SentNotificationsScreen loads from Firestore, and SentNotificationsContent
 * just draws so the intent tests can use fake messages.
 *
 * Outstanding issues. None.
 */

/**
 * Loads everything the owner sent, plus the lotteries and campsite names to
 * say which lottery each message went to.
 *
 * @param ownerId the owner whose sent notifications to show.
 * @param onBack called when the owner taps Back.
 */
@Composable
fun SentNotificationsScreen(ownerId: String, onBack: () -> Unit) {
    var sent by remember { mutableStateOf<List<AppNotification>?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var campsiteNames by remember { mutableStateOf(mapOf<String, String>()) }
    //lottery ID to its label, filled in as each lottery loads
    var lotteryLabels by remember { mutableStateOf(mapOf<String, String>()) }

    LaunchedEffect(ownerId) {
        //all campsites, since a shared lottery (US 02.04.08) can have other owners' campsites
        CampsiteRepository().getAllCampsites(object : CampsiteRepository.ListCallback {
            override fun onLoaded(campsites: List<Campsite>) {
                campsiteNames = campsites.associate { it.id to it.name }

                NotificationRepository().getSentBy(
                    ownerId,
                    onResult = { found ->
                        sent = found
                        loadLotteryLabels(found.mapNotNull { it.lotteryId }.distinct())
                    },
                    onFailure = { errorMessage = "Couldn't load your sent notifications, check your connection and try again" }
                )
            }

            override fun onError(error: Exception) {
                errorMessage = "Couldn't load your sent notifications, check your connection and try again"
            }

            //loads each lottery once and saves its label
            fun loadLotteryLabels(lotteryIds: List<String>) {
                val lotteryRepository = LotteryRepository()
                for (id in lotteryIds) {
                    lotteryRepository.getLottery(id, object : LotteryRepository.LoadCallback {
                        override fun onLoaded(lottery: Lottery) {
                            lotteryLabels = lotteryLabels + (id to SentNotifications.lotteryLabel(lottery, campsiteNames))
                        }

                        override fun onNotFound() {
                            lotteryLabels = lotteryLabels + (id to SentNotifications.lotteryLabel(null, campsiteNames))
                        }

                        override fun onError(error: Exception) {
                            lotteryLabels = lotteryLabels + (id to "Couldn't load the lottery")
                        }
                    })
                }
            }
        })
    }

    val list = sent
    val error = errorMessage
    if (error != null) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(error)
        }
    } else if (list == null) {
        //still loading
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        SentNotificationsContent(
            messages = SentNotifications.group(list),
            lotteryLabels = lotteryLabels,
            onBack = onBack
        )
    }
}

/**
 * Draws the sent messages like a messaging app: gold bubbles on the right,
 * grouped by day, newest at the bottom. See #118 in LLM.md.
 *
 * @param messages the owner's sent messages, from [SentNotifications.group].
 * @param lotteryLabels which lottery each one went to, by lottery ID.
 * @param onBack called when the owner taps Back.
 */
@Composable
fun SentNotificationsContent(
    messages: List<SentNotifications.SentMessage>,
    lotteryLabels: Map<String, String>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BirchBarkColors.DarkGreen)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹ Back", color = BirchBarkColors.Gold) }
        ScreenTitle("Sent Notifications")

        if (messages.isEmpty()) {
            Text(
                "You haven't sent any notifications yet",
                color = BirchBarkColors.MutedText,
                modifier = Modifier.testTag("noSentNotifications")
            )
        } else {
            val today = LocalDate.now()
            //the owner's own messages: gold bubbles on the right, newest at the bottom
            LazyColumn(
                modifier = Modifier.weight(1f),
                reverseLayout = true,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for ((day, dayMessages) in FeedDays.byDay(messages, { it.createdAt })) {
                    items(dayMessages) { message ->
                        val lotteryId = message.lotteryId
                        MessageBubble(
                            fromMe = true,
                            header = if (lotteryId == null) "Not about a lottery" else lotteryLabels[lotteryId] ?: "Loading...",
                            title = message.title,
                            body = message.body,
                            footer = SentNotifications.recipientsText(message.recipientCount),
                            time = FeedDays.timeLabel(message.createdAt),
                            modifier = Modifier.testTag("sentNotification")
                        )
                    }
                    //reverse layout: added after the day's messages so it shows above them
                    item(key = "day-$day") {
                        DaySeparator(FeedDays.dayLabel(dayMessages.first().createdAt, today))
                    }
                }
            }
        }
    }
}

/**
 * Lets an owner notify booked entrants at one campsite or open the waitlist
 * composer for an open or drawn lottery they organize.
 */
@Composable
internal fun OwnerNotificationComposer(
    ownerId: String,
    onBack: () -> Unit,
    onWaitlist: (String) -> Unit
) {
    val notifications = remember { NotificationRepository() }
    var sites by remember(ownerId) { mutableStateOf<List<Campsite>?>(null) }
    var lotteries by remember(ownerId) { mutableStateOf<List<Lottery>?>(null) }
    var selectedSiteId by rememberSaveable(ownerId) { mutableStateOf<String?>(null) }
    var body by rememberSaveable(ownerId) { mutableStateOf("") }
    var feedback by remember(ownerId) { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var loadError by remember(ownerId) { mutableStateOf<String?>(null) }

    LaunchedEffect(ownerId) {
        CampsiteRepository().getCampsitesByOwner(ownerId, object : CampsiteRepository.ListCallback {
            override fun onLoaded(campsites: List<Campsite>) {
                sites = campsites
            }

            override fun onError(error: Exception) {
                loadError = error.localizedMessage ?: "Couldn't load campsites."
            }
        })

        FirebaseFirestore.getInstance().collection("lotteries")
            .whereEqualTo("ownerId", ownerId)
            .get()
            .addOnSuccessListener { snapshot ->
                lotteries = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Lottery::class.java)?.copy(id = doc.id)
                }.sortedByDescending { it.registrationStart }
            }
            .addOnFailureListener {
                loadError = it.localizedMessage ?: "Couldn't load lotteries."
            }
    }

    fun back() {
        if (sending) return
        if (selectedSiteId == null) {
            onBack()
        } else {
            selectedSiteId = null
            body = ""
            feedback = null
        }
    }
    BackHandler { back() }

    val selectedSite = sites.orEmpty().find { it.id == selectedSiteId }

    Column(
        modifier = Modifier.fillMaxSize().background(BirchBarkColors.DarkGreen).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TextButton(onClick = { back() }, enabled = !sending) {
            Text("‹ Back", color = BirchBarkColors.Gold)
        }
        ScreenTitle("New notification")

        when {
            selectedSite != null -> {
                Text("Booked entrants · ${selectedSite.name}", color = BirchBarkColors.Cream)
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it; feedback = null },
                    label = { Text("Message") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !sending
                )
                Button(
                    enabled = !sending && body.trim().length in 1..WaitlistMessage.MAX_LENGTH,
                    onClick = {
                        sending = true
                        feedback = null
                        notifications.sendToBookedEntrants(
                            ownerId, selectedSite, body,
                            onResult = { count ->
                                sending = false
                                body = ""
                                feedback = when (count) {
                                    0 -> "No notifications sent. All recipients opted out."
                                    1 -> "Sent to 1 entrant."
                                    else -> "Sent to $count entrants."
                                }
                            },
                            onFailure = {
                                sending = false
                                feedback = it.localizedMessage ?: "Couldn't send the notification."
                            }
                        )
                    }
                ) {
                    Text(if (sending) "Sending…" else "Send notification")
                }
                feedback?.let { Text(it, color = BirchBarkColors.Cream) }
            }

            else -> {
                loadError?.let { Text(it, color = BirchBarkColors.Cream) }
                val names = sites.orEmpty().associate { it.id to it.name }
                val now = System.currentTimeMillis()
                val eligible = lotteries.orEmpty().filter {
                    it.drawn || RegistrationChecker.isOpen(it, now)
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    item { Text("Booked entrants by campsite", color = BirchBarkColors.Cream) }
                    if (sites == null && loadError == null) {
                        item { CircularProgressIndicator() }
                    } else if (sites?.isEmpty() == true) {
                        item { Text("No campsites yet.", color = BirchBarkColors.MutedText) }
                    }
                    items(sites.orEmpty(), key = { "site-${it.id}" }) { site ->
                        TextButton(onClick = { selectedSiteId = site.id }) {
                            Text(site.name, color = BirchBarkColors.Gold)
                        }
                    }

                    item { Text("Lottery waitlists", color = BirchBarkColors.Cream) }
                    if (lotteries == null && loadError == null) {
                        item { CircularProgressIndicator() }
                    } else if (lotteries != null && eligible.isEmpty()) {
                        item { Text("No open or drawn lotteries.", color = BirchBarkColors.MutedText) }
                    }
                    items(eligible, key = { "lottery-${it.id}" }) { lottery ->
                        TextButton(onClick = { onWaitlist(lottery.id) }) {
                            Column {
                                Text(
                                    SentNotifications.lotteryLabel(lottery, names),
                                    color = BirchBarkColors.Gold
                                )
                                val status = if (lottery.drawn) "Drawn" else "Open"
                                Text(
                                    "$status · ${datesLabel(lottery.registrationStart, lottery.registrationEnd)}",
                                    color = BirchBarkColors.MutedText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}