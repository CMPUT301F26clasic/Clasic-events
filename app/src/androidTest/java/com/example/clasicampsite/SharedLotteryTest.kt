/**
 * Purpose: Intent and database tests for listing multiple campsites together
 * in a shared lottery (#69).
 * Covers an owner's own campsites (US 02.04.02) and other owners' campsites (US 02.04.08).
 * Outstanding issues: Uses the real Firestore database, so it needs internet.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: "Finish the remaining user stories: admin
 *   ratings/reviews/photos, shared lotteries with other owners, campsite rules, map and calendar"
 *   (AI_Usage.md Claude #26)
 */
package com.example.clasicampsite

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

/** Tests creating shared lotteries with your own campsites and other owners' campsites. */
@RunWith(AndroidJUnit4::class)
class SharedLotteryTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createComposeRule()

    /** the app's Firestore helper, used to set up and clean up test data */
    private val db = DatabaseController()
    /** direct Firestore access, for writing test data the app has no method for */
    private val firestore = FirebaseFirestore.getInstance()
    /** device ID of the owner who creates the shared lottery */
    private val testOwnerId = "shared_lottery_owner_${UUID.randomUUID()}"
    /** Firestore ID of the owner's first campsite */
    private val siteOneId = "shared_site_1_${UUID.randomUUID()}"
    /** Firestore ID of the owner's second campsite */
    private val siteTwoId = "shared_site_2_${UUID.randomUUID()}"
    /** device ID of a different owner */
    private val otherOwnerId = "shared_lottery_other_owner_${UUID.randomUUID()}"
    /** Firestore ID of the other owner's campsite */
    private val otherSiteId = "shared_other_site_${UUID.randomUUID()}"
    /** starts with "Aaa" so it is near the top of the other owners' list */
    private val otherSiteName = "Aaa Other Owner Shared Site"

    /** Creates two campsites owned by [testOwnerId] and one owned by another owner before each test. */
    @Before
    fun setUp() = runBlocking {
        db.saveCampsite(
            Campsite(
                id = siteOneId,
                ownerId = testOwnerId,
                name = "Shared Alpha Site",
                location = "Jasper, AB",
                maxOccupancy = 4,
                availableFrom = LocalDate.of(2027, 6, 1),
                availableTo = LocalDate.of(2027, 8, 31),
            )
        )
        db.saveCampsite(
            Campsite(
                id = siteTwoId,
                ownerId = testOwnerId,
                name = "Shared Beta Site",
                location = "Jasper, AB",
                maxOccupancy = 6,
                availableFrom = LocalDate.of(2027, 6, 1),
                availableTo = LocalDate.of(2027, 8, 31),
            )
        )
        db.saveCampsite(
            Campsite(
                id = otherSiteId,
                ownerId = otherOwnerId,
                name = otherSiteName,
                location = "Hinton, AB",
                maxOccupancy = 8,
                availableFrom = LocalDate.of(2027, 6, 1),
                availableTo = LocalDate.of(2027, 8, 31),
            )
        )
    }

    /** Cleans up test campsites and any lotteries created for them. */
    @After
    fun tearDown() = runBlocking {
        val lotteries = firestore.collection("lotteries")
            .whereArrayContains("campsiteIds", siteOneId)
            .get()
            .await()
        for (doc in lotteries.documents) {
            doc.reference.delete().await()
        }
        val otherLotteries = firestore.collection("lotteries")
            .whereArrayContains("campsiteIds", otherSiteId)
            .get()
            .await()
        for (doc in otherLotteries.documents) {
            doc.reference.delete().await()
        }
        val notices = firestore.collection("notifications")
            .whereEqualTo("userId", otherOwnerId)
            .get()
            .await()
        for (doc in notices.documents) {
            doc.reference.delete().await()
        }
        db.deleteCampsite(siteOneId)
        db.deleteCampsite(siteTwoId)
        db.deleteCampsite(otherSiteId)
    }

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

    /** US 02.04.02, US 02.04.08: selecting fewer than 2 campsites shows a validation error. */
    @Test
    fun requiresAtLeastTwoCampsites() {
        composeRule.setContent {
            val navController = rememberNavController()
            SharedLotteryScreen(navController = navController, ownerIdOverride = testOwnerId)
        }

        waitForText("Shared Alpha Site")
        composeRule.onNodeWithTag("sharedLotteryTitleField").performTextInput("Summer Dual Lottery")
        composeRule.onNodeWithTag("sharedLotteryDatesField").performTextInput("2027-07-01")
        composeRule.onNodeWithTag("sharedSite_$siteOneId").performClick()
        composeRule.onNodeWithTag("createSharedLotteryButton").performClick()

        composeRule.onNodeWithText("Please select at least 2 campsites.").assertIsDisplayed()
    }

    /** US 02.04.02, US 02.04.08: owner can select two campsites and save a shared lottery in Firestore. */
    @Test
    fun createsSharedLotteryForTwoCampsites() {
        composeRule.setContent {
            val navController = rememberNavController()
            SharedLotteryScreen(navController = navController, ownerIdOverride = testOwnerId)
        }

        waitForText("Shared Alpha Site")
        composeRule.onNodeWithTag("sharedLotteryTitleField").performTextInput("Jasper Shared Lottery")
        composeRule.onNodeWithTag("sharedLotteryDatesField").performTextInput("2027-07-10, 2027-07-11")
        composeRule.onNodeWithTag("sharedSite_$siteOneId").performClick()
        composeRule.onNodeWithTag("sharedSite_$siteTwoId").performClick()
        composeRule.onNodeWithTag("createSharedLotteryButton").performClick()

        waitForText("Shared lottery created for 2 campsites!")

        val saved = runBlocking { db.getLotteriesForCampsite(siteOneId) }
        assertEquals(1, saved.size)
        assertTrue(saved.first().hasMultipleCampsites())
        assertTrue(siteTwoId in saved.first().campsiteIds)
    }

    /** US 02.04.08: entrants who join a campsite in a shared lottery can be drawn as winners and book. */
    @Test
    fun sharedLotteryCanBeJoinedDrawnAndWon() = runBlocking {
        val entrantId = "shared_entrant_${UUID.randomUUID()}"
        db.joinLottery(siteOneId, entrantId)

        val lotteryId = db.createSharedLottery(
            com.example.clasicampsite.model.Lottery(
                title = "Winnable Shared Lottery",
                campsiteIds = listOf(siteOneId, siteTwoId),
                availableDates = listOf("2027-07-15"),
            )
        )

        val created = db.getLottery(lotteryId)!!
        val winners = db.drawSharedLotteryWinners(created, winnerCount = 1)

        assertTrue(entrantId in winners)
        val wonByEntrant = db.getWonLotteriesForUser(entrantId)
        assertTrue(wonByEntrant.any { it.id == lotteryId && it.isWinner(entrantId) })

        db.leaveLottery(siteOneId, entrantId)
    }

    /** US 02.04.08: another owner's campsite is listed and can be put in a shared lottery with yours. */
    @Test
    fun ownerCanShareALotteryWithAnotherOwner() {
        openScreenWithTitleAndDates()
        composeRule.onNodeWithTag("sharedLotteryCampsiteList")
            .performScrollToNode(hasTestTag("sharedSite_$otherSiteId"))
        composeRule.onNodeWithTag("otherOwnersHeader").assertExists()
        composeRule.onNodeWithTag("sharedSite_$otherSiteId").performClick()
        composeRule.onNodeWithTag("sharedLotteryCampsiteList")
            .performScrollToNode(hasTestTag("sharedSite_$siteOneId"))
        composeRule.onNodeWithTag("sharedSite_$siteOneId").performClick()
        composeRule.onNodeWithTag("createSharedLotteryButton").performClick()

        waitForText("Shared lottery created for 2 campsites!")

        val saved = runBlocking { db.getLotteriesForCampsite(otherSiteId) }
        assertEquals(1, saved.size)
        assertTrue(siteOneId in saved.first().campsiteIds)
    }

    /** US 02.04.08: a shared lottery has to include at least one of your own campsites. */
    @Test
    fun cannotShareOnlyOtherOwnersCampsites() {
        assertEquals(
            "Include at least one of your own campsites.",
            com.example.clasicampsite.model.Lottery.sharedLotteryProblem(
                listOf(otherSiteId, "some_other_site"), listOf(siteOneId, siteTwoId)
            )
        )
    }

    /** US 02.04.08: the other owner is notified that their campsite was added. */
    @Test
    fun otherOwnerIsNotified() = runBlocking {
        val lottery = com.example.clasicampsite.model.Lottery(
            title = "Two Owner Lottery",
            campsiteIds = listOf(siteOneId, otherSiteId),
            availableDates = listOf("2027-07-20"),
        )
        db.createSharedLottery(lottery)
        val notified = db.notifyOwnersOfSharedLottery(lottery, testOwnerId)
        assertEquals(1, notified)
        val received = db.getNotifications(otherOwnerId)
        assertTrue(received.any { (it["message"] as? String)?.contains("Two Owner Lottery") == true })
        assertTrue(db.getNotifications(testOwnerId).none { (it["message"] as? String)?.contains("Two Owner Lottery") == true })
    }

    /** Shows the shared lottery screen for [testOwnerId] and fills in the title and dates. */
    private fun openScreenWithTitleAndDates() {
        composeRule.setContent {
            val navController = rememberNavController()
            SharedLotteryScreen(navController = navController, ownerIdOverride = testOwnerId)
        }
        waitForText("Shared Alpha Site")
        composeRule.onNodeWithTag("sharedLotteryTitleField").performTextInput("Two Owner Shared Lottery")
        composeRule.onNodeWithTag("sharedLotteryDatesField").performTextInput("2027-07-12")
    }
}