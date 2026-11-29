package com.example.birchbark.ui.owner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.CampsiteCard
import com.example.birchbark.ui.theme.EmptyState
import com.example.birchbark.ui.theme.ScreenTitle
import com.example.birchbark.ui.theme.birchBarkButtonColors

// See #112 in LLM.md

/**
 * US 02.03.01 View my campsites. The owner's "Your Campsites" page from the
 * Owner Home mockup. Shows the campsites they registered as cards they can
 * swipe through, and tapping one opens its details. Also has a button to
 * register a new campsite (US 02.01.01), a Lottery Invites button for
 * invites from other owners (US 02.04.08), and a Sent Notifications button
 * (US 02.10.02).
 *
 * MyCampsitesScreen loads the campsites from Firestore, and MyCampsitesList
 * just draws whatever list it's given. That way the intent tests can give it
 * fake campsites without needing Firestore.
 *
 * Bookings, Messages and Sent notifications are in the owner's bottom bar
 * ([OwnerCampsitesApp]); this screen keeps Register, Lottery invites and Sent
 * notifications at the top.
 */

/**
 * Preserves the existing navigation callbacks for callers outside the Message Center.
 **/
@Composable
fun MyCampsitesScreen(
    ownerId: String,
    onCampsiteClick: (Campsite) -> Unit,
    onRegisterClick: () -> Unit = {},
    onReservationsClick: () -> Unit = {},
    onInvitesClick: () -> Unit = {},
    onSentClick: () -> Unit = {}
) {
    MyCampsitesScreen(
        ownerId = ownerId,
        onCampsiteClick = onCampsiteClick,
        onRegisterClick = onRegisterClick,
        onReservationsClick = onReservationsClick,
        onInvitesClick = onInvitesClick,
        onSentClick = onSentClick,
        onMessagesClick = {}
    )
}

/**
 * Loads the owner's campsites and shows them.
 *
 * @param ownerId the owner's ID, used to only load the campsites they registered.
 * @param onCampsiteClick called with the campsite the owner tapped.
 * @param onRegisterClick called when the owner taps Register a Campsite.
 * @param onReservationsClick called when the owner taps My Reservations (US 02.07.01).
 * @param onInvitesClick called when the owner taps Lottery Invites (US 02.04.08).
 * @param onMessagesClick opens the reservation Message Center (US 02.12.01).
 * @param onSentClick called when the owner taps Sent Notifications (US 02.10.02).
 */
@Composable
fun MyCampsitesScreen(
    onMessagesClick: () -> Unit,
    ownerId: String,
    onCampsiteClick: (Campsite) -> Unit,
    onRegisterClick: () -> Unit = {},
    onReservationsClick: () -> Unit = {},
    onInvitesClick: () -> Unit = {},
    onSentClick: () -> Unit = {}
) {
    val repository = remember { CampsiteRepository() }
    var myCampsites by remember { mutableStateOf<List<Campsite>?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    //load every time the screen opens
    LaunchedEffect(ownerId) {
        repository.getCampsitesByOwner(ownerId, object : CampsiteRepository.ListCallback {
            override fun onLoaded(campsites: List<Campsite>) {
                myCampsites = campsites
            }

            override fun onError(error: Exception) {
                errorMessage = "Couldn't load your campsites, check your connection and try again"
            }
        })
    }

    val list = myCampsites
    val error = errorMessage

    if (error != null) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(error, color = BirchBarkColors.Cream)
        }
    } else if (list == null) {
        //still loading
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BirchBarkColors.Gold)
        }
    } else {
        MyCampsitesList(
            campsites = list,
            onCampsiteClick = onCampsiteClick,
            onRegisterClick = onRegisterClick,
            onReservationsClick = onReservationsClick,
            onInvitesClick = onInvitesClick,
            onSentClick = onSentClick,
            onMessagesClick = onMessagesClick
        )
    }
}

/**
 * Preserves the existing navigation callbacks for callers outside the Message Center.
 **/
@Composable
fun MyCampsitesList(
    campsites: List<Campsite>,
    onCampsiteClick: (Campsite) -> Unit,
    onRegisterClick: () -> Unit = {},
    onReservationsClick: () -> Unit = {},
    onInvitesClick: () -> Unit = {},
    onSentClick: () -> Unit = {}
) {
    MyCampsitesList(
        campsites = campsites,
        onCampsiteClick = onCampsiteClick,
        onRegisterClick = onRegisterClick,
        onReservationsClick = onReservationsClick,
        onInvitesClick = onInvitesClick,
        onSentClick = onSentClick,
        onMessagesClick = {}
    )
}

/**
 * Draws the owner's campsites as photo cards (the same card the entrant and
 * admin lists use), with Register at the top. If the list is empty it shows
 * a message telling the owner to register one.
 *
 * @param campsites the campsites to show.
 * @param onCampsiteClick called with the campsite the owner tapped.
 * @param onRegisterClick called when the owner taps Register a Campsite.
 * @param onReservationsClick called when the owner taps My Reservations (US 02.07.01).
 * @param onInvitesClick called when the owner taps Lottery Invites (US 02.04.08).
 * @param onMessagesClick opens the reservation Message Center (US 02.12.01).
 * @param onSentClick called when the owner taps Sent Notifications (US 02.10.02).
 */
@Composable
fun MyCampsitesList(
    onMessagesClick: () -> Unit,
    campsites: List<Campsite>,
    onCampsiteClick: (Campsite) -> Unit,
    onRegisterClick: () -> Unit = {},
    onReservationsClick: () -> Unit = {},
    onInvitesClick: () -> Unit = {},
    onSentClick: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        //title with Register on the right, like the admin screens' title rows
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScreenTitle("Your Campsites", modifier = Modifier.weight(1f))
            Button(
                onClick = onRegisterClick,
                colors = birchBarkButtonColors(),
                modifier = Modifier.testTag("registerButton")
            ) {
                Text("+ Register")
            }
        }

        //less used links; Bookings, Messages and Sent are also in the bottom bar
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            //US 02.04.08: invites from other owners to join their lottery
            TextButton(
                onClick = onInvitesClick,
                modifier = Modifier.testTag("invitesButton")
            ) {
                Text("Lottery invites", color = BirchBarkColors.Gold)
            }
            //US 02.10.02: everything the owner has sent
            TextButton(
                onClick = onSentClick,
                modifier = Modifier.testTag("sentNotificationsButton")
            ) {
                Text("Sent notifications", color = BirchBarkColors.Gold)
            }
        }

        if (campsites.isEmpty()) {
            EmptyState(
                title = "No campsites yet",
                hint = "Tap + Register to add your first campsite.",
                modifier = Modifier.fillMaxWidth().testTag("emptyMessage")
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(campsites, key = { it.id }) { campsite ->
                    CampsiteCard(
                        campsite = campsite,
                        onClick = { onCampsiteClick(campsite) },
                        modifier = Modifier.testTag("campsiteCard")
                    )
                }
            }
        }
    }
}