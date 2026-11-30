package com.example.birchbark

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.birchbark.model.Campsite
import com.example.birchbark.ui.theme.BirchBarkTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for confirming or canceling campsite deletion.
 *
 * Covers US 03.01.01: an admin can remove registered campsites.
 *
 * LLM assistance: see doc/LLM.md, Prompt #173–#174, #178–#182
 */
@RunWith(AndroidJUnit4::class)
class AdminCampsiteDeletionConfirmationTest {

    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Checks that deletion requires confirmation and Cancel keeps the campsite details open.
     */
    @Test
    fun cancelingDeletionKeepsCampsiteDetailsOpen() {
        var deletionReported = false

        val campsite = Campsite(
            id = "campsite-1",
            ownerId = "owner-1",
            name = "Whistlers Campground",
            location = "Jasper",
            maxOccupancy = 4
        )

        composeRule.setContent {
            BirchBarkTheme {
                AdminScannedCampsiteDetails(
                    campsite = campsite,
                    onClose = {},
                    onDeleted = { deletionReported = true }
                )
            }
        }

        composeRule.onNodeWithTag("adminQrDeleteButton").performClick()
        composeRule.onNodeWithText("Delete campsite?").assertIsDisplayed()

        composeRule.onNodeWithText("Cancel").performClick()

        composeRule.onNodeWithText("Whistlers Campground").assertIsDisplayed()
        composeRule.runOnIdle {
            assertFalse(deletionReported)
        }
    }
}