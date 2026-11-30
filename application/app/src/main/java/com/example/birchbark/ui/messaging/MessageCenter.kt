package com.example.birchbark.ui.messaging

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.text.format.DateUtils
import com.example.birchbark.model.*
import com.example.birchbark.ui.notifications.DaySeparator
import com.example.birchbark.ui.notifications.FeedDays
import com.example.birchbark.ui.notifications.MessageBubble
import com.example.birchbark.ui.theme.Avatar
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.ChipKind
import com.example.birchbark.ui.theme.EmptyState
import com.example.birchbark.ui.theme.ScreenTitle
import com.example.birchbark.ui.theme.StatusChip
import com.example.birchbark.util.datesLabelOrNull
import kotlinx.coroutines.delay
import java.time.LocalDate

/**
 * Destinations within the participant Message Center. SENT follows a confirmed write.
 *
 * We try not to mix data classes with composoable or model files. However, setting this as
 * a private ENUM class only makes this accessable to THIS messagecenter.
 *
 **/
private enum class Page { INBOX, COMPOSE, THREAD, SENT }

/**
 * US 01.14.01 and US 02.12.01.
 *
 * Shared Compose route for the inbox, recipient picker and replies.
 * Listens to the selected booking so an open conversation becomes read-only when sending closes.
 *
 * @Note See #[RW-2-LLM] in LLM.md
 * @Note Restyled to look like a messaging app, see #135 in LLM.md
 *
 * @param fid installation FID of the registered participant.
 * @param side role selected in navigation.
 * @param initialReservationId booking to open directly, or null to start in the inbox.
 * @param onBack returns to the calling role screen.
 * @param onNotifications opens the owner's notification destination when supplied.
 * @param repository provides bookings, live history, sends and read receipts.
 */
