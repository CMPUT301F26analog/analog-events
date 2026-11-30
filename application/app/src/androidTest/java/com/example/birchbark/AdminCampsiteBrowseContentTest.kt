package com.example.birchbark

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for the content displayed while an admin browses campsites.
 *
 * Covers US 03.04.01: an admin can browse campsites.
 *
 * LLM assistance: see doc/LLM.md, Prompt #172.
 */
@RunWith(AndroidJUnit4::class)
class AdminCampsiteBrowseContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val campsite = CampsitePreview(
        campsiteId = "campsite-1",
        name = "Whistlers Campground",
        location = "Jasper",
        rating = 4.5,
        ownerId = "owner-1",
        currentCapacity = 4
    )

    /**
     * Checks that the browse content displays a campsite's name and location.
     */
    @Test
    fun browse_displaysCampsiteNameAndLocation() {
        composeRule.setContent {
            Column {
                AdminCampsiteBrowseContent(
                    campsites = listOf(campsite),
                    onCampsiteSelected = {}
                )
            }
        }

        composeRule.onNodeWithText("Whistlers Campground").assertIsDisplayed()
        composeRule.onNodeWithText("Jasper").assertIsDisplayed()
    }

    /**
     * Checks that tapping a campsite's details button selects that campsite.
     */
    @Test
    fun browse_tappingDetailsSelectsCampsite() {
        var selectedCampsite: CampsitePreview? = null

        composeRule.setContent {
            Column {
                AdminCampsiteBrowseContent(
                    campsites = listOf(campsite),
                    onCampsiteSelected = { selectedCampsite = it }
                )
            }
        }

        composeRule
            .onNodeWithTag("campsite-details-${campsite.name}")
            .performClick()

        composeRule.waitForIdle()
        composeRule.runOnIdle {
            assertEquals(campsite, selectedCampsite)
        }
    }
}