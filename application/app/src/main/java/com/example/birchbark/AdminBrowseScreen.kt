
package com.example.birchbark

import com.example.birchbark.ui.theme.GlyphIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.birchbark.ui.theme.BirchBarkTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.birchbark.ui.theme.UserHeader

/**
 * Represents the sections that can be opened from the admin navigation bar.
 */
private enum class AdminSection {
    /** The campsite browsing section. */
    CAMPSITES,
    /** The profile browsing section. */
    PROFILES,
    /** The uploaded image browsing section. */
    IMAGES,
    /** The notification log section. */
    LOGS
}

/**
 * Hosts the admin browsing screen with a header and bottom navigation tabs
 * (US 03.04.01, US 03.05.01, US 03.06.01, US 03.08.01, US 03.12.01).
 *
 * @param adminName Name displayed in the header; defaults to the signed-in user's name.
 * @param imageBytes the profile image for header shared across roles for a user.
 * @param onProfileClick opens the signed-in user's profile from the welcome header.
 */
@Composable
fun AdminBrowseScreen(adminName: String = currentAdminName(), imageBytes: ByteArray? = null,
                      onProfileClick: (() -> Unit)? = null) {
    // Saves the selected tab when the screen is recreated, such as after rotation.
    var selectedSection by rememberSaveable { mutableStateOf(AdminSection.CAMPSITES) }

    // Scaffold provides the main screen layout and a place for the bottom navigation bar.
    Scaffold(
        bottomBar = {
            // Shows the tabs the admin can use to switch between sections.
            NavigationBar(containerColor = DarkGreen) {
                NavigationBarItem(
                    // Gives this tab a tag that can be used by UI tests.
                    modifier = Modifier.testTag("admin-campsites-tab"),
                    selected = selectedSection == AdminSection.CAMPSITES,
                    // Changes the selected section to Campsites when this tab is tapped.
                    onClick = { selectedSection = AdminSection.CAMPSITES },
                    // Shows the icon for the Campsites tab.
                    icon = {
                        GlyphIcon(
                            "⌂",
                            color = if (selectedSection == AdminSection.CAMPSITES) {
                                DarkGreen
                            } else {
                                MutedText
                            }
                        )
                    },
                    label = { Text("Campsites") },
                    // Uses the same selected and unselected colors as the other tabs.
                    colors = navigationItemColors()
                )

                NavigationBarItem(
                    // Gives this tab a tag that can be used by UI tests.
                    modifier = Modifier.testTag("admin-profiles-tab"),
                    selected = selectedSection == AdminSection.PROFILES,
                    // Changes the selected section to Profiles when this tab is tapped.
                    onClick = { selectedSection = AdminSection.PROFILES },
                    // Shows the icon for the Profiles tab.
                    icon = {
                        GlyphIcon(
                            "○",
                            color = if (selectedSection == AdminSection.PROFILES) {
                                DarkGreen
                            } else {
                                MutedText
                            }
                        )
                    },
                    label = { Text("Profiles") },
                    colors = navigationItemColors()
                )
                NavigationBarItem(
                    modifier = Modifier.testTag("admin-images-tab"),
                    selected = selectedSection == AdminSection.IMAGES,
                    onClick = { selectedSection = AdminSection.IMAGES },
                    icon = {
                        GlyphIcon(
                            "▧",
                            color = if (selectedSection == AdminSection.IMAGES) DarkGreen else MutedText
                        )
                    },
                    label = { Text("Images") },
                    colors = navigationItemColors()
                )

                NavigationBarItem(
                    // Gives this tab a tag that can be used by UI tests.
                    modifier = Modifier.testTag("admin-logs-tab"),
                    selected = selectedSection == AdminSection.LOGS,
                    // Changes the selected section to Logs when this tab is tapped.
                    onClick = { selectedSection = AdminSection.LOGS },
                    // Shows the icon for the Logs tab.
                    icon = {
                        GlyphIcon(
                            "▤",
                            color = if (selectedSection == AdminSection.LOGS) {
                                DarkGreen
                            } else {
                                MutedText
                            }
                        )
                    },
                    label = { Text("Logs") },
                    colors = navigationItemColors()
                )
            }
        }
    ) { padding ->
        // Applies the padding provided by Scaffold so content does not overlap the navigation bar.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkGreen)
                .padding(padding)
        ) {
            // Displays the admin's initials and name at the top of the screen and profile picture
            UserHeader(name = adminName, imageBytes = imageBytes, onProfileClick = onProfileClick)

            // Uses the remaining screen space to show the currently selected section.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Opens the screen that matches the selected navigation tab.
                when (selectedSection) {
                    AdminSection.CAMPSITES -> AdminCampsitesScreen()
                    AdminSection.PROFILES -> AdminProfilesScreen()
                    AdminSection.IMAGES -> AdminUploadedImagesScreen()
                    AdminSection.LOGS -> com.example.birchbark.ui.messaging.AdminLogsRoute()
                }
            }
        }
    }
}