@Composable
fun MessageCenter(
    fid: String, side: MessageSide, initialReservationId: String? = null,
    onBack: () -> Unit, onNotifications: (() -> Unit)? = null,
    repository: ReservationMessaging = remember { FirestoreMessageRepository() }
) {
    var page by rememberSaveable { mutableStateOf(if (initialReservationId == null) Page.INBOX else Page.THREAD) }
    var id by rememberSaveable { mutableStateOf(initialReservationId) }
    var siteId by rememberSaveable { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    var inbox by remember { mutableStateOf<List<ConversationSummary>?>(null) }
    var choices by remember { mutableStateOf<List<MessageBooking>?>(null) }
    var booking by remember(id) { mutableStateOf<Reservation?>(null) }
    var bookingLoaded by remember(id) { mutableStateOf(false) }
    var history by remember(id) { mutableStateOf<List<ReservationMessage>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    val selected = id
    val summary = inbox?.find { it.id == selected }
    val choice = choices?.find { it.id == selected }
    val failed: MessageFailure = { error = it.localizedMessage ?: "Unable to load messages." }

    DisposableEffect(fid, side, retry) {
        val sub = repository.inbox(fid, side, { inbox = it }, failed)
        onDispose { sub.cancel() }
    }
    DisposableEffect(fid, side, page, retry) {
        var current = true
        if (page == Page.COMPOSE || page == Page.THREAD) {
            repository.bookings(fid, side, { if (current) choices = it }, { if (current) failed(it) })
        }
        onDispose { current = false }
    }
    DisposableEffect(selected, retry) {
        val sub = selected?.let { key ->
            repository.booking(key, { booking = it; bookingLoaded = true }, {
                // A deleted booking can no longer authorize sending. The archived thread remains readable.
                booking = null
                bookingLoaded = true
                failed(it)
            })
        }
        onDispose { sub?.cancel() }
    }
    DisposableEffect(selected, summary != null, page, retry) {
        val sub = if (selected != null && summary != null && page == Page.THREAD)
            repository.history(selected, { history = it }, failed) else null
        onDispose { sub?.cancel() }
    }
    LaunchedEffect(selected, summary?.lastId, history.lastOrNull()?.id, page, retry) {
        if (page == Page.THREAD && summary != null && summary.unread(fid) &&
            summary.lastId == history.lastOrNull()?.id) {
            repository.markSeen(summary.id, side, summary.lastId, failed)
        }
    }
    // Refresh eligibility at the exclusive checkout instant, including in an already-open composer.
    val now by produceState(System.currentTimeMillis(), booking, choices) {
        while (true) {
            value = System.currentTimeMillis()
            val next = (choices.orEmpty().mapNotNull { it.reservation.endDate } + listOfNotNull(booking?.endDate))
                .filter { it > value }.minOrNull() ?: break
            delay((next - value).coerceAtLeast(1L))
        }
    }
    fun back() {
        if (busy) return
        if (page == Page.INBOX || initialReservationId != null) onBack()
        else {
            page = Page.INBOX
            id = null
            siteId = null
            draft = ""
            error = null
        }
    }
    BackHandler { back() }

    Column(
        Modifier.fillMaxSize().background(BirchBarkColors.DarkGreen).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        //header: back, title, and a gold New button
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { back() }, enabled = !busy) {
                Text("←", color = BirchBarkColors.Cream, style = MaterialTheme.typography.headlineSmall)
            }
            ScreenTitle("Messages", Modifier.weight(1f))
            if (page != Page.COMPOSE) {
                Button(
                    onClick = { id = null; siteId = null; draft = ""; error = null; page = Page.COMPOSE },
                    enabled = !busy,
                    shape = RoundedCornerShape(50),
                    colors = goldButton()
                ) { Text("✎ New", fontWeight = FontWeight.Bold) }
            }
        }

        //owners switch between messages and sent notifications with pills instead of a side rail
        if (side == MessageSide.OWNER) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Messages", page == Page.INBOX, enabled = !busy) {
                    page = Page.INBOX; id = null; error = null; draft = ""
                }
                Pill("Notifications", false, enabled = onNotifications != null && !busy) {
                    onNotifications?.invoke()
                }
            }
        }

        Column(
            Modifier.weight(1f).fillMaxWidth()
                .then(if (page == Page.COMPOSE) Modifier.verticalScroll(rememberScrollState()) else Modifier),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (page) {
                Page.INBOX -> Inbox(inbox, side, fid) {
                    id = it; page = Page.THREAD; draft = ""; error = null
                }
                Page.SENT -> SentCard { page = Page.THREAD }
                Page.COMPOSE, Page.THREAD -> {
                    val composing = page == Page.COMPOSE
                    if (composing) {
                        val active = choices.orEmpty().filter { it.reservation.acceptsMessages(now) }
                        MessageCard {
                            Text("New message", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold, color = BirchBarkColors.Cream)
                            if (choices == null && error == null) {
                                LinearProgressIndicator(Modifier.fillMaxWidth(), color = BirchBarkColors.Gold)
                            }
                            val sites = active.distinctBy { it.reservation.campsiteId }
                            Picker(sites.find { it.reservation.campsiteId == siteId }?.siteName ?: "Campsite",
                                sites, { it.siteName }, !busy) { siteId = it.reservation.campsiteId; id = null }
                            Picker(choice?.label(side) ?: if (side == MessageSide.OWNER) "Find entrant" else "Choose booking",
                                active.filter { it.reservation.campsiteId == siteId }, {
                                    "${it.label(side)} · ${it.reservation.datesLabelOrNull().orEmpty()}"
                                }, siteId != null && !busy) { id = it.id }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("To  ", color = BirchBarkColors.MutedText)
                                StatusChip(choice?.label(side) ?: "Select a booking",
                                    if (choice != null) ChipKind.ACTIVE else ChipKind.NEUTRAL)
                            }
                            if (choices != null && active.isEmpty()) {
                                Text("No active confirmed bookings.", color = BirchBarkColors.MutedText)
                            }
                        }
                    } else {
                        ThreadHeader(summary?.label(side) ?: choice?.label(side) ?: "Reservation conversation",
                            summary?.siteName ?: choice?.siteName.orEmpty())
                        History(history, fid, summary?.entrantName ?: booking?.entrantName.orEmpty(),
                            summary?.siteName ?: choice?.siteName.orEmpty(), Modifier.weight(1f))
                    }
                    val canSend = booking?.acceptsMessages(now) == true
                    if ((selected == null && composing) || canSend) {
                        //chat-style input bar: rounded field with a gold send button beside it
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(draft, { draft = it; attempt = null }, enabled = !busy, maxLines = 4,
                                placeholder = { Text(if (composing) "Message" else "Reply to message") },
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = BirchBarkColors.Gold,
                                    unfocusedBorderColor = BirchBarkColors.AvatarGreen,
                                    focusedContainerColor = BirchBarkColors.TealCard,
                                    unfocusedContainerColor = BirchBarkColors.TealCard
                                ),
                                modifier = Modifier.weight(1f))
                            Button(enabled = !busy, shape = RoundedCornerShape(50), colors = goldButton(), onClick = {
                                if (selected == null || draft.isBlank()) {
                                    error = "Select a valid recipient and enter a non-empty message."
                                } else {
                                    busy = true
                                    error = null
                                    val messageId = attempt ?: java.util.UUID.randomUUID().toString()
                                    attempt = messageId
                                    repository.send(selected, side, fid, messageId, draft, {
                                        busy = false; attempt = null; draft = ""; page = Page.SENT
                                    }, { busy = false; failed(it) })
                                }
                            }) { Text(if (busy) "…" else "Send", fontWeight = FontWeight.Bold) }
                        }
                    } else if (!bookingLoaded) {
                        LinearProgressIndicator(Modifier.fillMaxWidth(), color = BirchBarkColors.Gold)
                    } else {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            StatusChip(when (booking?.status) {
                                ReservationStatus.CANCELLED -> "Read-only · booking cancelled"
                                ReservationStatus.REJECTED -> "Read-only · booking rejected"
                                ReservationStatus.CONFIRMED -> "Read-only · checkout has passed"
                                else -> "Read-only · booking is no longer active"
                            }, ChipKind.PAST)
                        }
                    }
                }
            }
        }
        error?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                TextButton(onClick = { error = null; retry++ }) { Text("Refresh", color = BirchBarkColors.Gold) }
            }
        }
    }
}

