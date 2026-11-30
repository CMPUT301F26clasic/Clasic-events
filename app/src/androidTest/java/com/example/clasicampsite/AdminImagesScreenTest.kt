/**
 * Purpose: Intent tests for the admin images screen (US 03.06.01, US 03.03.01). The tests make this
 * emulator an admin first, since only admins see the admin buttons (US 03.11.01).
 * Outstanding issues: Saves a test user with a profile picture and a test campsite with a promo
 * photo first, and deletes them after. Uses the real Firestore database, so it needs internet.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-26: Removing owners and admin images (AI_Usage.md Claude #18)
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
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.User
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

/** Tests the admin images screen by using the app. */
@RunWith(AndroidJUnit4::class)
class AdminImagesScreenTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** device ID of the test user who has a profile picture */
    private val testId = "admin_test_image_user"
    /** name of the test user who has a profile picture */
    private val testName = "Image Test User"
    /** Firestore ID of the test campsite that has a promo photo */
    private val testCampsiteId = "admin_test_image_campsite"
    /** name of the test campsite that has a promo photo */
    private val testCampsiteName = "Promo Photo Test Campsite"

    /** A tiny 4x4 green picture, stored as Base64 text the same way the app stores pictures */
    private val testImage =
        "iVBORw0KGgoAAAANSUhEUgAAAAQAAAAECAIAAAAmkwkpAAAAEElEQVR4nGPQ6w6HIwbiOAC3sxEBvcZG2wAAAABJRU5ErkJggg=="

    /** Saves a test user with a picture and a campsite with a promo photo, and makes this emulator an admin. */
    @Before
    fun addTestUser() = runBlocking {
        val database = FirebaseFirestore.getInstance()
        database.collection("users").document(testId).set(
            User(id = testId, name = testName, email = "image.test@ualberta.ca", profileImage = testImage)
        ).await()
        database.collection("campsites").document(testCampsiteId).set(
            mapOf(
                "name" to testCampsiteName,
                "location" to "Hinton, AB",
                "ownerId" to "admin_test_image_owner",
                "image" to testImage,
            )
        ).await()
        val deviceId = Settings.Secure.getString(
            composeRule.activity.contentResolver, Settings.Secure.ANDROID_ID
        )
        database.collection("users").document(deviceId)
            .set(mapOf("admin" to true), SetOptions.merge()).await()
        Unit
    }

    /** Deletes the test user and campsite. */
    @After
    fun removeTestUser() = runBlocking {
        DatabaseController().deleteUser(testId)
        DatabaseController().deleteCampsite(testCampsiteId)
    }

    /**
     * Waits up to 20 seconds for [text] to appear, because Firestore takes time.
     *
     * @param text the text to wait for
     */
    private fun waitForText(text: String) {
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Opens the admin images screen from Home and scrolls to the test user's picture. */
    private fun openAdminImages() {
        /** Leave Home and come back so it checks admin again */
        composeRule.onNodeWithTag("profileButton").performClick()
        composeRule.onNodeWithTag("backButton").performClick()
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("adminImagesButton").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("adminImagesButton").performScrollTo().performClick()
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("imageList").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("imageList").performScrollToNode(hasText("Uploaded by: $testName"))
    }

    /** US 03.06.01: the admin sees uploaded pictures and who uploaded them. */
    @Test
    fun browseShowsUploadedImage() {
        openAdminImages()
        composeRule.onNodeWithText("Uploaded by: $testName").assertIsDisplayed()
        composeRule.onNodeWithTag("image_$testId").assertIsDisplayed()
    }

    /** US 03.03.01: removing asks first, then removes the picture but keeps the profile. */
    @Test
    fun removeImageAsksFirstThenRemovesIt() {
        openAdminImages()
        /** The remove button is below the picture, so scroll it onto the screen before tapping. */
        composeRule.onNodeWithTag("imageList").performScrollToNode(hasTestTag("removeImageButton_$testId"))
        composeRule.onNodeWithTag("removeImageButton_$testId").performClick()
        waitForText("Remove image?")
        composeRule.onNodeWithText("Remove image?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemoveImageButton").performClick()
        waitForText("Image removed")
        composeRule.onNodeWithText("Uploaded by: $testName").assertDoesNotExist()

        val user = runBlocking { DatabaseController().getUser(testId) }
        assertEquals("", user.profileImage)
        /** the profile itself is still there */
        assertEquals(testName, user.name)
    }

    /** US 03.06.01: campsite promo photos are listed too, with the campsite's name. */
    @Test
    fun browseShowsCampsitePromoPhoto() {
        openAdminImages()
        composeRule.onNodeWithTag("imageList").performScrollToNode(hasText("Campsite: $testCampsiteName"))
        composeRule.onNodeWithText("Campsite: $testCampsiteName").assertIsDisplayed()
        composeRule.onNodeWithTag("image_campsite_$testCampsiteId").assertIsDisplayed()
    }

    /** US 03.03.01: removing a campsite's promo photo asks first, then removes it but keeps the campsite. */
    @Test
    fun removeCampsitePhotoKeepsTheCampsite() {
        openAdminImages()
        composeRule.onNodeWithTag("imageList")
            .performScrollToNode(hasTestTag("removeImageButton_campsite_$testCampsiteId"))
        composeRule.onNodeWithTag("removeImageButton_campsite_$testCampsiteId").performClick()
        composeRule.onNodeWithText("Remove image?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemoveImageButton").performClick()
        waitForText("Image removed")
        composeRule.onNodeWithText("Campsite: $testCampsiteName").assertDoesNotExist()

        val campsite = runBlocking { DatabaseController().getCampsite(testCampsiteId) }
        assertEquals("", campsite?.image)
        /** the campsite itself is still there */
        assertEquals(testCampsiteName, campsite?.name)
    }
}