/**
 * Purpose: Tests for rating and reviewing a campsite (US 01.13.01, US 01.13.02), messages between
 * campers and owners (US 01.14.01, US 02.12.01), the admin notification and message logs
 * (US 03.08.01, US 03.12.01), and the start of a lottery's registration period (US 02.04.03).
 * Outstanding issues: Uses the real Firestore database, so it needs internet. It saves one test
 * campsite with a lottery entrant and a reservation before each test, and removes them and their
 * messages afterwards.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: "Add an in-app QR scanner and a lottery start date, and write
 *   tests for reviews, messaging and logs" (AI_Usage.md Claude #25)
 */
package com.example.clasicampsite

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Reservation
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Tests ratings, reviews, messages, the admin logs and the lottery start date using Firestore. */
@RunWith(AndroidJUnit4::class)
class ReviewsMessagesAndLogsTest {

    /** the app's Firestore helper, used to set up and clean up test data */
    private val db = DatabaseController()
    /** direct Firestore access, for writing test data the app has no method for */
    private val firestore = FirebaseFirestore.getInstance()

    /** Firestore ID of the test campsite */
    private val campsiteId = "rml_test_campsite"
    /** name of the test campsite */
    private val campsiteName = "Review Test Lakeside"
    /** device ID of the test campsite owner */
    private val ownerId = "rml_test_owner"
    /** joined the lottery, so counts as a participant */
    private val entrantId = "rml_test_entrant"
    /** has a reservation, so counts as a participant */
    private val guestId = "rml_test_guest"
    /** never joined or reserved */
    private val strangerId = "rml_test_stranger"

    /** Saves the test campsite, puts the entrant in its lottery and gives the guest a reservation. */
    @Before
    fun setUp() = runBlocking {
        removeTestData()
        firestore.collection("campsites").document(campsiteId).set(
            mapOf(
                "name" to campsiteName,
                "location" to "Canmore, AB",
                "ownerId" to ownerId,
                "maxOccupancy" to 4,
                "rating" to 0.0,
                "availableFrom" to "2099-07-01",
                "availableTo" to "2099-07-31",
            )
        ).await()
        db.joinLottery(campsiteId, entrantId)
        db.saveReservation(
            Reservation(
                lotteryId = campsiteId,
                campsiteId = campsiteId,
                campsiteName = campsiteName,
                userId = guestId,
                dates = listOf("2099-07-01"),
            )
        )
    }

    /** Removes the test campsite, its reviews, ratings, entrants and reservations, and its messages. */
    @After
    fun tearDown() = runBlocking {
        removeTestData()
    }

    /** Deletes everything this test class saves. */
    private suspend fun removeTestData() {
        val sent = firestore.collection("notifications")
            .whereEqualTo("campsiteId", campsiteId).get().await()
        for (doc in sent.documents) {
            doc.reference.delete().await()
        }
        db.deleteCampsite(campsiteId)
    }

    /**
     * Runs [block] and returns the exception it threw, or null if it didn't throw.
     *
     * @param block the database call to try
     * @return the exception, or null
     */
    private fun failureOf(block: suspend () -> Unit): Throwable? =
        runCatching { runBlocking { block() } }.exceptionOrNull()

    /** US 01.13.01: ratings are saved per user and the campsite shows their average */
    @Test
    fun ratingsAreSavedAndAveraged() = runBlocking {
        assertEquals(4.0, db.rateCampsite(campsiteId, entrantId, 4), 0.001)
        assertEquals(3.0, db.rateCampsite(campsiteId, guestId, 2), 0.001)
        assertEquals(4, db.getUserRating(campsiteId, entrantId))
        assertEquals(3.0, db.getCampsite(campsiteId)?.rating ?: 0.0, 0.001)
    }

    /** US 01.13.01: rating again replaces the user's old rating instead of adding another */
    @Test
    fun ratingAgainReplacesTheOldRating() = runBlocking {
        db.rateCampsite(campsiteId, entrantId, 1)
        val average = db.rateCampsite(campsiteId, entrantId, 5)
        assertEquals(5.0, average, 0.001)
        assertEquals(5, db.getUserRating(campsiteId, entrantId))
    }

    /** US 01.13.02: someone who entered the lottery can post a review, and it is listed */
    @Test
    fun entrantCanPostReview() = runBlocking {
        db.postReview(campsiteId, entrantId, "Test Entrant", "Great lake views and quiet sites.")
        val reviews = db.getReviews(campsiteId)
        assertEquals(1, reviews.size)
        assertEquals("Test Entrant", reviews.first().userName)
        assertEquals("Great lake views and quiet sites.", reviews.first().text)
    }

    /** US 01.13.02: posting again replaces the user's review */
    @Test
    fun postingAgainReplacesTheReview() = runBlocking {
        db.postReview(campsiteId, guestId, "Test Guest", "Good.")
        db.postReview(campsiteId, guestId, "Test Guest", "Even better the second time.")
        val reviews = db.getReviews(campsiteId)
        assertEquals(1, reviews.size)
        assertEquals("Even better the second time.", reviews.first().text)
    }