/** Gold button colours, matching the rest of the app. */
@Composable
private fun goldButton() = ButtonDefaults.buttonColors(
    containerColor = BirchBarkColors.Gold,
    contentColor = BirchBarkColors.DarkGreen
)

/** A rounded teal card that holds a group of rows. */
@Composable
private fun MessageCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BirchBarkColors.TealCard).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

/** One pill tab; gold when selected, like the owner reservations tabs. */
@Composable
private fun Pill(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) BirchBarkColors.Gold else BirchBarkColors.TealCard,
            contentColor = if (selected) BirchBarkColors.DarkGreen else BirchBarkColors.Cream
        )
    ) { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) }
}

/**
 * Displays [options] using [label] and passes the selected item to [pick].
 **/
@Composable
private fun <T> Picker(title: String, options: List<T>, label: (T) -> String, enabled: Boolean, pick: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            enabled = enabled && options.isNotEmpty(),
            onClick = { expanded = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(title, Modifier.weight(1f), color = BirchBarkColors.Cream, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("▾", color = BirchBarkColors.Gold, style = MaterialTheme.typography.titleLarge)
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            options.forEach { item ->
                DropdownMenuItem(text = { Text(label(item)) }, onClick = { expanded = false; pick(item) })
            }
        }
    }
}

/**
 * Displays each counterpart, latest preview and receipt for [fid]. Selecting a row passes its
 * reservation ID to [open].
 **/
@Composable
private fun Inbox(rows: List<ConversationSummary>?, side: MessageSide, fid: String, open: (String) -> Unit) {
    when {
        rows == null -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BirchBarkColors.Gold)
        }
        rows.isEmpty() -> EmptyState("No conversations yet", "Tap ✎ New to message a confirmed booking.",
            Modifier.fillMaxWidth())
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(rows, key = { it.id }) { row ->
                val name = row.label(side)
                val unread = row.unread(fid)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BirchBarkColors.TealCard)
                        .clickable { open(row.id) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(name, size = 44.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name, Modifier.weight(1f), color = BirchBarkColors.Cream, maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold)
                            Text(DateUtils.getRelativeTimeSpanString(row.sentAt).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unread) BirchBarkColors.Gold else BirchBarkColors.MutedText)
                        }
                        Text(row.siteName, style = MaterialTheme.typography.labelMedium, color = BirchBarkColors.Gold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(row.preview, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (unread) BirchBarkColors.Cream else BirchBarkColors.MutedText,
                            fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal)
                    }
                    //gold dot for unread, like a messaging app
                    if (unread) Box(Modifier.size(10.dp).background(BirchBarkColors.Gold, CircleShape))
                }
            }
        }
    }
}

/** The strip at the top of an open conversation: who it's with and which campsite. */
@Composable
private fun ThreadHeader(name: String, site: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BirchBarkColors.TealCard).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(name)
        Column(Modifier.padding(start = 12.dp)) {
            Text(name, color = BirchBarkColors.Cream, fontWeight = FontWeight.Bold, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            if (site.isNotBlank()) {
                Text(site, style = MaterialTheme.typography.labelMedium, color = BirchBarkColors.Gold)
            }
        }
    }
}

/** Shown after a send succeeds, with a way back into the conversation. */
@Composable
private fun SentCard(onView: () -> Unit) {
    MessageCard {
        Text("✓ Message sent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
            color = BirchBarkColors.Gold)
        Button(onClick = onView, shape = RoundedCornerShape(50), colors = goldButton()) {
            Text("View conversation", fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Displays messages in chronological order as chat bubbles grouped by day, mine on the right,
 * and scrolls to the latest entry.
 **/
@Composable
private fun History(messages: List<ReservationMessage>, fid: String, entrant: String, site: String, modifier: Modifier) {
    val list = rememberLazyListState()
    val days = FeedDays.byDay(messages, { it.sentAt })
    val today = LocalDate.now()
    //one separator per day plus one row per message
    val rowCount = days.size + messages.size
    LaunchedEffect(messages.lastOrNull()?.id) { if (rowCount > 0) list.scrollToItem(rowCount - 1) }
    LazyColumn(modifier.fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEach { (day, dayMessages) ->
            item(key = "day-$day") { DaySeparator(FeedDays.dayLabel(dayMessages.first().sentAt, today)) }
            items(dayMessages, key = { it.id }) { m ->
                val mine = m.sender == fid
                MessageBubble(
                    fromMe = mine,
                    header = null,
                    title = if (mine) "You" else if (m.ownerSent) "$site management" else entrant,
                    body = m.body,
                    footer = null,
                    time = FeedDays.timeLabel(m.sentAt)
                )
            }
        }
    }
}
