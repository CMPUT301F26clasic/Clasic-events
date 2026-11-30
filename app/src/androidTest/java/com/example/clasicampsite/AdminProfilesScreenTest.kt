/**
 * Purpose: Intent tests for the admin profiles screen (US 03.05.01, US 03.02.01, US 03.07.01).
 * The tests make this emulator an admin first, since only admins see the admin buttons (US 03.11.01).
 * Outstanding issues: The remove test deletes this emulator's profile, so it is made an admin again
 * after every test.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-06: "Write UI tests for joining a lottery and fix the admin
 *   profile tests" (AI_Usage.md Claude #11)
 * - Claude (Anthropic), 2026-11-26: Removing owners and admin images (AI_Usage.md Claude #18)
 * - Claude (Anthropic), 2026-11-29: Profile and admin screen redesign (AI_Usage.md Claude #30)
 */
package com.example.clasicampsite

import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clasicampsite.model.User
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests the admin profiles screen by using the app. */
@RunWith(AndroidJUnit4::class)
class AdminProfilesScreenTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /**
     * Waits up to 10 seconds for [text] to appear, because Firestore takes time.
     *
     * @param text the text to wait for
     */
    private fun waitForText(text: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * This emulator's device ID, the same one the app saves profiles under.
     *
     * @return this emulator's device ID
     */
    private fun deviceId(): String =
        Settings.Secure.getString(composeRule.activity.contentResolver, Settings.Secure.ANDROID_ID)

    /** Marks this emulator's user as an admin in Firestore, keeping its other fields. */
    private fun makeThisDeviceAdmin() = runBlocking {
        FirebaseFirestore.getInstance().collection("users").document(deviceId())
            .set(mapOf("admin" to true), SetOptions.merge()).await()
        Unit
    }

    /** The remove test deletes this emulator's profile, so make it an admin again afterwards. */
    @After
    fun backToAdmin() {
        makeThisDeviceAdmin()
    }

    /**
     * Saves a profile called [name] through the Profile screen, then goes back Home.
     *
     * @param name the name to save on the profile
     */
    private fun saveProfile(name: String) {
        composeRule.onNodeWithTag("profileButton").performClick()
        waitForText("Save changes")
        composeRule.onNodeWithTag("nameField").performTextClearance()
        composeRule.onNodeWithTag("nameField").performTextInput(name)
        composeRule.onNodeWithTag("phoneField").performTextClearance()
        composeRule.onNodeWithTag("emailField").performTextClearance()
        composeRule.onNodeWithTag("emailField").performTextInput("admin.test@ualberta.ca")
        composeRule.onNodeWithTag("saveButton").performScrollTo().performClick()
        waitForText("Profile saved")
        composeRule.onNodeWithTag("backButton").performScrollTo().performClick()
    }

    /** Waits for Home to show the admin button, then opens the admin profiles screen. */
    private fun openAdminProfiles() {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("adminProfilesButton").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("adminProfilesButton").performScrollTo().performClick()
    }

    /**
     * Waits for the profile list to load, then scrolls it to the row containing [name].
     *
     * @param name the name on the profile card
     */
    private fun scrollToProfile(name: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("profileList").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("profileList").performScrollToNode(hasText(name))
    }

    /** US 03.05.01: the admin list shows saved profiles. */
    @Test
    fun browseShowsSavedProfile() {
        makeThisDeviceAdmin()
        saveProfile("Admin Test User")
        openAdminProfiles()
        scrollToProfile("Admin Test User")
        /** The list holds every profile, so scroll to this device's one first */
        composeRule.onNodeWithTag("profileList").performScrollToNode(hasText("Device ID: ${deviceId()}"))
        composeRule.onNodeWithText("Device ID: ${deviceId()}").assertIsDisplayed()
    }

    /** US 03.02.01: removing asks first, then takes the profile off the list. */
    @Test
    fun removeAsksFirstThenRemovesProfile() {
        makeThisDeviceAdmin()
        saveProfile("Remove Me")
        openAdminProfiles()
        scrollToProfile("Remove Me")
        composeRule.onNodeWithTag("profileList").performScrollToNode(hasTestTag("removeButton_${deviceId()}"))
        composeRule.onNodeWithTag("removeButton_${deviceId()}").performClick()
        composeRule.onNodeWithText("Remove profile?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemoveButton").performClick()
        waitForText("Profile removed")
        composeRule.onNodeWithText("Remove Me").assertDoesNotExist()
    }

    /** US 03.07.01: removing a campsite owner also removes their campsites. */
    @Test
    fun removeOwnerAlsoRemovesTheirCampsites() {
        makeThisDeviceAdmin()
        val database = FirebaseFirestore.getInstance()
        runBlocking {
            database.collection("users").document("admin_test_owner").set(
                User(id = "admin_test_owner", name = "Owner To Remove", email = "owner.test@ualberta.ca")
            ).await()
            database.collection("campsites").document("admin_test_owner_campsite").set(
                mapOf(
                    "name" to "Owner Test Campsite",
                    "ownerId" to "admin_test_owner",
                    "availableFrom" to "2027-05-01",
                    "availableTo" to "2027-09-30",
                )
            ).await()
        }
        /** Leave Home and come back so it checks admin again */
        composeRule.onNodeWithTag("profileButton").performClick()
        composeRule.onNodeWithTag("backButton").performClick()
        openAdminProfiles()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("profileList").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("profileList").performScrollToNode(hasTestTag("removeButton_admin_test_owner"))
        composeRule.onNodeWithTag("removeButton_admin_test_owner").performClick()
        composeRule.onNodeWithText(
            "This deletes this user's profile and the 1 campsite(s) they own. It can't be undone."
        ).assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemoveButton").performClick()
        waitForText("Profile removed")

        val campsite = runBlocking {
            database.collection("campsites").document("admin_test_owner_campsite").get().await()
        }
        assertFalse(campsite.exists())
    }
}