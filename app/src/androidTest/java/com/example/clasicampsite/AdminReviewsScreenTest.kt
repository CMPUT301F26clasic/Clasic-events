/**
 * Purpose: Intent tests for the admin campsite reviews moderation screen. Makes this emulator an
 * admin, seeds a test star rating and a test written review in Firestore, and checks the admin
 * can remove policy-violating ratings (US 03.09.01) and reviews (US 03.10.01).
 * Outstanding issues: Uses the real Firestore database, so it needs internet.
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
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Tests admin campsite review browsing and removal. */
@RunWith(AndroidJUnit4::class)
class AdminReviewsScreenTest {

    /** starts the screen under test and lets the test find and tap its parts */
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** Firestore ID of the campsite the test reviews are on */
    private val testCampsiteId = "admin_review_test_site"
    /** name of the campsite the test reviews are on */
    private val testCampsiteName = "Review Moderation Site"
    /** device ID of the user who left the bad star rating */
    private val testReviewerId = "bad_reviewer_001"
    /** comment saved with the bad star rating */
    private val testComment = "Spam link violating policy"
    /** device ID of the user who wrote the bad review */
    private val testWriterId = "bad_writer_001"
    /** text of the bad written review */
    private val testReviewText = "Rude review that breaks the app policy"

    /** Makes this emulator an admin and creates a test campsite with a rating and a written review. */
    @Before
    fun setUp() = runBlocking {
        val firestore = FirebaseFirestore.getInstance()
        firestore.collection("campsites").document(testCampsiteId).set(
            mapOf(
                "name" to testCampsiteName,
                "location" to "Banff, AB",
                "rating" to 1.0,
            )
        ).await()

        firestore.collection("campsites").document(testCampsiteId)
            .collection("ratings").document(testReviewerId)
            .set(
                mapOf(
                    "userId" to testReviewerId,
                    "rating" to 1,
                    "comment" to testComment,
                )
            ).await()

        firestore.collection("campsites").document(testCampsiteId)
            .collection("reviews").document(testWriterId)
            .set(
                mapOf(
                    "userId" to testWriterId,
                    "userName" to "Bad Writer",
                    "text" to testReviewText,
                    "postedAt" to System.currentTimeMillis(),
                )
            ).await()

        val deviceId = Settings.Secure.getString(
            composeRule.activity.contentResolver, Settings.Secure.ANDROID_ID
        )
        firestore.collection("users").document(deviceId)
            .set(mapOf("admin" to true), SetOptions.merge()).await()
        Unit
    }

    /** Deletes the test rating, review and campsite after each test. */
    @After
    fun tearDown() = runBlocking {
        val db = DatabaseController()
        db.deleteCampsiteReview(testCampsiteId, testReviewerId)
        db.deleteCampsite(testCampsiteId)
    }

    /**
     * Waits up to 20 seconds for [text] to appear, because Firestore takes time.
     *
     * @param text the text to wait for
     */
    private fun waitForText(text: String) {
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** Opens the admin reviews screen from Home and waits for it to load. */
    private fun openAdminReviews() {
        composeRule.onNodeWithTag("profileButton").performClick()
        composeRule.onNodeWithTag("backButton").performClick()
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("adminReviewsButton").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("adminReviewsButton").performScrollTo().performClick()
        waitForText("All campsite reviews")
        composeRule.waitUntil(20_000) {
            composeRule.onAllNodesWithTag("adminReviewList").fetchSemanticsNodes().isNotEmpty()
        }
        /** The reviews load in after the list appears, so keep trying to scroll to the test campsite. */
        composeRule.waitUntil(20_000) {
            try {
                composeRule.onNodeWithTag("adminReviewList").performScrollToNode(hasText(testCampsiteName))
                true
            } catch (e: AssertionError) {
                false
            }
        }
    }

    /** US 03.09.01: admin sees star ratings in the moderation list. */
    @Test
    fun adminCanViewCampsiteRatings() {
        openAdminReviews()
        composeRule.onNodeWithTag("reviewFilter_ratings").performClick()
        composeRule.onNodeWithTag("adminReviewList").performScrollToNode(hasText("Comment: $testComment"))
        composeRule.onNodeWithText("Comment: $testComment").assertIsDisplayed()
    }

    /** US 03.09.01: admin confirms removal and the rating is deleted from Firestore. */
    @Test
    fun adminCanRemoveViolatingRating() {
        openAdminReviews()
        composeRule.onNodeWithTag("reviewFilter_ratings").performClick()
        composeRule.onNodeWithTag("adminReviewList")
            .performScrollToNode(hasTestTag("removeRatingButton_${testCampsiteId}_${testReviewerId}"))
        composeRule.onNodeWithTag("removeRatingButton_${testCampsiteId}_${testReviewerId}").performClick()
        composeRule.onNodeWithText("Remove rating?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemoveReviewButton").performClick()

        waitForText("Rating removed")
        composeRule.onNodeWithText("Comment: $testComment").assertDoesNotExist()

        val ratingAfter = runBlocking {
            DatabaseController().getUserRating(testCampsiteId, testReviewerId)
        }
        assertNull(ratingAfter)
    }

    /** US 03.10.01: admin sees written reviews in the moderation list. */
    @Test
    fun adminCanViewWrittenReviews() {
        openAdminReviews()
        composeRule.onNodeWithTag("reviewFilter_reviews").performClick()
        composeRule.onNodeWithTag("adminReviewList").performScrollToNode(hasText("Review: $testReviewText"))
        composeRule.onNodeWithText("Review: $testReviewText").assertIsDisplayed()
    }

    /** US 03.10.01: admin confirms removal and the written review is deleted, but the rating stays. */
    @Test
    fun adminCanRemoveViolatingReview() {
        openAdminReviews()
        composeRule.onNodeWithTag("reviewFilter_reviews").performClick()
        composeRule.onNodeWithTag("adminReviewList")
            .performScrollToNode(hasTestTag("removeReviewButton_${testCampsiteId}_${testWriterId}"))
        composeRule.onNodeWithTag("removeReviewButton_${testCampsiteId}_${testWriterId}").performClick()
        composeRule.onNodeWithText("Remove review?").assertIsDisplayed()
        composeRule.onNodeWithTag("confirmRemoveReviewButton").performClick()

        waitForText("Review removed")
        composeRule.onNodeWithText("Review: $testReviewText").assertDoesNotExist()

        val db = DatabaseController()
        val reviewsAfter = runBlocking { db.getReviews(testCampsiteId) }
        assertTrue(reviewsAfter.none { it.userId == testWriterId })
        val ratingAfter = runBlocking { db.getUserRating(testCampsiteId, testReviewerId) }
        assertEquals(1, ratingAfter)
    }
}