/**
 * Returns the color configuration shared by the admin navigation items.
 *
 * @return Colors for selected and unselected navigation items.
 */
@Composable
private fun navigationItemColors() =
    NavigationBarItemDefaults.colors(
        // Sets the color of the selected tab's icon.
        selectedIconColor = DarkGreen,
        // Sets the color of the selected tab's label.
        selectedTextColor = Gold,
        // Sets the background color behind the selected tab.
        indicatorColor = Gold,
        // Sets the icon color for tabs that are not selected.
        unselectedIconColor = MutedText,
        // Sets the label color for tabs that are not selected.
        unselectedTextColor = MutedText
    )

/**
 * Shows the admin's initials, welcome message, and name.
 *
 * @param name Admin name displayed in the header.
 */
@Composable
private fun AdminUserHeader(name: String) {
    // Takes the first letter of up to two words in the name to make the initials.
    val initials = name
        .split(" ")
        .mapNotNull { it.firstOrNull() }
        .take(2)
        .joinToString("")
        .uppercase()

    // Places the initials circle beside the welcome text and name.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Shows the admin's initials inside a circular background.
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(Color(0xFF526B64), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(initials, color = Cream)
        }

        // Adds space between the initials circle and the text.
        Spacer(modifier = Modifier.width(10.dp))

        // Shows the welcome message and admin name in a column.
        Column {
            Text("Welcome", color = MutedText)
            Text(name, color = Cream)
        }
    }
}

/**
 * Shows a temporary message for an admin section that is not implemented yet.
 *
 * @param sectionName Section name displayed in the placeholder message.
 */
@Composable
private fun PlaceholderScreen(sectionName: String) {
    // Centers the temporary message in the available screen area.
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("$sectionName screen goes here", color = Cream)
    }
}

/**
 * Gets a display name for the currently signed-in Firebase Authentication user.
 * Falls back to the email username, then to "Admin", when a name is unavailable.
 *
 * @return The best available name for the signed-in admin.
 */
private fun currentAdminName(): String {
    // Firebase auth may be unavailable in some preview or test situations.
    val user = try {
        Firebase.auth.currentUser
    } catch (_: IllegalStateException) {
        null
    }

    // Picks the first available non-blank name, email username, or default name.
    return user?.displayName?.takeIf { it.isNotBlank() }
        ?: user?.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Admin"
}

/** Dark green background and selected-icon color used by the admin browse screen. */
private val DarkGreen = Color(0xFF1B3232)
/** Gold accent color used for selected navigation labels and indicators. */
private val Gold = Color(0xFFD6A266)
/** Light text color used for the admin's name and initials. */
private val Cream = Color(0xFFF5EADD)
/** Muted text color used for supporting text and unselected navigation items. */
private val MutedText = Color(0xFFB8C3BE)

/**
 * Creates a sample admin browsing screen for Android Studio's preview.
 */
@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AdminBrowseScreenPreview() {
    BirchBarkTheme {
        // Uses a sample name so the preview can show the header without Firebase sign-in.
        AdminBrowseScreen(adminName = "Sara Safari")
    }
}