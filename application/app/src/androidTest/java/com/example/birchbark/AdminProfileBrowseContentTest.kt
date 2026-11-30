package com.example.birchbark

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.birchbark.ui.theme.BirchBarkTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for the content displayed while an admin browses profiles.
 *
 * Covers US 03.05.01: an admin can browse profiles.
 *
 * LLM assistance: see doc/LLM.md, Prompt #176–#177, #183–#185
 */
@RunWith(AndroidJUnit4::class)
class AdminProfileBrowseContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val profile = ProfilePreview(
        userId = "profile-1",
        authUid = "auth-1",
        name = "Anahita Houshyar",
        email = "anahita@example.com",
        phone = "780-555-0100",
        role = "admin",
        campsite = "",
        area = ""
    )

    /**
     * Checks that the profile card displays the profile's name.
     */
    @Test
    fun browse_displaysProfileName() {
        composeRule.setContent {
            BirchBarkTheme {
                Column {
                    AdminProfileBrowseContent(
                        profiles = listOf(profile),
                        onProfileSelected = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Anahita Houshyar").assertIsDisplayed()
    }

    /**
     * Checks that tapping the profile details button selects that profile.
     */
    @Test
    fun browse_tappingDetailsSelectsProfile() {
        var selectedProfile: ProfilePreview? = null

        composeRule.setContent {
            BirchBarkTheme {
                Column {
                    AdminProfileBrowseContent(
                        profiles = listOf(profile),
                        onProfileSelected = { selectedProfile = it }
                    )
                }
            }
        }

        composeRule
            .onNodeWithTag("admin-profile-details-${profile.userId}")
            .performClick()

        composeRule.runOnIdle {
            assertEquals(profile, selectedProfile)
        }
    }
}