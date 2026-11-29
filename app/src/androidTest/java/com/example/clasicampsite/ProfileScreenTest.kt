/**
 * Purpose: Intent tests for the Profile and Policy screens (US 01.07.03, US 01.08.01,
 * US 01.08.02, US 01.09.01, US 01.10.01, US 01.11.01).
 * Outstanding issues: Uses the real Firestore database, so it needs internet. The delete test
 * deletes the emulator's saved profile. Picking a photo opens Android's own
 * picker, which these tests can't control, so that is tested by hand.
 */
package com.example.clasicampsite

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.clasicampsite.data.DatabaseController
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals

/** Tests the Profile screen by using the app. */
@RunWith(AndroidJUnit4::class)
class ProfileScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** Waits up to 10 seconds for [text] to appear, because Firestore takes a moment. */
    private fun waitForText(text: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Opens Profile from the Home screen and waits for it to load. */
    private fun openProfile() {
        composeRule.onNodeWithTag("profileButton").performClick()
        waitForText("Save changes")
    }

    /** Replaces the text in the field with [tag]. */
    private fun type(tag: String, text: String) {
        composeRule.onNodeWithTag(tag).performTextClearance()
        composeRule.onNodeWithTag(tag).performTextInput(text)
    }

    /** US 01.07.03, US 01.10.01: saving valid details. */
    @Test
    fun savingValidDetailsShowsProfileSaved() {
        openProfile()
        type("nameField", "Jordan Lee")
        type("emailField", "jordan.lee@ualberta.ca")
        type("phoneField", "780-555-0123")
        composeRule.onNodeWithTag("notificationsSwitch").performScrollTo().performClick()
        composeRule.onNodeWithTag("saveButton").performScrollTo().performClick()
        waitForText("Profile saved")
    }

    /** US 01.07.03: an invalid email is not saved. */
    @Test
    fun invalidEmailShowsError() {
        openProfile()
        type("nameField", "Jordan Lee")
        type("emailField", "jordan")
        composeRule.onNodeWithTag("saveButton").performScrollTo().performClick()
        composeRule.onNodeWithText("Enter a valid email", substring = true).assertIsDisplayed()
    }

    /** US 01.07.03: a phone number without 10 digits is not saved. */
    @Test
    fun shortPhoneShowsError() {
        openProfile()
        type("nameField", "Jordan Lee")
        type("emailField", "jordan.lee@ualberta.ca")
        type("phoneField", "555-0123")
        composeRule.onNodeWithTag("saveButton").performScrollTo().performClick()
        composeRule.onNodeWithText("Phone number must have 10 digits").assertIsDisplayed()
    }

    /** US 01.09.01: the profile is saved under this device's ID, so no username or password is needed. */
    @Test
    fun profileIsSavedUnderDeviceId() {
        openProfile()
        type("nameField", "Device Test")
        type("emailField", "device.test@ualberta.ca")
        type("phoneField", "")
        composeRule.onNodeWithTag("saveButton").performScrollTo().performClick()
        waitForText("Profile saved")
        val user = runBlocking { DatabaseController().getUser(AdminAccess.deviceId(composeRule.activity)) }
        assertEquals("Device Test", user.name)
    }

    /** US 01.08.02: the screen offers a way to add or change a profile picture. */
    @Test
    fun showsPictureButton() {
        openProfile()
        composeRule.onNodeWithTag("pickImageButton").assertIsDisplayed()
    }

    /** US 01.11.01: the policy button opens the policy. */
    @Test
    fun policyButtonOpensPolicy() {
        openProfile()
        composeRule.onNodeWithTag("policyButton").performScrollTo().performClick()
        composeRule.onNodeWithTag("policyTitle").assertIsDisplayed()
    }

    /** US 01.08.01: delete asks first, then goes back to Home. */
    @Test
    fun deleteAsksFirstThenGoesHome() {
        openProfile()
        composeRule.onNodeWithTag("deleteButton").performScrollTo().performClick()
        composeRule.onNodeWithText("Delete profile?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmDeleteButton").performClick()
        waitForText("clasiCampsite Home")
    }
}