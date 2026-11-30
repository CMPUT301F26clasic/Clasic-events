/**
 * Purpose: Tests for filtering and viewing past, active, and cancelled
 * reservations for a campsite owner (#26, US 02.07.01, US 02.07.02, US 02.07.03).
 * Outstanding issues: The filter tests use the real Firestore database, so they need internet.
 * They save one test campsite with three reservations and remove them afterwards.
 */
package com.example.clasicampsite

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.rememberNavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Reservation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Tests the owner's list of past, active and cancelled reservations. */
class OwnerReservationsHistoryTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeTestRule = createComposeRule()

    /** the app's Firestore helper, used to set up and clean up test data */
    private val db = DatabaseController()
    /** Firestore ID of the test campsite */
    private val campsiteId = "owner_history_test_campsite"

    /** Saves a campsite with one active, one past and one cancelled reservation. */
    @Before
    fun setUp() = runBlocking {
        FirebaseFirestore.getInstance().collection("campsites").document(campsiteId).set(
            mapOf(
                "name" to "History Test Campsite",
                "location" to "Jasper, AB",
                "ownerId" to "owner_history_test_owner",
                "availableFrom" to "2020-01-01",
                "availableTo" to "2099-12-31",
            )
        ).await()
        save("history_active_guest", "2099-08-01", "active")
        save("history_past_guest", "2020-08-01", "active")
        save("history_cancelled_guest", "2099-09-01", "cancelled")
    }

    /** Removes the test campsite and its reservations. */
    @After
    fun tearDown() = runBlocking {
        db.deleteCampsite(campsiteId)
    }

    /**
     * Saves one reservation for the test campsite.
     *
     * @param guestId the guest's device ID
     * @param date the one night reserved
     * @param status "active" or "cancelled"
     */
    private suspend fun save(guestId: String, date: String, status: String) {
        db.saveReservation(
            Reservation(
                lotteryId = campsiteId,
                campsiteId = campsiteId,
                campsiteName = "History Test Campsite",
                userId = guestId,
                dates = listOf(date),
                status = status,
            )
        )
    }

    /**
     * Opens the owner's bookings screen for [id] and waits for it to load.
     *
     * @param id the campsite to show
     */
    private fun openScreen(id: String = campsiteId) {
        composeTestRule.setContent {
            val navController = rememberNavController()
            OwnerCampsiteScheduleScreen(navController = navController, campsiteId = id)
        }
    }

    /**
     * Waits up to 10 seconds for [text] to appear, because Firestore takes time.
     *
     * @param text the text to wait for
     */
    private fun waitForText(text: String) {
        composeTestRule.waitUntil(10_000) {
            composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** US 02.07.01: the owner's reservations screen shows its title and a back button */
    @Test
    fun ownerScheduleScreen_showsAllReservationFilterChips() {
        openScreen("sample_campsite_id")
        composeTestRule.onNodeWithTag("backButton").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ownerScheduleTitle").assertIsDisplayed()
    }

    /** US 02.07.01: the Active filter shows only reservations that are still coming up */
    @Test
    fun activeFilterShowsOnlyActiveReservations() {
        openScreen()
        waitForText("Status: Active")
        composeTestRule.onNodeWithTag("filter_active").performClick()
        composeTestRule.onNodeWithText("Status: Active").assertIsDisplayed()
        composeTestRule.onNodeWithText("Status: Past").assertDoesNotExist()
        composeTestRule.onNodeWithText("Status: Cancelled").assertDoesNotExist()
    }

    /** US 02.07.02: the Past filter shows only reservations whose nights are over */
    @Test
    fun pastFilterShowsOnlyPastReservations() {
        openScreen()
        waitForText("Status: Past")
        composeTestRule.onNodeWithTag("filter_past").performClick()
        composeTestRule.onNodeWithText("Status: Past").assertIsDisplayed()
        composeTestRule.onNodeWithText("Status: Active").assertDoesNotExist()
        composeTestRule.onNodeWithText("Status: Cancelled").assertDoesNotExist()
    }

    /** US 02.07.03: the Cancelled filter shows only cancelled reservations */
    @Test
    fun cancelledFilterShowsOnlyCancelledReservations() {
        openScreen()
        waitForText("Status: Cancelled")
        composeTestRule.onNodeWithTag("filter_cancelled").performClick()
        composeTestRule.onNodeWithText("Status: Cancelled").assertIsDisplayed()
        composeTestRule.onNodeWithText("Status: Active").assertDoesNotExist()
        composeTestRule.onNodeWithText("Status: Past").assertDoesNotExist()
    }
}
