package com.example.birchbark

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.birchbark.ui.theme.BirchBarkTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for confirming or canceling profile deletion.
 *
 * Covers US 03.02.01: an admin can remove profiles.
 *
 * LLM assistance: see doc/LLM.md, Prompt #175.
 */
@RunWith(AndroidJUnit4::class)
class AdminProfileDeletionConfirmationTest {

    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Checks the dialog identifies the profile before asking for confirmation.
     */
    @Test
    fun dialog_displaysProfileNameAndConfirmation() {
        composeRule.setContent {
            BirchBarkTheme {
                AdminProfileDeleteConfirmationDialog(
                    profileName = "Anahita Houshyar",
                    onDelete = {},
                    onCancel = {}
                )
            }
        }

        composeRule.onNodeWithText("Delete profile?").assertIsDisplayed()
        composeRule
            .onNodeWithText("Delete Anahita Houshyar from the profiles?")
            .assertIsDisplayed()
    }

    /**
     * Checks Cancel calls its callback without requesting deletion.
     */
    @Test
    fun cancel_doesNotRequestDeletion() {
        var deleteRequested = false
        var cancelRequested = false

        composeRule.setContent {
            BirchBarkTheme {
                AdminProfileDeleteConfirmationDialog(
                    profileName = "Anahita Houshyar",
                    onDelete = { deleteRequested = true },
                    onCancel = { cancelRequested = true }
                )
            }
        }

        composeRule.onNodeWithTag("admin-profile-delete-cancel").performClick()

        composeRule.runOnIdle {
            assertTrue(cancelRequested)
            assertFalse(deleteRequested)
        }
    }
}