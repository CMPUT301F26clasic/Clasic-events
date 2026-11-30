/**
 * Purpose: Intent tests for the Alerts screen's Mark all read button and the Pick dates / Decline
 * buttons on a lottery win (US 01.03.01, US 01.04.01, US 01.04.03).
 * Outstanding issues: Uses the real Firestore database, so it needs internet. Before and after
 * each test it deletes the test user's notifications and the test lottery.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-30: Alerts: Mark all read and Decline (AI_Usage.md Claude #35)
 */
package com.example.clasicampsite

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Lottery
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests the Alerts screen by using it. */
@RunWith(AndroidJUnit4::class)
class AlertsScreenTest {

    /** shows the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createComposeRule()

    /** the app's Firestore helper, used to add and check the test notifications and lottery */
    private val database = DatabaseController()

    /** Starts each test with no leftover test notifications or lottery. */
    @Before
    fun setUp() {
        runBlocking { cleanUp() }
    }

    /** Deletes the test notifications and lottery after each test. */
    @After
    fun tearDown() {
        runBlocking { cleanUp() }
    }

    /** Deletes the test user's notifications and the test lottery. */
    private suspend fun cleanUp() {
        runCatching {
            val firestore = FirebaseFirestore.getInstance()
            firestore.collection("notifications").whereEqualTo("userId", USER_ID).get().await()
                .documents.forEach { it.reference.delete().await() }
            firestore.collection("lotteries").document(LOTTERY_ID).delete().await()
        }
    }

    /** Shows the Alerts screen for the test user. */
    private fun openAlerts() {
        composeRule.setContent {
            NotificationScreen(navController = rememberNavController(), deviceId = USER_ID)
        }
    }

    /**
     * Waits up to 10 seconds for something with [tag] to appear.
     *
     * @param tag the test tag to wait for
     */
    private fun waitForTag(tag: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** US 01.03.01: new alerts say NEW, and Mark all read clears them and saves it. */
    @Test
    fun markAllReadClearsNew() {
        runBlocking { database.sendNotification(USER_ID, "Banff Long Weekend: check-in is at the gate hut.") }
        openAlerts()

        waitForTag("markAllReadButton")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText("NEW", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("markAllReadButton").performClick()

        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("markAllReadButton").fetchSemanticsNodes().isEmpty()
        }
        assertTrue(composeRule.onAllNodesWithText("NEW", substring = true).fetchSemanticsNodes().isEmpty())
        val saved = runBlocking { database.getNotifications(USER_ID) }
        assertTrue(saved.isNotEmpty() && saved.all { it["read"] == true })
    }

    /** US 01.04.01, US 01.04.03: a win can be declined from Alerts, and it's saved on the lottery. */
    @Test
    fun winCanBeDeclinedFromAlerts() {
        runBlocking {
            database.saveLottery(
                Lottery(
                    id = LOTTERY_ID,
                    title = "Banff Long Weekend",
                    campsiteIds = listOf("alerts-test-campsite"),
                    winners = listOf(USER_ID),
                    availableDates = listOf("2027-07-10", "2027-07-11"),
                )
            )
            database.sendLotteryOutcomeNotifications(
                campsiteName = "Banff Long Weekend",
                entrantUserIds = listOf(USER_ID),
                winnerUserIds = listOf(USER_ID),
                lotteryId = LOTTERY_ID,
            )
        }
        openAlerts()

        waitForTag("declineWinButton")
        composeRule.onNodeWithTag("pickDatesButton").assertIsDisplayed()
        composeRule.onNodeWithTag("declineWinButton").performClick()
        composeRule.onNodeWithTag("confirmDeclineWinButton").performClick()

        waitForTag("declinedWinText")
        val lottery = runBlocking { database.getLottery(LOTTERY_ID) }
        assertTrue(lottery != null && lottery.hasDeclined(USER_ID))
    }

    private companion object {
        /** A pretend user's device ID that only these tests use. */
        const val USER_ID = "intent-test-alerts-user"
        /** A pretend lottery that only these tests use. */
        const val LOTTERY_ID = "intent-test-alerts-lottery"
    }
}
