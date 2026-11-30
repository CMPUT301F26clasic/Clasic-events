/**
 * Purpose: Holds the admin's list of campsite star ratings (US 03.09.01) and written reviews
 * (US 03.10.01), and removes ones that violate app policy.
 * Outstanding issues: None.
 */

/**
 * The following code is from Google, Gemini,
 * "Add ability for admin to remove campsite reviews that violate policy (#71)", 2026-11-30
 */
package com.example.clasicampsite

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.CampsiteReview
import kotlinx.coroutines.launch

/** Holds data and actions for the admin campsite reviews moderation screen. */
class AdminReviewsViewModel : ViewModel() {

    /** the Firestore helper this ViewModel loads and saves through */
    private val database = DatabaseController()

    /** every star rating and written review across all campsites */
    var reviews by mutableStateOf(listOf<CampsiteReview>())
    /** error or status text shown on the screen, empty when there is none */
    var message by mutableStateOf("")
    /** true once the first load from Firestore has finished */
    var loaded by mutableStateOf(false)

    init {
        load()
    }

    /** Loads all reviews across every campsite from Firestore. */
    fun load() {
        viewModelScope.launch {
            loaded = false
            try {
                reviews = database.getAllCampsiteReviews()
                message = ""
            } catch (e: Exception) {
                message = "Couldn't load reviews"
            }
            loaded = true
        }
    }

    /**
     * Deletes [review] from Firestore and updates the list. Removing a star rating also
     * recalculates the campsite's average (US 03.09.01); removing a written review only deletes
     * its text (US 03.10.01).
     *
     * @param review the rating or written review to remove
     */
    fun removeReview(review: CampsiteReview) {
        viewModelScope.launch {
            try {
                if (review.written) {
                    database.deleteWrittenReview(review.campsiteId, review.userId)
                } else {
                    database.deleteCampsiteReview(review.campsiteId, review.userId)
                }
                reviews = reviews.filterNot {
                    it.campsiteId == review.campsiteId && it.userId == review.userId &&
                        it.written == review.written
                }
                message = if (review.written) "Review removed" else "Rating removed"
            } catch (e: Exception) {
                message = if (review.written) "Couldn't remove review" else "Couldn't remove rating"
            }
        }
    }
}