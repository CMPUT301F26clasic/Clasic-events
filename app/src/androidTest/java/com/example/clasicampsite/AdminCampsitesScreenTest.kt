/**
 * Purpose: Intent tests for the admin campsites screen (US 03.04.01: admin browses every campsite).
 * The tests make this emulator an admin first, since only admins see the admin buttons (US 03.11.01).
 * Outstanding issues: Uses the real Firestore database, so it needs internet.
 */
package com.example.clasicampsite

import android.provider.Settings
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clasicampsite.data.DatabaseController
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests admin campsites screen by using app. */
@RunWith(AndroidJUnit4::class)
class AdminCampsitesScreenTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** Firestore ID of the test campsite */
    private val testId = "admin_test_campsite"
    /** name of the test campsite shown in the list */
    private val testName = "Admin Test Campsite"

    /** Saves a known campsite in Firestore and makes this emulator an admin. */
    @Before
    fun addTestCampsite() = runBlocking {
        FirebaseFirestore.getInstance().collection("campsites").document(testId).set(
            mapOf(
                "name" to testName,
                "location" to "Test Location, AB",
                "maxOccupancy" to 6,
                "rating" to 4.5,
                "availableFrom" to "2027-05-01",
                "availableTo" to "2027-09-30",
            )
        ).await()
        val deviceId = Settings.Secure.getString(
            composeRule.activity.contentResolver, Settings.Secure.ANDROID_ID
        )
        FirebaseFirestore.getInstance().collection("users").document(deviceId)
            .set(mapOf("admin" to true), SetOptions.merge()).await()
        Unit
    }

    /** Removes the test campsite */
    @After
    fun removeTestCampsite() = runBlocking {
        DatabaseController().deleteCampsite(testId)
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

    /** Opens the admin campsites screen from Home and waits for the list to load. */
    private fun openAdminCampsites() {
        /** Leave Home and come back so it checks admin again, then wait for the admin button. */
        composeRule.onNodeWithTag("profileButton").performClick()
        composeRule.onNodeWithTag("backButton").performClick()
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("adminCampsitesButton").fetchSemanticsNodes().isNotEmpty()
        }
        /** The raised QR scan button can cover this button at the bottom of Home and open the scanner,
         *  so press the button directly instead of tapping that spot on the screen. */
        composeRule.onNodeWithTag("adminCampsitesButton").performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        waitForText("All campsites")
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("adminCampsiteList").fetchSemanticsNodes().isNotEmpty()
        }
        /** The list is lazy, so scroll to the test campsite in case there are many. */
        composeRule.onNodeWithTag("adminCampsiteList").performScrollToNode(hasText(testName))
    }

    /** US 03.04.01: Home button opens admin campsites screen. */
    @Test
    fun homeButtonOpensAdminCampsites() {
        openAdminCampsites()
        composeRule.onNodeWithText("All campsites").assertIsDisplayed()
    }

    /** US 03.04.01: The list shows a saved campsite with its details. */
    @Test
    fun browseShowsSavedCampsite() {
        openAdminCampsites()
        val card = hasText(testName)
        composeRule.onNode(card).assertExists()
        composeRule.onNode(card and hasText("Test Location, AB", substring = true)).assertExists()
        composeRule.onNode(card and hasText("Max occupancy: 6", substring = true)).assertExists()
        composeRule.onNode(card and hasText("4.5")).assertExists()
        composeRule.onNode(card and hasText("Available 2027-05-01 to 2027-09-30", substring = true)).assertExists()
    }

    /** US 03.04.01: Back button to return Home. */
    @Test
    fun backButtonReturnsHome() {
        openAdminCampsites()
        composeRule.onNodeWithTag("backButton").performClick()
        waitForText("Campsite escape")
        /** Home remembers it was scrolled down to the admin buttons, so scroll back up to the title. */
        composeRule.onNodeWithText("Campsite escape").performScrollTo().assertIsDisplayed()
    }

    /** US 03.04.01: tapping a campsite opens its details. May fail until getCampsite() reads dates safely. */
    @Test
    fun tappingCampsiteOpensDetails() {
        openAdminCampsites()
        composeRule.onNodeWithText(testName).performClick()
        /** The details page no longer has a "Campsite Details" title, so wait for its name header. */
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("campsiteDetailsTitle").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("campsiteName").assertIsDisplayed()
    }

    /** US 03.01.01: admin can remove a campsite after confirming, and it is deleted from Firestore. */
    @Test
    fun removeCampsiteAsksFirstThenRemovesIt() {
        openAdminCampsites()
        composeRule.onNodeWithTag("removeCampsiteButton_$testId").performClick()
        composeRule.onNodeWithText("Remove campsite?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemoveCampsiteButton").performClick()
        waitForText("Campsite removed")
        composeRule.onNodeWithText(testName).assertDoesNotExist()

        val saved = runBlocking { DatabaseController().getCampsite(testId) }
        assertNull(saved)
    }
    /** US 03.01.01: deleting a campsite also removes its waitlist, ratings, reservations, and drawn lottery. */
    @Test
    fun deleteCampsiteCleansUpRelatedData() = runBlocking {
        val db = DatabaseController()
        db.joinLottery(testId, "cleanup-entrant")
        db.rateCampsite(testId, "cleanup-rater", 5)
        db.saveReservation(
            com.example.clasicampsite.model.Reservation(
                id = "cleanup-res",
                campsiteId = testId,
                userId = "cleanup-entrant",
                dates = listOf("2027-07-01"),
            )
        )
        db.saveLottery(
            com.example.clasicampsite.model.Lottery(
                id = testId,
                title = testName,
                campsiteIds = listOf(testId),
                winners = listOf("cleanup-entrant"),
                availableDates = listOf("2027-07-01"),
            )
        )

        db.deleteCampsite(testId)

        assertNull(db.getCampsite(testId))
        assertNull(db.getLottery(testId))
        assert(db.getReservationsForCampsite(testId).isEmpty())
        assert(db.getLotteryEntrants(testId).isEmpty())
        assertNull(db.getUserRating(testId, "cleanup-rater"))
    }
}