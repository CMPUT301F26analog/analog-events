package com.example.birchbark.ui.entrant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.EntrantFilters
import com.example.birchbark.ui.theme.BirchBarkColors
import com.example.birchbark.ui.theme.ScreenTitle
import com.example.birchbark.ui.theme.birchBarkButtonColors
import com.example.birchbark.ui.theme.birchBarkFieldColors
import com.example.birchbark.util.Time
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Renders the filter form for the browse screen (US 01.01.02).
 *
 * Location is free text, dates come from a range picker, and occupancy and
 *  rating are checked as the user types. Apply is disabled while a number is invalid.
 *
 * @param currentFilters The filters currently applied, used to fill the fields.
 * @param onApply Called with the new filters when the user taps Apply or Clear filters.
 * @param onCancel Called to leave the screen without changing the filters.
 * @param modifier Modifier from the parent layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterScreen(
    currentFilters: EntrantFilters,
    onApply: (EntrantFilters) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var location by remember { mutableStateOf(currentFilters.location) }
    var startDate by remember { mutableStateOf(currentFilters.startDate) }
    var endDate by remember { mutableStateOf(currentFilters.endDate) }
    var occupancy by remember { mutableStateOf(currentFilters.minOccupancy?.toString() ?: "") }
    var rating by remember { mutableStateOf(currentFilters.minRating?.toString() ?: "") }
    val fieldColors = birchBarkFieldColors()
    var showPicker by remember { mutableStateOf(false) }
    // Parse once; the same values are used for the error checks and for Apply. See [3] in LLM.md, used for helper code
    val occupancyValue = occupancy.trim().toIntOrNull()
    val ratingValue = rating.trim().replace(',', '.').toDoubleOrNull()
    val occupancyError = occupancy.isNotBlank() && (occupancyValue == null || occupancyValue < 1)
    val ratingError = rating.isNotBlank() && (ratingValue == null || ratingValue !in 1.0..5.0)
    var activeLotteryOnly by remember { mutableStateOf(currentFilters.activeLotteryOnly) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BirchBarkColors.DarkGreen)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ScreenTitle("Filters")
            TextButton(onClick = onCancel) {
                Text("Cancel", color = BirchBarkColors.Gold)
            }
        }

        // Dark rounded filter panel matching the mockup
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(BirchBarkColors.TealCard)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Location section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Location",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BirchBarkColors.Cream
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location") },
                    placeholder = { Text("Any park or region") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Date section (two side-by-side Start / End boxes like the mockup)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Date",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BirchBarkColors.Cream
                )
                val startText = startDate?.let { Time.format(it) }
                val endText = endDate?.let { Time.format(it) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BirchBarkColors.Gold.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = startText ?: "Choose dates",
                            color = if (startText != null) BirchBarkColors.Cream else BirchBarkColors.MutedText
                        )
                    }
                    OutlinedButton(
                        onClick = { showPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BirchBarkColors.Gold.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = endText ?: "End date",
                            color = if (endText != null) BirchBarkColors.Cream else BirchBarkColors.MutedText
                        )
                    }
                }
            }

            // Guests / Person section
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Occupancy",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BirchBarkColors.Cream
                )
                // See [5] in LLM.md, used for helper code for error-catching
                OutlinedTextField(
                    value = occupancy,
                    onValueChange = { occupancy = it },
                    label = { Text("Guests") },
                    placeholder = { Text("Minimum guests") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    isError = occupancyError,
                    supportingText = { if (occupancyError) Text("Enter a whole number, 1 or more") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Rating section with quick-select star pills + numeric input
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Rating",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = BirchBarkColors.Cream
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (star in 1..5) {
                        val isSelected = ratingValue == star.toDouble()
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) BirchBarkColors.Gold else BirchBarkColors.DarkGreen
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) BirchBarkColors.Gold else BirchBarkColors.MutedText.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    rating = if (isSelected) "" else star.toString()
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(
                                text = "★ $star",
                                color = if (isSelected) BirchBarkColors.DarkGreen else BirchBarkColors.Cream,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            // Active lottery toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BirchBarkColors.DarkGreen)
                    .clickable { activeLotteryOnly = !activeLotteryOnly }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active lottery only",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = BirchBarkColors.Cream
                    )
                    Text(
                        text = "Only show campsites currently open to join",
                        style = MaterialTheme.typography.bodySmall,
                        color = BirchBarkColors.MutedText
                    )
                }
                androidx.compose.material3.Switch(
                    checked = activeLotteryOnly,
                    onCheckedChange = { activeLotteryOnly = it },
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = BirchBarkColors.DarkGreen,
                        checkedTrackColor = BirchBarkColors.Gold,
                        uncheckedThumbColor = BirchBarkColors.Cream,
                        uncheckedTrackColor = BirchBarkColors.TealCard
                    )
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    onApply(
                        EntrantFilters(
                            location = location,
                            startDate = startDate,
                            endDate = endDate,
                            minOccupancy = occupancyValue,
                            minRating = ratingValue,
                            activeLotteryOnly = activeLotteryOnly
                        )
                    )
                },
                colors = birchBarkButtonColors(),
                shape = RoundedCornerShape(50),
                enabled = !occupancyError && !ratingError,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onApply(EntrantFilters()) },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, BirchBarkColors.Gold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Clear filters", color = BirchBarkColors.Gold)
            }
        }
    }
    // See [4] in LLM.md, used for helper code --> Matches from the above code
    if (showPicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = startDate?.let { dateToUtcMillis(it) },
            initialSelectedEndDateMillis = endDate?.let { dateToUtcMillis(it) }
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startDate = pickerState.selectedStartDateMillis?.let { utcMillisToDate(it) }
                    endDate = pickerState.selectedEndDateMillis?.let { utcMillisToDate(it) }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(state = pickerState)
        }
    }
}

// See [6] in LLM.md, used to help sort out date-time issues with helper code
private fun utcMillisToDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
private fun dateToUtcMillis(date: LocalDate): Long =
    date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()