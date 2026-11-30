package com.example.birchbark

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for choosing among the roles assigned to a profile.
 *
 * These tests render RoleSelectionScreen directly with sample role data, so they
 * do not launch MainActivity or connect to Firebase.
 */
@RunWith(AndroidJUnit4::class)
class RoleSelectionScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Checks that an admin profile with entrant, owner, and admin roles
     * is offered all three choices.
     */
    @Test
    fun roleSelection_showsAdminOwnerAndEntrantChoices() {
        composeRule.setContent {
            RoleSelectionScreen(
                roles = listOf("entrant", "owner", "admin"),
                onSelect = {}
            )
        }

        composeRule.onNodeWithText("Choose your role").assertIsDisplayed()
        composeRule.onNodeWithText("Entrant").assertIsDisplayed()
        composeRule.onNodeWithText("Owner").assertIsDisplayed()
        composeRule.onNodeWithText("Admin").assertIsDisplayed()
    }

    /**
     * Checks that choosing Owner calls the selection callback with "owner".
     */
    @Test
    fun roleSelection_tappingOwnerReturnsOwnerRole() {
        var selectedRole: String? = null

        composeRule.setContent {
            RoleSelectionScreen(
                roles = listOf("entrant", "owner", "admin"),
                onSelect = { selectedRole = it }
            )
        }

        composeRule.onNodeWithText("Owner").performClick()

        composeRule.runOnIdle {
            assertEquals("owner", selectedRole)
        }
    }

    /**
     * Checks that choosing Entrant calls the selection callback with "entrant".
     */
    @Test
    fun roleSelection_tappingEntrantReturnsEntrantRole() {
        var selectedRole: String? = null

        composeRule.setContent {
            RoleSelectionScreen(
                roles = listOf("entrant", "owner", "admin"),
                onSelect = { selectedRole = it }
            )
        }

        composeRule.onNodeWithText("Entrant").performClick()

        composeRule.runOnIdle {
            assertEquals("entrant", selectedRole)
        }
    }

    /**
     * Checks that choosing Admin calls the selection callback with "admin".
     */
    @Test
    fun roleSelection_tappingAdminReturnsAdminRole() {
        var selectedRole: String? = null

        composeRule.setContent {
            RoleSelectionScreen(
                roles = listOf("entrant", "owner", "admin"),
                onSelect = { selectedRole = it }
            )
        }

        composeRule.onNodeWithText("Admin").performClick()

        composeRule.runOnIdle {
            assertEquals("admin", selectedRole)
        }
    }
}