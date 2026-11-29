package com.example.birchbark.ui.entrant

// Importing required libraries
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.birchbark.model.Campsite
import com.example.birchbark.ui.theme.CampsiteCard


/**
 * Displays a summary card for a specific campsite, including its photo, name,
 * location, rating, and max occupancy.
 *
 * US 01.01.04 See campsite summary information including name, location, maximum
 * occupancy, and rating.
 *
 * @param campsite The campsite data model containing details to display.
 * @param onClick Callback triggered when the card is clicked.
 * @param modifier The modifier to be applied to the layout.
 */
@Composable
fun CampsiteSummary(
    campsite: Campsite,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CampsiteCard(
        campsite = campsite,
        onClick = onClick,
        modifier = modifier
    )
}