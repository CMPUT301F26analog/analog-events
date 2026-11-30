package com.example.birchbark.ui.theme

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

// See #113 in LLM.md

/**
 * A date text field with a calendar button that opens a pop-up date picker,
 * the same pop-up the entrant filter screen uses. Picking a day fills the
 * field as text like "2026-11-20", so the screens that read the field don't
 * change. The field can still be typed in too.
 *
 * @param value the field's text, like "2026-11-20", or "" when empty.
 * @param onValueChange called with the new text, typed or picked.
 * @param label the field's label, like "Booking start".
 * @param modifier modifier from the parent layout (tests add a testTag here).
 * @param pickerTag test tag for the calendar button.
 * @param enabled false to lock the field and its calendar button.
 * @param colors the field's colours, so it matches the fields around it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    pickerTag: String = "datePickerButton",
    enabled: Boolean = true,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors()
) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text("YYYY-MM-DD") },
        singleLine = true,
        enabled = enabled,
        colors = colors,
        trailingIcon = {
            TextButton(onClick = { showPicker = true }, enabled = enabled, modifier = Modifier.testTag(pickerTag)) {
                Text("📅")
            }
        },
        modifier = modifier
    )

    if (showPicker) {
        //start on the day already in the field, if there is one
        val state = rememberDatePickerState(initialSelectedDateMillis = PickerDates.toPickerMillis(value))
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onValueChange(PickerDates.fromPickerMillis(it)) }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

/**
 * Converts between the text in a date field and the date picker's value. The
 * picker works in UTC midnight milliseconds, so the conversion uses UTC to
 * keep the same calendar day. Pure logic, so it can be unit tested.
 */
object PickerDates {

    /**
     * @param text a day like "2026-11-20".
     * @return the picker's value for that day, or null if the text isn't a date.
     */
    fun toPickerMillis(text: String): Long? {
        return try {
            LocalDate.parse(text.trim()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        } catch (e: DateTimeParseException) {
            null
        }
    }

    /**
     * @param millis the picker's value.
     * @return the picked day as text like "2026-11-20".
     */
    fun fromPickerMillis(millis: Long): String {
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
    }
}
