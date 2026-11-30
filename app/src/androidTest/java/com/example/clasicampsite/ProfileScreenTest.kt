/**
 * Purpose: Intent tests for the Profile and Policy screens (US 01.07.03, US 01.08.01,
 * US 01.08.02, US 01.09.01, US 01.10.01, US 01.11.01).
 * Outstanding issues: Uses the real Firestore database, so it needs internet. The delete test
 * deletes the emulator's saved profile, so its admin setting is remembered and put back after every
 * test. Picking a photo opens Android's own
 * picker, which these tests can't control, so that is tested by hand.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: Profile and admin screen redesign (AI_Usage.md Claude #30)
 */
package com.example.clasicampsite

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clasicampsite.data.DatabaseController
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests the Profile screen by using the app. */
@RunWith(AndroidJUnit4::class)
class ProfileScreenTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** Whether this emulator was an admin before the test, so it can be put back afterwards. */
    private var wasAdmin = false

    /** Remembers this emulator's admin setting, since the delete test removes the whole profile. */
    @Before
    fun rememberAdmin() {
        wasAdmin = try {
            runBlocking { DatabaseController().getUser(AdminAccess.deviceId(composeRule.activity)).admin }
        } catch (e: Exception) {
            false
        }
    }

    /** Puts this emulator's admin setting back to what it was. */
    @After
    fun restoreAdmin() = runBlocking {
        FirebaseFirestore.getInstance().collection("users").document(AdminAccess.deviceId(composeRule.activity))
            .set(mapOf("admin" to wasAdmin), SetOptions.merge()).await()
        Unit
    }

    /**
     * Waits up to 10 seconds for [text] to appear, because Firestore takes a moment.
     *
     * @param text the text to wait for
     */
    private fun waitForText(text: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * Scrolls to the button with [tag] and taps it. The raised scan button in the bottom bar
     * covers the bottom of the screen, so a normal tap there would open the QR scanner instead.
     *
     * @param tag test tag of the button
     */
    private fun tapNearBottom(tag: String) {
        composeRule.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    }

    /** Opens Profile from the Home screen and waits for it to load. */
    private fun openProfile() {
        composeRule.onNodeWithTag("profileButton").performClick()
        waitForText("Save changes")
    }

    /**
     * Replaces the text in the field with [tag].
     *
     * @param tag test tag of the text field
     * @param text what to type
     */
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
        composeRule.onNodeWithText("Enter a valid email", substring = true).performScrollTo().assertIsDisplayed()
    }

    /** US 01.07.03: a phone number without 10 digits is not saved. */
    @Test
    fun shortPhoneShowsError() {
        openProfile()
        type("nameField", "Jordan Lee")
        type("emailField", "jordan.lee@ualberta.ca")
        type("phoneField", "555-0123")
        composeRule.onNodeWithTag("saveButton").performScrollTo().performClick()
        composeRule.onNodeWithText("Phone number must have 10 digits").performScrollTo().assertIsDisplayed()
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
        tapNearBottom("policyButton")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("policyTitle").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("policyTitle").assertIsDisplayed()
    }

    /** US 01.08.01: delete asks first, then goes back to Home. */
    @Test
    fun deleteAsksFirstThenGoesHome() {
        openProfile()
        tapNearBottom("deleteButton")
        waitForText("Delete profile?")
        composeRule.onNodeWithText("Delete profile?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmDeleteButton").performClick()
        waitForText("Campsite escape")
    }
}