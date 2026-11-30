/**
 * Purpose: Intent tests for booking a campsite after winning a lottery: seeing available dates
 * (US 01.04.01), picking a campsite and dates (US 01.04.02), declining (US 01.04.03), accepting
 * the campsite rules (US 02.11.01), and getting the confirmation with a CSV download
 * (US 01.05.01, US 01.05.02).
 * Outstanding issues: Uses the real Firestore database, so it needs internet. It saves a test
 * lottery and deletes its test reservations before each test.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-06: "Let a winner of a multi-campsite lottery choose a campsite
 *   and dates and reserve them" (AI_Usage.md Claude #9)
 * - Claude (Anthropic), 2026-11-06: "Let a winner decline their reservation" (AI_Usage.md Claude
 *   #10)
 * - Claude (Anthropic), 2026-11-25: "Make entrants accept the campsite rules before reserving"
 *   (AI_Usage.md Claude #16)
 */
package com.example.clasicampsite

import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Lottery
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests the Available Dates screen with a test lottery this device won. */
@RunWith(AndroidJUnit4::class)
class BookingTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createComposeRule()

    /** Firestore ID of the test lottery the device wins */
    private val testLotteryId = "ui-test-lottery"
    /** first campsite in the test lottery */
    private val campsiteA = "ui-test-camp-a"
    /** second campsite in the test lottery */
    private val campsiteB = "ui-test-camp-b"

    /** this emulator's device ID, the same one the app saves data under */
    private val deviceId: String = Settings.Secure.getString(
        InstrumentationRegistry.getInstrumentation().targetContext.contentResolver,
        Settings.Secure.ANDROID_ID
    )

    /** Saves a lottery this device won with two campsites, and removes old test reservations */
    @Before
    fun setUp() = runBlocking {
        DatabaseController().saveLottery(
            Lottery(
                id = testLotteryId,
                title = "Test lottery",
                campsiteIds = listOf(campsiteA, campsiteB),
                winners = listOf(deviceId),
                availableDates = listOf("2099-07-01", "2099-07-02", "2099-07-03"),
            )
        )
        val reservations = FirebaseFirestore.getInstance().collection("reservations")
        for (campsiteId in listOf(campsiteA, campsiteB)) {
            val old = reservations.whereEqualTo("campsiteId", campsiteId).get().await()
            old.documents.forEach { it.reference.delete().await() }
        }
    }

    /** Opens the available dates screen for the test lottery and waits for it to load */
    private fun openScreen() {
        composeRule.setContent {
            val navController = rememberNavController()
            NavHost(navController = navController, startDestination = "dates") {
                composable("dates") { AvailableDatesScreen(navController, lotteryId = testLotteryId) }
                composable("reservation_confirmation/{reservationId}") { backStackEntry ->
                    val reservationId = backStackEntry.arguments?.getString("reservationId") ?: ""
                    ReservationConfirmationScreen(navController, reservationId = reservationId)
                }
            }
        }
        waitFor("date_2099-07-01")
    }

    /**
     * Waits up to 15 seconds for a node with [tag], because Firestore takes time.
     *
     * @param tag the test tag to wait for
     */
    private fun waitFor(tag: String) {
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** US 01.04.01: a winner sees the dates they can book */
    @Test
    fun winnerSeesAvailableDates() {
        openScreen()
        composeRule.onNodeWithTag("date_2099-07-01").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("date_2099-07-02").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("date_2099-07-03").performScrollTo().assertIsDisplayed()
    }

    /** US 01.04.02: a winner can pick a campsite and dates */
    @Test
    fun winnerCanPickACampsiteAndDates() {
        openScreen()
        composeRule.onNodeWithTag("campsite_$campsiteA").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("campsite_$campsiteB").performScrollTo().performClick()
        waitFor("date_2099-07-01")

        composeRule.onNodeWithTag("reserveButton").assertIsNotEnabled()
        composeRule.onNodeWithTag("date_2099-07-01").performScrollTo().performClick()
        composeRule.onNodeWithTag("date_2099-07-02").performScrollTo().performClick()

        composeRule.onNodeWithTag("selectedCountText").assertTextContains("2 night(s) selected")
        composeRule.onNodeWithTag("acceptRulesCheckbox").performScrollTo().performClick()
        composeRule.onNodeWithTag("reserveButton").assertIsEnabled()
    }

    /** US 02.11.01: Reserve stays off until the winner ticks that they read the rules */
    @Test
    fun reserveNeedsRulesToBeAccepted() {
        openScreen()
        composeRule.onNodeWithTag("date_2099-07-01").performScrollTo().performClick()
        composeRule.onNodeWithTag("reserveButton").assertIsNotEnabled()

        composeRule.onNodeWithTag("acceptRulesCheckbox").performScrollTo().performClick()
        composeRule.onNodeWithTag("reserveButton").assertIsEnabled()
    }

    /** US 02.11.01: the winner can open the rules and accept them from the popup */
    @Test
    fun winnerCanReadAndAcceptTheRules() {
        openScreen()
        composeRule.onNodeWithTag("viewRulesLink").performScrollTo().performClick()
        composeRule.onNodeWithTag("rulesText").assertIsDisplayed()
        composeRule.onNodeWithTag("acceptRulesButton").performClick()

        composeRule.onNodeWithTag("date_2099-07-01").performScrollTo().performClick()
        composeRule.onNodeWithTag("reserveButton").assertIsEnabled()
    }

    /** US 01.05.01, US 01.05.02: reserving opens the confirmation with a CSV download */
    @Test
    fun reservingShowsConfirmationWithCsvDownload() {
        openScreen()
        composeRule.onNodeWithTag("date_2099-07-01").performScrollTo().performClick()
        composeRule.onNodeWithTag("acceptRulesCheckbox").performScrollTo().performClick()
        composeRule.onNodeWithTag("reserveButton").performClick()

        waitFor("confirmedTitle")
        composeRule.onNodeWithTag("confirmedTitle").assertIsDisplayed()
        composeRule.onNodeWithTag("downloadCsvButton").assertIsDisplayed()
    }

    /** US 01.04.03: a winner can decline their reservation */
    @Test
    fun winnerCanDecline() {
        openScreen()
        composeRule.onNodeWithTag("declineButton").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirmDeclineButton").performClick()

        waitFor("declinedText")
        composeRule.onNodeWithTag("declinedText").performScrollTo().assertIsDisplayed()
    }
}
