/**
 * Purpose: Intent tests for the lottery management screen
 * (US 02.04.05, US 02.09.01).
 *
 * Outstanding issues: Uses the real Firestore database, so it needs internet
 * and Firestore rules that allow the required reads and writes.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - ChatGPT (OpenAI), 2026-11-06: "Write me test cases for my lottery management"
 *   (AI_Usage.md ChatGPT #4)
 */

package com.example.clasicampsite

import com.google.firebase.firestore.SetOptions
import com.example.clasicampsite.data.DatabaseController
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollTo
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Tests the lottery management screen by using the app. */
@RunWith(AndroidJUnit4::class)
class LotteryManagementScreenTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createComposeRule()
    /** direct Firestore access, for writing test data the app has no method for */
    private val firestore = FirebaseFirestore.getInstance()

    /** Unique campsite ID so tests do not interfere with existing data. */
    private val testCampsiteId = "lottery_test_${UUID.randomUUID()}"

    /**
     * Waits up to 10 seconds for [text] to appear, because Firestore takes time.
     *
     * @param text the text to wait for
     */
    private fun waitForText(text: String) {
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Creates a campsite document for this test. */
    @Before
    fun createTestCampsite(): Unit {
        runBlocking {
            firestore.collection("campsites")
                .document(testCampsiteId)
                .set(
                    mapOf(
                        "id" to testCampsiteId,
                        "name" to "Lottery Test Campsite",
                        "numberOfWinners" to 2
                    )
                ).await()
        }
    }

    /** Deletes the test campsite and any entrants/users created for it. */
    @After
    fun deleteTestData(): Unit {
        runBlocking {
            val entrants = firestore.collection("campsites")
                .document(testCampsiteId)
                .collection("lottery")
                .get()
                .await()

            /** Delete entrant documents and their associated test users. */
            entrants.documents.forEach { entrant ->
                val userId = entrant.getString("userId") ?: entrant.id

                entrant.reference.delete().await()

                firestore.collection("users")
                    .document(userId)
                    .delete()
                    .await()
            }

            firestore.collection("campsites")
                .document(testCampsiteId)
                .delete()
                .await()
        }
    }

    /** Opens the lottery management screen for the test campsite. */
    private fun openLotteryManagementScreen() {
        composeRule.setContent {
            val navController = rememberNavController()

            LotteryManagementScreen(navController = navController, campsiteId = testCampsiteId)
        }

        waitForText("Manage Lottery")
        /** The title shows while it is still loading, so also wait for the settings to appear. */
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodesWithTag("winnerCountField").fetchSemanticsNodes().isNotEmpty()
        }
    }

    /**
     * Replaces the contents of a text field with [text].
     *
     * @param tag test tag of the text field
     * @param text what to type
     */
    private fun type(tag: String, text: String) {
        composeRule.onNodeWithTag(tag).performTextClearance()
        composeRule.onNodeWithTag(tag).performTextInput(text)
    }

    /**
     * Adds a test user and lottery entrant to Firestore.
     *
     * @param name name of the test entrant
     */
    private fun addTestEntrant(name: String): Unit {
        runBlocking {
            val userId = "lottery_test_user_${UUID.randomUUID()}"

            /** Create the user document. */
            firestore.collection("users")
                .document(userId)
                .set(mapOf("id" to userId, "name" to name, "email" to "test@example.com")).await()

            /** Associate the user with the test campsite's lottery. */
            firestore.collection("campsites")
                .document(testCampsiteId)
                .collection("lottery")
                .document(userId)
                .set(mapOf("userId" to userId, "joinedAt" to FieldValue.serverTimestamp())).await()
        }
    }

    /** US 02.04.05, US 02.09.01: the lottery management screen can be opened. */
    @Test
    fun lotteryManagementScreenOpens() {
        openLotteryManagementScreen()

        composeRule.onNodeWithText("Lottery Test Campsite").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("winnerCountField").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saveWinnerCountButton").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lottery Waitlist").performScrollTo().assertIsDisplayed()
    }

    /** US 02.04.05: the campsite owner can update the number of lottery winners. */
    @Test
    fun winnerCountCanBeUpdated() {
        openLotteryManagementScreen()

        type("winnerCountField", "4")
        composeRule.onNodeWithTag("saveWinnerCountButton").performScrollTo().performClick()
        waitForText("Number of winners successfully updated!")

        /** Verify that the new winner count was saved to Firestore. */
        val savedCount = runBlocking {
            firestore.collection("campsites").document(testCampsiteId).get().await()
                .getLong("numberOfWinners")
        }

        assertEquals(4L, savedCount)
    }

    /** US 02.04.05: a zero winner count cannot be saved. */
    @Test
    fun zeroWinnerCountIsRejected() {
        openLotteryManagementScreen()

        type("winnerCountField", "0")
        composeRule.onNodeWithTag("saveWinnerCountButton").performScrollTo().performClick()
        composeRule.onNodeWithText("Please enter a number of winners greater than zero.").performScrollTo().assertIsDisplayed()
    }

    /** US 02.04.05: an empty winner count cannot be saved. */
    @Test
    fun emptyWinnerCountIsRejected() {
        openLotteryManagementScreen()

        type("winnerCountField", "")
        composeRule.onNodeWithTag("saveWinnerCountButton").performScrollTo().performClick()
        composeRule.onNodeWithText("Please enter a number of winners greater than zero.").performScrollTo().assertIsDisplayed()
    }

    /** US 02.09.01: an empty lottery waitlist displays an appropriate message. */
    @Test
    fun emptyWaitlistMessageIsDisplayed() {
        openLotteryManagementScreen()
        waitForText("There are currently no entrants on the waitlist.")
        composeRule.onNodeWithText("There are currently no entrants on the waitlist.").performScrollTo().assertIsDisplayed()
    }

    /** US 02.09.01: the campsite owner can view the names of lottery entrants. */
    @Test
    fun lotteryEntrantsAreDisplayed() {
        addTestEntrant("Lottery Test Entrant One")
        addTestEntrant("Lottery Test Entrant Two")

        openLotteryManagementScreen()

        waitForText("Lottery Test Entrant One")
        waitForText("Lottery Test Entrant Two")

        composeRule.onNodeWithText("Lottery Test Entrant One", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Lottery Test Entrant Two", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2 entrants").performScrollTo().assertIsDisplayed()
    }

    /** US 02.05.01: drawing saves the winners and the campsite's dates, and can't be done twice */
    @Test
    fun drawSavesWinnersAndCanOnlyHappenOnce() {
        runBlocking {
            firestore.collection("campsites").document(testCampsiteId).set(
                mapOf("availableFrom" to "2099-07-01", "availableTo" to "2099-07-03", "numberOfWinners" to 1),
                SetOptions.merge()
            ).await()
        }
        addTestEntrant("Lottery Test Entrant One")
        try {
            openLotteryManagementScreen()
            composeRule.onNodeWithTag("notifyEntrantsButton").performScrollTo().performClick()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodesWithTag("drawnText").fetchSemanticsNodes().isNotEmpty()
            }

            val saved = runBlocking { DatabaseController().getLottery(testCampsiteId) }
            assertEquals(1, saved?.winners?.size)
            assertEquals(listOf("2099-07-01", "2099-07-02", "2099-07-03"), saved?.availableDates)
            composeRule.onNodeWithTag("notifyEntrantsButton").assertIsNotEnabled()
        } finally {
            runBlocking { firestore.collection("lotteries").document(testCampsiteId).delete().await() }
        }
    }
}