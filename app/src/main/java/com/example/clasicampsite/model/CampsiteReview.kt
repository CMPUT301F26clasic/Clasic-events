/**
 * Purpose: Data model for one item the admin can moderate: a star rating from the
 * campsites/{campsiteId}/ratings subcollection (US 03.09.01) or a written review from the
 * campsites/{campsiteId}/reviews subcollection (US 03.10.01).
 * Outstanding issues: None.
 */
package com.example.clasicampsite.model

/**
 * Represents a user's rating and optional review comment on a campsite.
 *
 * @property id Firestore document ID (usually the reviewer's device ID)
 * @property campsiteId ID of the campsite that was reviewed
 * @property campsiteName Name of the campsite shown in the admin review list
 * @property userId Device ID of the user who wrote the review
 * @property rating Star rating from 1 to 5
 * @property comment Optional text review written by the user
 * @property written True for a written review, false for a star rating
 */
data class CampsiteReview(
    var id: String = "",
    var campsiteId: String = "",
    var campsiteName: String = "",
    var userId: String = "",
    var rating: Int = 0,
    var comment: String = "",
    var written: Boolean = false,
)