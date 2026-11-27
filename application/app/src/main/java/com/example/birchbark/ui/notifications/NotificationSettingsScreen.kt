
package com.example.birchbark.ui.notifications

import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.birchbark.model.NotificationRepository
/**
 * Notification Settings Screen — Issue #23 (US 01.10.01).
 *
 * Allows authenticated users to enable or disable notifications.
 * Loads saved preferences from Firebase Firestore and saves changes
 * through NotificationRepository.
 *
 * Handles loading, saving, and error states, and restores the
 * previous preference if saving fails.
 */
@Composable
fun NotificationSettingsScreen(fid: String) {
    val repository = remember { NotificationRepository() }

    var notificationsEnabled by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(true) }
    var loaded by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    LaunchedEffect(saving){
        if(saving){
            delay(3000)
            if(saving){
                message = "Still syncing. Check your internet connection."
            }
        }
    }
        LaunchedEffect(fid) {
            loading = true
            loaded = false

            if (fid.isBlank()) {
                loading = false
                message = "Unable to identify user."
            } else {
                repository.isEnabled(
                    fid = fid,
                    onResult = { savedValue ->
                        notificationsEnabled = savedValue
                        loading = false
                        loaded = true
                    },
                    onFailure = { error ->
                        loading = false
                        message = "Loading failed: ${error.message}"
                    }
                )
            }
        }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Notification Settings")

        if (loading) {
            Text("Loading preferences...")
        }

        NotificationSettingsSection(
            enabled = notificationsEnabled,
            interactive = loaded && !saving,
            onEnabledChange = { newValue ->
                if (fid.isNotBlank() && loaded && !saving) {
                    val oldValue = notificationsEnabled

                    notificationsEnabled = newValue
                    saving = true
                    message = "Saving..."

                    repository.setEnabled(
                        fid = fid,
                        enabled = newValue,
                        onSuccess = {
                            saving = false
                            message = "Preference saved!"
                        },
                        onFailure = { error ->
                            notificationsEnabled = oldValue
                            saving = false
                            message = "Save failed: ${error.message}"
                        }
                    )
                }
            }
        )

        Text(message)
    }
}
