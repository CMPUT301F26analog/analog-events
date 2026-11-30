package com.example.birchbark

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.birchbark.ui.entrant.EditProfileForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Intent and validation tests for the entrant profile editing screen (US 01.07.03).
 *
 * Verifies that [EditProfileForm] pre-fills existing profile fields, updates first name,
 * last name, email, and phone number while preserving identity and role metadata,
 * disables inputs while saving, and enforces email validation in [UserRepository].
 */
@RunWith(AndroidJUnit4::class)
class EditProfileScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val profile = UserProfile(
        fid = "test-device-123",
        firstName = "Alex",
        lastName = "Smith",
        email = "alex@example.com",
        phoneNumber = "7801234567",
        userName = "alexsmith",
        roles = listOf("entrant")
    )

    /**
     * Renders the profile form with supplied saving state, message and save callback.
     */
    private fun showForm(
        saving: Boolean = false,
        message: String = "",
        onSave: (UserProfile) -> Unit = {}
    ) {
        composeRule.setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                EditProfileForm(
                    profile = profile,
                    saving = saving,
                    message = message,
                    onSave = onSave
                )
            }
        }
    }

    /**
     * Checks that the editable fields start with the stored profile values.
     */
    @Test
    fun fieldsShowExistingProfileInformation() {
        showForm()

        composeRule.onNodeWithTag("firstNameField")
            .assertTextContains("Alex")

        composeRule.onNodeWithTag("lastNameField")
            .assertTextContains("Smith")

        composeRule.onNodeWithTag("emailField")
            .assertTextContains("alex@example.com")

        composeRule.onNodeWithTag("phoneField")
            .assertTextContains("7801234567")
    }

    /**
     * Checks that saving the form passes the edited first name.
     */
    @Test
    fun firstNameCanBeUpdated() {
        var saved: UserProfile? = null

        showForm(onSave = { saved = it })

        composeRule.onNodeWithTag("firstNameField")
            .performTextClearance()

        composeRule.onNodeWithTag("firstNameField")
            .performTextInput("Jordan")

        composeRule.onNodeWithTag("saveProfileButton")
            .performScrollTo()
            .performClick()

        assertEquals("Jordan", saved?.firstName)
        assertEquals("Smith", saved?.lastName)
    }

    /**
     * Checks that saving the form passes the edited last name.
     */
    @Test
    fun lastNameCanBeUpdated() {
        var saved: UserProfile? = null

        showForm(onSave = { saved = it })

        composeRule.onNodeWithTag("lastNameField")
            .performTextClearance()

        composeRule.onNodeWithTag("lastNameField")
            .performTextInput("Wilson")

        composeRule.onNodeWithTag("saveProfileButton")
            .performScrollTo()
            .performClick()

        assertEquals("Wilson", saved?.lastName)
    }

    /**
     * Checks that saving the form passes the edited email address.
     */
    @Test
    fun emailCanBeUpdated() {
        var saved: UserProfile? = null

        showForm(onSave = { saved = it })

        composeRule.onNodeWithTag("emailField")
            .performTextClearance()

        composeRule.onNodeWithTag("emailField")
            .performTextInput("jordan@example.com")

        composeRule.onNodeWithTag("saveProfileButton")
            .performScrollTo()
            .performClick()

        assertEquals("jordan@example.com", saved?.email)
    }

    /**
     * Checks that saving the form passes the edited phone number.
     */
    @Test
    fun phoneNumberCanBeUpdated() {
        var saved: UserProfile? = null

        showForm(onSave = { saved = it })

        composeRule.onNodeWithTag("phoneField")
            .performTextClearance()

        composeRule.onNodeWithTag("phoneField")
            .performTextInput("5871234567")

        composeRule.onNodeWithTag("saveProfileButton")
            .performScrollTo()
            .performClick()
        // Updated from bug fix
        assertEquals("(587) 123-4567", saved?.phoneNumber)
    }

    /**
     * Checks that saving edits preserves the FID, username and roles.
     */
    @Test
    fun savingKeepsIdentityAndRoleUnchanged() {
        var saved: UserProfile? = null

        showForm(onSave = { saved = it })

        composeRule.onNodeWithTag("saveProfileButton")
            .performScrollTo()
            .performClick()

        assertEquals("test-device-123", saved?.fid)
        assertEquals("alexsmith", saved?.userName)
        assertEquals(listOf("entrant"), saved?.roles)
    }

    /**
     * Checks that the controls cannot be edited or submitted during saving.
     */
    @Test
    fun savingDisablesFieldsAndButton() {
        showForm(saving = true)

        composeRule.onNodeWithTag("firstNameField")
            .assertIsNotEnabled()

        composeRule.onNodeWithTag("emailField")
            .assertIsNotEnabled()

        composeRule.onNodeWithTag("saveProfileButton")
            .assertIsNotEnabled()
    }

    /**
     * Checks that a supplied error message appears on the form.
     */
    @Test
    fun errorMessageIsDisplayed() {
        showForm(message = "That email address doesn't look right.")

        composeRule.onNodeWithTag("profileMessage")
            .assertIsDisplayed()
    }

    /**
     * Checks that repository validation rejects an invalid email.
     */
    @Test
    fun invalidEmailIsRejectedByRepository() {
        val repository = UserRepository()

        val invalidProfile = profile.copy(
            email = "not-an-email"
        )

        assertEquals(
            "That email address doesn't look right.",
            repository.validateProfile(invalidProfile)
        )
    }

    /**
     * Checks that a valid profile passes repository validation.
     */
    @Test
    fun validProfilePassesValidation() {
        val repository = UserRepository()

        val cleaned = repository.cleanProfile(profile)
        assertNull(repository.validateProfile(cleaned))
    }
}