    /** US 01.13.02: someone who never entered or reserved can't review, and blank reviews are refused */
    @Test
    fun strangersAndBlankReviewsAreRefused() {
        assertTrue(failureOf { db.postReview(campsiteId, strangerId, "Stranger", "Looks nice") } is IllegalStateException)
        assertTrue(failureOf { db.postReview(campsiteId, entrantId, "Test Entrant", "   ") } is IllegalArgumentException)
        assertTrue(runBlocking { db.getReviews(campsiteId) }.isEmpty())
    }

    /** US 01.14.01: an entrant's message reaches the owner's notifications */
    @Test
    fun entrantCanMessageTheOwner() = runBlocking {
        db.sendMessageToOwner(entrantId, campsiteId, "Is there firewood on site?")
        val received = db.getNotifications(ownerId)
        val message = received.firstOrNull { it["message"] == "Is there firewood on site?" }
        assertTrue(message != null)
        assertEquals("entrant_message", message?.get("type"))
        assertEquals(entrantId, message?.get("senderId"))
        assertEquals(campsiteName, message?.get("campsiteName"))
    }

    /** US 01.14.01: strangers and the owner themselves can't message the owner */
    @Test
    fun onlyParticipantsCanMessageTheOwner() {
        assertTrue(failureOf { db.sendMessageToOwner(strangerId, campsiteId, "Hello") } is IllegalStateException)
        assertTrue(failureOf { db.sendMessageToOwner(ownerId, campsiteId, "Hello me") } is IllegalStateException)
        assertTrue(failureOf { db.sendMessageToOwner(entrantId, campsiteId, " ") } is IllegalArgumentException)
    }

    /** US 02.12.01: the owner's message reaches a guest with a reservation */
    @Test
    fun ownerCanMessageAGuest() = runBlocking {
        db.sendMessageToReserver(ownerId, campsiteId, guestId, "The gate code is 1234.")
        val received = db.getNotifications(guestId)
        val message = received.firstOrNull { it["message"] == "The gate code is 1234." }
        assertTrue(message != null)
        assertEquals("owner_message", message?.get("type"))
        assertEquals(ownerId, message?.get("senderId"))
    }

    /** US 02.12.01: only the owner can message, and only guests who reserved */
    @Test
    fun onlyTheOwnerCanMessageGuestsWhoReserved() {
        assertTrue(failureOf { db.sendMessageToReserver(strangerId, campsiteId, guestId, "Hi") } is IllegalStateException)
        assertTrue(failureOf { db.sendMessageToReserver(ownerId, campsiteId, strangerId, "Hi") } is IllegalStateException)
        assertTrue(failureOf { db.sendMessageToReserver(ownerId, campsiteId, guestId, "") } is IllegalArgumentException)
    }

    /** US 03.08.01: every notification sent shows in the admin log with who it went to */
    @Test
    fun adminLogShowsSentNotifications() = runBlocking {
        db.sendMessageToReserver(ownerId, campsiteId, guestId, "Check-in is after 2 PM.")
        val logs = db.getAllNotificationLogs().filter { it.campsiteId == campsiteId }
        val entry = logs.firstOrNull { it.message == "Check-in is after 2 PM." }
        assertTrue(entry != null)
        assertEquals(guestId, entry?.recipientId)
        assertEquals(campsiteName, entry?.campsiteName)
    }

    /** US 03.12.01: messages both ways between owners and campers are in the admin log with their type */
    @Test
    fun adminLogShowsOwnerAndCamperMessages() = runBlocking {
        db.sendMessageToReserver(ownerId, campsiteId, guestId, "See you Friday.")
        db.sendMessageToOwner(entrantId, campsiteId, "Are pets allowed?")
        val logs = db.getAllNotificationLogs().filter { it.campsiteId == campsiteId }
        val fromOwner = logs.firstOrNull { it.message == "See you Friday." }
        val toOwner = logs.firstOrNull { it.message == "Are pets allowed?" }
        assertEquals("owner_message", fromOwner?.type)
        assertEquals(ownerId, fromOwner?.senderId)
        assertEquals("entrant_message", toOwner?.type)
        assertEquals(ownerId, toOwner?.recipientId)
    }

    /** US 02.04.03: nobody can join before the registration period starts */
    @Test
    fun cannotJoinBeforeTheLotteryOpens() {
        runBlocking { db.updateLotteryOpens(campsiteId, LocalDate.now().plusDays(10)) }
        assertTrue(failureOf { db.joinLottery(campsiteId, strangerId) } is IllegalArgumentException)
        assertFalse(runBlocking { db.isUserInLottery(campsiteId, strangerId) })
    }

    /** US 02.04.03: people can join once the registration period has started */
    @Test
    fun canJoinOnceTheLotteryHasOpened() = runBlocking {
        db.updateLotteryOpens(campsiteId, LocalDate.now())
        db.joinLottery(campsiteId, strangerId)
        assertTrue(db.isUserInLottery(campsiteId, strangerId))
    }
}
