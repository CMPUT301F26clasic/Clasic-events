/**
 * Purpose: Represents a user who has entered a campsite lottery (US 01.02.01, US 02.09.01).
 * Outstanding issues: None.
 */
package com.example.clasicampsite.model

/**
 * One user's entry in a campsite lottery.
 *
 * @property id Unique Firestore document ID
 * @property campsiteId ID of the campsite lottery entered
 * @property userId Device ID of the user who entered
 */
data class LotteryEntrant(
    var id: String = "",
    var campsiteId: String = "",
    var userId: String = ""
)