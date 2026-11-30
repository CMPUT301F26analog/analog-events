package com.example.birchbark.ui.notifications


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * US 01.10.01: Displays a switch for opting in or out of notifications.
 * The parent owns the preference state and handles saving it.
 *
 * @param enabled the current notification preference.
 * @param onEnabledChange called when the user changes the switch.
 * @param interactive false while the preference is loading or saving.
 * @param label the setting displayed beside the switch.
 */
@Composable
fun NotificationSettingsSection(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    interactive: Boolean = true,
    label: String = "Enable in-app notifications"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label)

        Switch(
            checked = enabled,
            onCheckedChange = onEnabledChange,
            enabled = interactive
        )
    }
}

/**
 * Previews the preference switch using local Compose state.
 */
@Preview(showBackground = true)
@Composable
private fun NotificationSettingsPreview() {
    var enabled by remember { mutableStateOf(true) }

    NotificationSettingsSection(
        enabled = enabled,
        onEnabledChange = { enabled = it }
    )
}
