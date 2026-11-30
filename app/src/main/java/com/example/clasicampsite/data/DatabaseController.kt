/**
 * Purpose: Saves, loads and deletes the app's data in Firebase Firestore. Each part of the app
 * adds the functions for its own data here.
 * Outstanding issues: Booking checks that dates are still free right before saving, but two
 * people booking at the exact same moment could still both succeed (needs a transaction).
 *
 * Supports updating campsite lottery listings and managing optional lottery capacity
 * (US 02.04.06, US 02.04.07).
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic): "Here's the code I have, why am I unable to see the alerts" (AI_Usage.md
 *   Claude #1)
 * - Claude (Anthropic), 2026-11-03: "Show a lottery winner the dates they can reserve"
 *   (AI_Usage.md Claude #8)
 * - Claude (Anthropic), 2026-11-24: "Let a user cancel a reservation" (AI_Usage.md Claude #13)
 * - Claude (Anthropic), 2026-11-24: Campsite photo and map location (AI_Usage.md Claude #15)
 * - Claude (Anthropic), 2026-11-26: Removing owners and admin images (AI_Usage.md Claude #18)
 * - Claude (Anthropic), 2026-11-27: "Let an owner reject a reservation with a reason" (AI_Usage.md
 *   Claude #19)
 * - Claude (Anthropic), 2026-11-27: Owner notifies the waitlist (AI_Usage.md Claude #22)
 * - ChatGPT (OpenAI), 2026-11-28: Asked ChatGPT to help owners update their campsite lottery
 *   listing and optionally set a maximum waitlist capacity, including help with tests (AI_Usage.md
 *   ChatGPT #2)
 * - Claude (Anthropic), 2026-11-30: Alerts: Mark all read and Decline (AI_Usage.md Claude #35)
 * - Gemini (Google), 2026-11-30: "I want to add notifications when campsite is won or lost (#5),
 *   owner booked dates (#25), and owner past/active/cancelled reservations (#26)" (AI_Usage.md
 *   Gemini)
 */
package com.example.clasicampsite.data

import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.model.CampsiteReview
import com.example.clasicampsite.model.Lottery
import com.example.clasicampsite.model.LotteryEntrant
import com.example.clasicampsite.model.NotificationLog
import com.example.clasicampsite.model.Reservation
import com.example.clasicampsite.model.SentNotification
import com.example.clasicampsite.model.Review
import com.example.clasicampsite.model.User
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import com.google.firebase.firestore.SetOptions
import com.example.clasicampsite.AdminAccess.deviceId

/** date used when a saved date is missing or cannot be read */
private val DEFAULT_DATE = LocalDate.of(1970,  1, 1)

/** Reads and writes app data in Firestore. */
class DatabaseController {

    /** the "users" collection, one document per device ID */
    private val users = FirebaseFirestore.getInstance().collection("users")
    /** the "campsites" collection; each campsite also holds its lottery, ratings and reviews */
    private val campsites = FirebaseFirestore.getInstance().collection("campsites")
    /** the "lotteries" collection, including shared lotteries */
    private val lotteries = FirebaseFirestore.getInstance().collection("lotteries")
    /** the "reservations" collection */
    private val reservations = FirebaseFirestore.getInstance().collection("reservations")
    /** the "notifications" collection: lottery results, owner messages and other alerts */
    private val notifications = FirebaseFirestore.getInstance().collection("notifications")

    /**
     * Returns user saved under [deviceId], or a new empty user if none is saved yet
     *
     * @param deviceId the user's device ID
     * @return the saved user, or an empty one with that ID
     */
    suspend fun getUser(deviceId: String): User {
        val document = users.document(deviceId).get().await()
        return document.toObject(User::class.java) ?: User(id = deviceId)
    }

    /**
     * Sends a message from a campsite owner to a guest with a reservation there (US 02.12.01).
     * It is saved as a notification, so it shows in the guest's notifications and the admin logs.
     *
     * @param ownerId the owner's device ID
     * @param campsiteId the campsite the guest reserved
     * @param recipientId the guest's device ID
     * @param message the text to send
     * @throws IllegalArgumentException if the message is blank
     * @throws IllegalStateException if the sender isn't the owner or the guest has no reservation
     */
    suspend fun sendMessageToReserver(
        ownerId: String,
        campsiteId: String,
        recipientId: String,
        message: String
    ) {
        require(message.isNotBlank()) { "Message can't be empty" }

        val campsite = getCampsite(campsiteId)
        check(campsite != null && campsite.ownerId == ownerId) {
            "Only the campsite owner can send messages"
        }

        /** reservations store the guest's device ID as "userId" */
        val hasReservation = !reservations
            .whereEqualTo("campsiteId", campsiteId)
            .whereEqualTo("userId", recipientId)
            .get().await().isEmpty
        check(hasReservation) { "That user has no reservation for this campsite" }

        notifications.add(
            hashMapOf(
                "userId" to recipientId,
                "message" to message.trim(),
                "sentAt" to System.currentTimeMillis(),
                "senderId" to ownerId,
                "campsiteId" to campsiteId,
                "campsiteName" to campsite.name,
                "type" to "owner_message"
            )
        ).await()
    }

    /**
     * Fetches every notification sent to [userId], newest first, with all their fields
     * (message, campsiteName, senderId, type...).
     *
     * @param userId the user's device ID
     * @return the notifications as maps of their Firestore fields
     */
    suspend fun getNotifications(userId: String): List<Map<String, Any?>> =
        notifications.whereEqualTo("userId", userId).get().await()
            .documents.mapNotNull { it.data }
            .sortedByDescending { (it["sentAt"] as? Long) ?: 0L }

    /** Returns every saved user */
    suspend fun getAllUsers(): List<User> {
        val snapshot = users.get().await()
        return snapshot.toObjects(User::class.java)
    }

    /** Saves [user], replacing what was saved before */
    suspend fun saveUser(user: User) {
        users.document(user.id).set(user).await()
    }

    /**
     * Saves just the color blind [mode] for [userId], keeping the rest of their profile.
     *
     * @param userId the user's device ID
     * @param mode "regular", "protanopia", "deuteranopia" or "tritanopia"
     */
    suspend fun saveColorMode(userId: String, mode: String) {
        users.document(userId).set(mapOf("colorMode" to mode), SetOptions.merge()).await()
    }

    /** Deletes the user saved under [deviceId] and removes them from any campsite waitlists */
    suspend fun deleteUser(deviceId: String) {
        val allSites = campsites.get().await()
        for (site in allSites.documents) {
            site.reference.collection("lottery").document(deviceId).delete().await()
        }
        users.document(deviceId).delete().await()
    }

    /** Deletes every campsite owned by [ownerId] and all of their related data (US 03.07.01) */
    suspend fun deleteCampsitesByOwner(ownerId: String) {
        val snapshot = campsites.whereEqualTo("ownerId", ownerId).get().await()
        for (document in snapshot.documents) {
            deleteCampsite(document.id)
        }
    }

    /**
     * Removes a campsite's promo image that breaks the app policy, keeping the campsite
     * (US 03.03.01).
     *
     * @param campsiteId the campsite's Firestore ID
     */
    suspend fun removeCampsiteImage(campsiteId: String) {
        campsites.document(campsiteId).update("image", "").await()
    }

    /** Removes the profile picture of the user saved under [deviceId], keeping their profile (US 03.03.01) */
    suspend fun removeProfileImage(deviceId: String) {
        users.document(deviceId).update("profileImage", "").await()
    }

    /** Fetches a single campsite by its [campsiteId] from Firestore */
    suspend fun getCampsite(campsiteId: String): Campsite? {
        val document = campsites.document(campsiteId).get().await()
        return if (document.exists()) document.toCampsite() else null
    }

    /** Fetches all campsites from the "campsites" collection */
    suspend fun getCampsites(): List<Campsite> {
        val snapshot = campsites.get().await()

        return snapshot.documents.mapNotNull { document ->
            try {
                document.toCampsite()
            } catch (e: Exception) {
                null
            }
        }
    }

    /** Returns every campsite for the admin list. */
    suspend fun getAllCampsites(): List<Campsite> {
        val snapshot = campsites.get().await()
        return snapshot.documents.map { it.toCampsite() }
    }

    /** Saves or updates a campsite in Firestore */
    suspend fun saveCampsite(campsite: Campsite) {

        val document = if (campsite.id.isBlank()) {
            campsites.document()
        } else {
            campsites.document(campsite.id)
        }

        campsite.id = document.id

        val campsiteData = hashMapOf<String, Any?>(
            "id" to campsite.id,
            "ownerId" to campsite.ownerId,
            "name" to campsite.name,
            "location" to campsite.location,
            "description" to campsite.description,
            "maxOccupancy" to campsite.maxOccupancy,
            "pricePerNight" to campsite.pricePerNight,
            "tags" to campsite.tags,
            "image" to campsite.image,
            "latitude" to campsite.latitude,
            "longitude" to campsite.longitude,
            "rating" to campsite.rating,
            "numberOfWinners" to campsite.numberOfWinners,
            "lotteryCapacity" to campsite.lotteryCapacity,
            "availableFrom" to campsite.availableFrom.toString(),
            "availableTo" to campsite.availableTo.toString(),
            "lotteryDeadline" to campsite.lotteryDeadline?.toString(),
            "lotteryOpens" to campsite.lotteryOpens?.toString(),
            "rules" to campsite.rules
        )


        document.set(campsiteData, SetOptions.merge()).await()
    }

    /**
     * Deletes the campsite with [campsiteId] along with its waitlist, ratings, reservations,
     * and any lotteries referencing it so no orphaned bookings or "You won" entries remain.
     */
    suspend fun deleteCampsite(campsiteId: String) {
        val campsiteRef = campsites.document(campsiteId)

        /** 1. Delete waitlist entrants subcollection */
        val waitlistDocs = campsiteRef.collection("lottery").get().await()
        for (doc in waitlistDocs.documents) {
            doc.reference.delete().await()
        }

        /** 2. Delete star ratings and written reviews */
        val ratingDocs = campsiteRef.collection("ratings").get().await()
        for (doc in ratingDocs.documents) {
            doc.reference.delete().await()
        }
        val reviewDocs = campsiteRef.collection("reviews").get().await()
        for (doc in reviewDocs.documents) {
            doc.reference.delete().await()
        }

        /** 3. Delete all reservations for this campsite */
        val reservationDocs = reservations.whereEqualTo("campsiteId", campsiteId).get().await()
        for (doc in reservationDocs.documents) {
            doc.reference.delete().await()
        }

        /** 4. Delete single-campsite drawn lottery (stored under lotteries/{campsiteId}) */
        lotteries.document(campsiteId).delete().await()

        /** 5. Clean up any lotteries referencing this campsite in campsiteIds */
        val linkedLotteries = lotteries.whereArrayContains("campsiteIds", campsiteId).get().await()
        for (doc in linkedLotteries.documents) {
            val remainingIds = (doc.get("campsiteIds") as? List<*>)
                ?.filterIsInstance<String>()
                ?.filter { it != campsiteId }
                ?: emptyList()

            if (remainingIds.isEmpty()) {
                doc.reference.delete().await()
            } else {
                doc.reference.update("campsiteIds", FieldValue.arrayRemove(campsiteId)).await()
            }
        }

        /** 6. Delete the campsite document itself */
        campsiteRef.delete().await()
    }

    /** Builds a Campsite from a Firestore document, reading dates from "yyyy-MM-dd" text. */
    private fun DocumentSnapshot.toCampsite(): Campsite = Campsite(
        id = id,
        ownerId = getString("ownerId") ?: "",
        name = getString("name") ?: "",
        location = getString("location") ?: "",
        description = getString("description") ?: "",
        maxOccupancy = getLong("maxOccupancy")?.toInt() ?: 0,
        pricePerNight = getDouble("pricePerNight") ?: 0.0,
        tags = (get("tags") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        image = getString("image") ?: "",
        latitude = getDouble("latitude"),
        longitude = getDouble("longitude"),
        rating = getDouble("rating") ?: 0.0,
        numberOfWinners = getLong("numberOfWinners")?.toInt() ?: 0,
        lotteryCapacity = getLong("lotteryCapacity")?.toInt(),
        availableFrom = runCatching { LocalDate.parse(getString("availableFrom")) }
            .getOrDefault(DEFAULT_DATE),
        availableTo = runCatching { LocalDate.parse(getString("availableTo")) }
            .getOrDefault(DEFAULT_DATE),
        lotteryDeadline = getString("lotteryDeadline")?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        lotteryResolved = getBoolean("lotteryResolved") ?: false,
        winners = (get("winners") as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
        lotteryOpens = getString("lotteryOpens")?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        rules = getString("rules") ?: "",
    )

    /** Fetches the lottery with [lotteryId], or null if it doesn't exist */
    suspend fun getLottery(lotteryId: String): Lottery? {
        val document = lotteries.document(lotteryId).get().await()
        return document.toObject(Lottery::class.java)?.apply { id = document.id }
    }

    /** Saves or updates [lottery] */
    suspend fun saveLottery(lottery: Lottery) {
        val docRef = if (lottery.id.isBlank()) lotteries.document() else lotteries.document(lottery.id)
        lottery.id = docRef.id
        docRef.set(lottery).await()
    }

    /** Records that [deviceId] declined the lottery with [lotteryId] (US 01.04.03) */
    suspend fun declineLottery(lotteryId: String, deviceId: String) {
        lotteries.document(lotteryId).update("declined", FieldValue.arrayUnion(deviceId)).await()
    }

    /**
     * Checks if a user still wants notifications from owners and lottery results (US 01.10.01).
     * Users who never saved a profile get them.
     *
     * @param deviceId the user's device ID
     * @return false if the user turned notifications off
     */
    suspend fun wantsNotifications(deviceId: String): Boolean = getUser(deviceId).notificationsEnabled

    /** Fetches every reservation for the campsite with [campsiteId] */
    suspend fun getReservationsForCampsite(campsiteId: String): List<Reservation> {
        val snapshot = reservations.whereEqualTo("campsiteId", campsiteId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Reservation::class.java)?.apply { id = doc.id }
        }
    }

    /** Fetches the reservation with [reservationId], or null if it doesn't exist */
    suspend fun getReservation(reservationId: String): Reservation? {
        val document = reservations.document(reservationId).get().await()
        return document.toObject(Reservation::class.java)?.apply { id = document.id }
    }

    /**
     * Fetches every reservation made by one user (US 01.06.01, US 01.06.02).
     *
     * @param userId the user's device ID
     * @return all of that user's reservations, with their IDs filled in
     */
    suspend fun getReservationsForUser(userId: String): List<Reservation> {
        val snapshot = reservations.whereEqualTo("userId", userId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Reservation::class.java)?.apply { id = doc.id }
        }
    }

    /** Saves a new [reservation] and gives it an ID (US 01.04.02) */
    suspend fun saveReservation(reservation: Reservation) {
        val docRef = if (reservation.id.isBlank()) reservations.document() else reservations.document(reservation.id)
        reservation.id = docRef.id
        docRef.set(reservation).await()
    }

    /**
     * Marks a reservation as cancelled, which frees its dates for other winners (US 01.07.01).
     *
     * @param reservationId the Firestore ID of the reservation to cancel
     */
    suspend fun cancelReservation(reservationId: String) {
        reservations.document(reservationId).update("status", "cancelled").await()
    }

    /**
     * Marks a reservation as rejected by the campsite owner, which frees its dates for other
     * winners (US 02.08.01).
     *
     * @param reservationId the Firestore ID of the reservation to reject
     */
    suspend fun rejectReservation(reservationId: String) {
        reservations.document(reservationId).update("status", "rejected").await()
    }

    /** Sends [message] to the user with [deviceId] as an in-app notification (US 01.05.01) */
    suspend fun sendNotification(deviceId: String, message: String) {
        val notification = hashMapOf(
            "userId" to deviceId,
            "message" to message,
            "sentAt" to System.currentTimeMillis(),
            "type" to "system"
        )
        notifications.add(notification).await()
    }

    /**
     * One in-app notification shown to a user.
     *
     * @property message The text of the notification
     * @property sentAt When it was sent, in milliseconds since 1970
     */
    data class UserNotification(
        val message: String = "",
        val sentAt: Long = 0L,
    )
    /**
     * Fetches in-app notifications for [deviceId], newest first.
     *
     * @param deviceId the user's device ID
     * @return the user's notifications, newest first
     */
    suspend fun getNotificationsForUser(deviceId: String): List<UserNotification> {
        val snapshot = notifications.whereEqualTo("userId", deviceId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val msg = doc.getString("message") ?: return@mapNotNull null
            val time = doc.getLong("sentAt") ?: 0L
            UserNotification(message = msg, sentAt = time)
        }.sortedByDescending { it.sentAt }
    }

    /**
     * Sends [message] from the campsite owner [ownerId] to the user with [deviceId], and also
     * saves who sent it and for which campsite, so sent notifications can be listed later
     * (US 02.10.01, US 02.10.02). It is saved with type "waitlist_notice", so the Alerts screen
     * shows it as a message from the owner instead of guessing from its words.
     */
    suspend fun sendOwnerNotification(
        deviceId: String,
        message: String,
        ownerId: String,
        campsiteId: String,
        sentAt: Long = System.currentTimeMillis(),
    ) {
        val notification = hashMapOf(
            "userId" to deviceId,
            "message" to message,
            "sentAt" to sentAt,
            "senderId" to ownerId,
            "campsiteId" to campsiteId,
            "type" to "waitlist_notice",
        )
        notifications.add(notification).await()
    }

    /**
     * Fetches every notification the campsite owner [ownerId] sent with [sendOwnerNotification],
     * one per entrant who got it (US 02.10.02).
     */
    suspend fun getNotificationsSentBy(ownerId: String): List<SentNotification> {
        val snapshot = notifications.whereEqualTo("senderId", ownerId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val text = doc.getString("message") ?: return@mapNotNull null
            SentNotification(
                userId = doc.getString("userId") ?: "",
                message = text,
                sentAt = doc.getLong("sentAt") ?: 0L,
                campsiteId = doc.getString("campsiteId") ?: "",
            )
        }
    }

    /**
     * Sends win/loss notifications to entrants based on [winnerUserIds] (US 01.03.01). Entrants who
     * turned notifications off are skipped (US 01.10.01).
     *
     * @param campsiteName the campsite named in the message
     * @param entrantUserIds everyone who was in the lottery
     * @param winnerUserIds the entrants who won
     * @param lotteryId the lottery that was drawn. When given, the notification is saved as a
     * "lottery_result" with this ID, so the Alerts screen can open date picking or decline it.
     * @param campsiteId the campsite, for a single-campsite lottery, or "" for a shared one
     * @return how many entrants were skipped because they turned notifications off
     */
    suspend fun sendLotteryOutcomeNotifications(
        campsiteName: String,
        entrantUserIds: List<String>,
        winnerUserIds: List<String>,
        lotteryId: String = "",
        campsiteId: String = "",
    ): Int {
        val distinctEntrants = entrantUserIds.distinct()
        val winnerSet = winnerUserIds.toSet()
        var skipped = 0

        for (userId in distinctEntrants) {
            if (!wantsNotifications(userId)) {
                skipped++
                continue
            }
            val message = if (userId in winnerSet) {
                "Congrats! You won the lottery for $campsiteName. Open Reservations to pick your dates."
            } else {
                "Sorry, you were not selected in the lottery for $campsiteName."
            }
            if (lotteryId.isBlank()) {
                sendNotification(deviceId = userId, message = message)
            } else {
                notifications.add(
                    hashMapOf(
                        "userId" to userId,
                        "message" to message,
                        "sentAt" to System.currentTimeMillis(),
                        "type" to "lottery_result",
                        "lotteryId" to lotteryId,
                        "campsiteId" to campsiteId,
                        "campsiteName" to campsiteName,
                    )
                ).await()
            }
        }
        return skipped
    }

    /**
     * Marks every notification sent to [userId] as read, so the Alerts screen stops showing them
     * as NEW and the bell on Home loses its dot.
     *
     * @param userId the user's device ID
     */
    suspend fun markNotificationsRead(userId: String) {
        val unread = notifications.whereEqualTo("userId", userId).get().await()
            .documents.filter { it.getBoolean("read") != true }
        /** a Firestore batch holds at most 500 writes */
        for (chunk in unread.chunked(400)) {
            val batch = FirebaseFirestore.getInstance().batch()
            chunk.forEach { batch.update(it.reference, "read", true) }
            batch.commit().await()
        }
    }

    /** Fetches all entrants for a specific campsite lottery */
    suspend fun getLotteryEntrants(campsiteId: String): List<LotteryEntrant> {
        val snapshot = campsites.document(campsiteId).collection("lottery").get().await()

        return snapshot.documents.map { doc ->
            LotteryEntrant(id = doc.id, campsiteId = campsiteId, userId = doc.getString("userId") ?: doc.id)
        }
    }

    /** Saves a lottery entrant under the campsite's lottery subcollection */
    suspend fun saveLotteryEntrant(entrant: LotteryEntrant) {
        val docRef = campsites.document(entrant.campsiteId).collection("lottery").document(entrant.userId)

        docRef.set(mapOf("userId" to entrant.userId, "joinedAt" to FieldValue.serverTimestamp())).await()

        entrant.id = docRef.id
    }

    /**
     * Checks if a user joined a campsite's lottery or has a reservation there.
     *
     * @param campsiteId the campsite's Firestore ID
     * @param userId the user's device ID
     * @return true if they entered or reserved it
     */
    private suspend fun isParticipant(campsiteId: String, userId: String): Boolean {
        if (isUserInLottery(campsiteId, userId)) return true
        return !reservations
            .whereEqualTo("campsiteId", campsiteId)
            .whereEqualTo("userId", userId)
            .get().await().isEmpty
    }

    /**
     * Saves a written review of a campsite (US 01.13.02). Each user has one review per campsite,
     * so posting again replaces it. Only people who entered or reserved the campsite can review it.
     *
     * @param campsiteId the campsite's Firestore ID
     * @param userId the reviewer's device ID
     * @param userName the name shown with the review
     * @param text the review, up to 1000 characters
     * @throws IllegalArgumentException if the text is blank or too long
     * @throws IllegalStateException if the user never entered or reserved the campsite
     */
    suspend fun postReview(campsiteId: String, userId: String, userName: String, text: String) {
        require(text.isNotBlank()) { "Review can't be empty" }
        require(text.length <= 1000) { "Review is too long" }
        check(isParticipant(campsiteId, userId)) {
            "Only guests who entered or reserved this campsite can review it"
        }
        campsites.document(campsiteId).collection("reviews").document(userId)
            .set(
                mapOf(
                    "userId" to userId,
                    "userName" to userName,
                    "text" to text.trim(),
                    "postedAt" to System.currentTimeMillis()
                )
            ).await()
    }

    /**
     * Fetches the written reviews of a campsite, newest first (US 01.13.02).
     *
     * @param campsiteId the campsite's Firestore ID
     * @return the reviews
     */
    suspend fun getReviews(campsiteId: String): List<Review> =
        campsites.document(campsiteId).collection("reviews").get().await()
            .documents.mapNotNull { it.toObject(Review::class.java) }
            .sortedByDescending { it.postedAt }

    /**
     * Sends a message from an entrant or guest to the campsite owner (US 01.14.01). It is saved as a
     * notification for the owner.
     *
     * @param senderId the sender's device ID
     * @param campsiteId the campsite the message is about
     * @param message the text to send
     * @throws IllegalArgumentException if the message is blank
     * @throws IllegalStateException if the campsite has no owner, the sender is the owner, or
     * the sender never entered or reserved the campsite
     */
    suspend fun sendMessageToOwner(senderId: String, campsiteId: String, message: String) {
        require(message.isNotBlank()) { "Message can't be empty" }

        val campsite = getCampsite(campsiteId)
        check(campsite != null && campsite.ownerId.isNotBlank()) { "This campsite has no owner" }
        check(campsite.ownerId != senderId) { "You can't message yourself" }
        check(isParticipant(campsiteId, senderId)) {
            "Only guests who entered or reserved this campsite can message the owner"
        }

        notifications.add(
            hashMapOf(
                "userId" to campsite.ownerId,
                "message" to message.trim(),
                "sentAt" to System.currentTimeMillis(),
                "senderId" to senderId,
                "campsiteId" to campsiteId,
                "campsiteName" to campsite.name,
                "type" to "entrant_message"
            )
        ).await()
    }

    /** Updates the number of winners for a campsite lottery */
    suspend fun updateNumberOfWinners(campsiteId: String, numberOfWinners: Int) {
        campsites.document(campsiteId).update("numberOfWinners", numberOfWinners).await()
    }

    /**
     * Sets the optional waitlist capacity. Null means unlimited. A capacity cannot be lowered
     * below the number of people already entered.
     */
    suspend fun updateLotteryCapacity(campsiteId: String, capacity: Int?) {
        require(capacity == null || capacity > 0) {
            "Lottery capacity must be greater than zero, or blank for unlimited."
        }

        val campsiteRef = campsites.document(campsiteId)
        val entrantsRef = campsiteRef.collection("lottery")
        val currentEntrants = entrantsRef.get().await().size()

        FirebaseFirestore.getInstance().runTransaction { transaction ->
            val campsiteSnapshot = transaction.get(campsiteRef)
            require(campsiteSnapshot.exists()) { "Campsite not found." }
            require(capacity == null || capacity >= currentEntrants) {
                "Capacity cannot be lower than the current waitlist size ($currentEntrants)."
            }

            transaction.update(campsiteRef, "lotteryCapacity", capacity)
        }.await()
    }

    /** Gets the campsite name and lottery winner count without loading date fields. */
    suspend fun getCampsiteLotteryDetails(campsiteId: String): Pair<String, Int>? {
        val document = campsites.document(campsiteId).get().await()

        if (!document.exists()) return null
        val name = document.getString("name") ?: ""
        val numberOfWinners = (document.getLong("numberOfWinners") ?: 0L).toInt()

        return Pair(name, numberOfWinners)
    }

    /** Fetches the campsites registered by the owner with [ownerId] (US 02.03.01) */
    suspend fun getCampsitesByOwner(ownerId: String): List<Campsite> {
        val snapshot = campsites.whereEqualTo("ownerId", ownerId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            try {
                doc.toCampsite()
            } catch (e: Exception) {
                null
            }
        }
    }

    /** Returns this user's saved rating (1-5) for the campsite, or null if they haven't rated it */
    suspend fun getUserRating(campsiteId: String, userId: String): Int? {
        val doc = campsites.document(campsiteId)
            .collection("ratings").document(userId)
            .get().await()
        return doc.getLong("rating")?.toInt()
    }

    /** Saves the user's [rating], then updates the campsite's average. Returns the new average. */
    suspend fun rateCampsite(campsiteId: String, userId: String, rating: Int): Double {
        val campsiteRef = campsites.document(campsiteId)
        val ratingsRef = campsiteRef.collection("ratings")

        /** saves the user's rating, replacing any old one */
        ratingsRef.document(userId)
            .set(mapOf("userId" to userId, "rating" to rating, "ratedAt" to FieldValue.serverTimestamp()))
            .await()

        /** averages all the ratings, rounded to one decimal place */
        val all = ratingsRef.get().await().documents.mapNotNull { it.getLong("rating") }
        val average = Math.round(all.average() * 10) / 10.0

        /** saves the new average */
        campsiteRef.set(mapOf("rating" to average), SetOptions.merge()).await()
        return average
    }

    /** Creates a shared [lottery] covering multiple campsites (#69) */
    suspend fun createSharedLottery(lottery: Lottery): String {
        require(lottery.campsiteIds.distinct().size >= 2) {
            "A shared lottery must include at least two campsites."
        }
        val cleanLottery = lottery.copy(campsiteIds = lottery.campsiteIds.distinct())
        saveLottery(cleanLottery)
        return cleanLottery.id
    }

    /**
     * Tells the other owners whose campsites were put in a shared lottery (US 02.04.08), so a
     * campsite isn't added without its owner knowing. Owners who turned notifications off
     * (US 01.10.01) aren't sent one.
     *
     * @param lottery the shared lottery that was created
     * @param creatorId the device ID of the owner who made it
     * @return how many other owners were notified
     */
    suspend fun notifyOwnersOfSharedLottery(lottery: Lottery, creatorId: String): Int {
        val otherCampsites = lottery.campsiteIds.distinct()
            .mapNotNull { getCampsite(it) }
            .filter { it.ownerId.isNotBlank() && it.ownerId != creatorId }
        var notified = 0
        for ((otherOwnerId, theirCampsites) in otherCampsites.groupBy { it.ownerId }) {
            if (!wantsNotifications(otherOwnerId)) continue
            val names = theirCampsites.joinToString(", ") { it.name }
            notifications.add(
                hashMapOf(
                    "userId" to otherOwnerId,
                    "message" to "$names was added to the shared lottery \"${lottery.title}\" by another owner.",
                    "sentAt" to System.currentTimeMillis(),
                    "senderId" to creatorId,
                    "campsiteId" to theirCampsites.first().id,
                    "campsiteName" to theirCampsites.first().name,
                    "type" to "shared_lottery"
                )
            ).await()
            notified++
        }
        return notified
    }

    /** Fetches all lotteries that include [campsiteId] */
    suspend fun getLotteriesForCampsite(campsiteId: String): List<Lottery> {
        val snapshot = lotteries.whereArrayContains("campsiteIds", campsiteId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Lottery::class.java)?.apply { id = doc.id }
        }
    }

    /** Fetches all shared lotteries that include any of [campsiteIds] (#69) */
    suspend fun getSharedLotteriesForCampsites(campsiteIds: List<String>): List<Lottery> {
        val found = mutableMapOf<String, Lottery>()
        for (siteId in campsiteIds.distinct()) {
            for (lottery in getLotteriesForCampsite(siteId)) {
                if (lottery.hasMultipleCampsites()) {
                    found[lottery.id] = lottery
                }
            }
        }
        return found.values.toList()
    }

    /** Draws up to [winnerCount] winners from all entrants across [lottery]'s campsites (#69) */
    suspend fun drawSharedLotteryWinners(lottery: Lottery, winnerCount: Int): List<String> {
        val entrantIds = lottery.campsiteIds
            .flatMap { siteId -> getLotteryEntrants(siteId).map { it.userId } }
            .filter { it.isNotBlank() }
            .distinct()

        val pickedWinners = entrantIds.shuffled().take(winnerCount.coerceAtLeast(1))
        lotteries.document(lottery.id).update("winners", pickedWinners).await()

        sendLotteryOutcomeNotifications(
            campsiteName = lottery.title.ifBlank { "shared lottery" },
            entrantUserIds = entrantIds,
            winnerUserIds = pickedWinners,
            lotteryId = lottery.id,
        )
        return pickedWinners
    }

    /**
     * Fetches every lottery [deviceId] won and hasn't declined, single-campsite or shared, so
     * winners can pick their dates in Reservations (US 01.04.01, #69).
     *
     * @param deviceId the user's device ID
     * @return the lotteries they won
     */
    suspend fun getWonLotteriesForUser(deviceId: String): List<Lottery> {
        val snapshot = lotteries.whereArrayContains("winners", deviceId).get().await()
        return snapshot.documents
            .mapNotNull { doc -> doc.toObject(Lottery::class.java)?.apply { id = doc.id } }
            .filter { it.isWinner(deviceId) }
    }


    /**
     * Fetches every star rating (US 03.09.01) and written review (US 03.10.01) across all
     * campsites, for admin moderation.
     *
     * @return the ratings and reviews, each marked as written or not
     */
    suspend fun getAllCampsiteReviews(): List<CampsiteReview> {
        val allSites = campsites.get().await()
        val results = mutableListOf<CampsiteReview>()

        for (siteDoc in allSites.documents) {
            val siteName = siteDoc.getString("name") ?: ""
            val ratingsSnapshot = siteDoc.reference.collection("ratings").get().await()
            for (ratingDoc in ratingsSnapshot.documents) {
                val stars = ratingDoc.getLong("rating")?.toInt() ?: 0
                val userId = ratingDoc.getString("userId") ?: ratingDoc.id
                val comment = ratingDoc.getString("comment")
                    ?: ratingDoc.getString("review")
                    ?: ""
                results.add(
                    CampsiteReview(
                        id = ratingDoc.id,
                        campsiteId = siteDoc.id,
                        campsiteName = siteName,
                        userId = userId,
                        rating = stars,
                        comment = comment,
                    )
                )
            }
            val reviewsSnapshot = siteDoc.reference.collection("reviews").get().await()
            for (reviewDoc in reviewsSnapshot.documents) {
                results.add(
                    CampsiteReview(
                        id = reviewDoc.id,
                        campsiteId = siteDoc.id,
                        campsiteName = siteName,
                        userId = reviewDoc.getString("userId") ?: reviewDoc.id,
                        comment = reviewDoc.getString("text") ?: "",
                        written = true,
                    )
                )
            }
        }
        return results
    }

    /**
     * Deletes a written review that violates app policy (US 03.10.01). The star rating stays.
     *
     * @param campsiteId the campsite's Firestore ID
     * @param userId the device ID of the user who wrote the review
     */
    suspend fun deleteWrittenReview(campsiteId: String, userId: String) {
        campsites.document(campsiteId).collection("reviews").document(userId).delete().await()
    }

    /**
     * Deletes a star rating that violates app policy and recalculates the campsite's average
     * rating (US 03.09.01).
     *
     * @param campsiteId the campsite's Firestore ID
     * @param userId the device ID of the user who gave the rating
     * @return the campsite's new average rating, 0.0 if no ratings are left
     */
    suspend fun deleteCampsiteReview(campsiteId: String, userId: String): Double {
        val campsiteRef = campsites.document(campsiteId)
        val ratingsRef = campsiteRef.collection("ratings")

        ratingsRef.document(userId).delete().await()

        val remaining = ratingsRef.get().await().documents.mapNotNull { it.getLong("rating") }
        val newAverage = if (remaining.isEmpty()) {
            0.0
        } else {
            Math.round(remaining.average() * 10) / 10.0
        }

        campsiteRef.set(mapOf("rating" to newAverage), SetOptions.merge()).await()
        return newAverage
    }
    /**
     * Adds a user to a campsite's lottery (US 01.01.06).
     * Rejects if the user owns the campsite, the lottery has already been drawn, its registration
     * period hasn't started yet (US 02.04.03), or its deadline to join has passed.
     *
     * @param campsiteId the campsite's Firestore ID
     * @param userId the user's device ID
     * @throws IllegalArgumentException if the user can't join
     */
    suspend fun joinLottery(campsiteId: String, userId: String) {
        val site = getCampsite(campsiteId)
        require(site != null) { "Campsite not found." }
        require(site.ownerId != userId) {
            "Owners cannot join their own campsite's lottery."
        }
        require(!hasLotteryBeenDrawn(campsiteId)) {
            "This lottery has already been drawn."
        }
        require(site.lotteryOpens?.let { LocalDate.now().isBefore(it) } != true) {
            "Registration for this lottery opens on ${site.lotteryOpens}."
        }
        require(site.lotteryDeadline?.let { LocalDate.now().isAfter(it) } != true) {
            "Registration for this lottery is closed."
        }

        /** the transaction stops two people taking the last spot at the same time (US 02.04.06) */
        val campsiteRef = campsites.document(campsiteId)
        val entrantsRef = campsiteRef.collection("lottery")
        val entrantRef = entrantsRef.document(userId)
        val currentEntrants = entrantsRef.get().await().size()

        FirebaseFirestore.getInstance().runTransaction { transaction ->
            val campsiteSnapshot = transaction.get(campsiteRef)
            val existingEntry = transaction.get(entrantRef)

            if (existingEntry.exists()) {
                return@runTransaction false
            }

            val capacity = campsiteSnapshot.getLong("lotteryCapacity")?.toInt()

            if (capacity != null && currentEntrants >= capacity) {
                throw IllegalStateException("This lottery waitlist is full.")
            }

            transaction.set(
                entrantRef,
                mapOf(
                    "userId" to userId,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            true
        }.await()
    }

    /**
     * Checks if winners have already been drawn for a campsite, in its own lottery (by the owner
     * or automatically) or in a shared lottery that includes it.
     *
     * @param campsiteId the campsite's Firestore ID
     * @return true if it has been drawn
     */
    suspend fun hasLotteryBeenDrawn(campsiteId: String): Boolean {
        if (getCampsite(campsiteId)?.lotteryResolved == true) return true
        if (getLottery(campsiteId)?.hasBeenDrawn() == true) return true
        return getLotteriesForCampsite(campsiteId).any { it.hasBeenDrawn() }
    }

    /**
     * Checks if a user has joined a campsite's lottery (US 01.01.06).
     *
     * @param campsiteId the campsite's Firestore ID
     * @param userId the user's device ID
     * @return true if the user is in the lottery
     */
    suspend fun isUserInLottery(campsiteId: String, userId: String): Boolean =
        campsites.document(campsiteId)
            .collection("lottery").document(userId)
            .get().await().exists()

    /**
     * Takes a user out of a campsite's lottery (US 01.01.06).
     *
     * @param campsiteId the campsite's Firestore ID
     * @param userId the user's device ID
     */
    suspend fun leaveLottery(campsiteId: String, userId: String) {
        campsites.document(campsiteId)
            .collection("lottery").document(userId)
            .delete().await()
    }

    /**
     * Fetches the device IDs of everyone in a campsite's lottery.
     *
     * @param campsiteId the campsite's Firestore ID
     * @return the entrants' device IDs
     */
    suspend fun getLotteryEntrantIds(campsiteId: String): List<String> =
        campsites.document(campsiteId).collection("lottery").get().await()
            .documents.map { it.id }

    /**
     * Sets the last day people can join a campsite's lottery (US 02.05.01).
     *
     * @param campsiteId the campsite's Firestore ID
     * @param deadline the last day to join
     */
    suspend fun updateLotteryDeadline(campsiteId: String, deadline: LocalDate) {
        campsites.document(campsiteId).update("lotteryDeadline", deadline.toString()).await()
    }

    /**
     * Sets the first day people can join a campsite's lottery, the start of its registration
     * period (US 02.04.03).
     *
     * @param campsiteId the campsite's Firestore ID
     * @param opens the first day to join
     */
    suspend fun updateLotteryOpens(campsiteId: String, opens: LocalDate) {
        campsites.document(campsiteId).update("lotteryOpens", opens.toString()).await()
    }

    /**
     * Marks a campsite's lottery as drawn, so nobody else can join and it isn't drawn again.
     *
     * @param campsiteId the campsite's Firestore ID
     * @param winners the device IDs that won
     */
    suspend fun markLotteryResolved(campsiteId: String, winners: List<String>) {
        campsites.document(campsiteId)
            .set(mapOf("lotteryResolved" to true, "winners" to winners), SetOptions.merge()).await()
    }

    /**
     * Fetches every notification ever sent, newest first, for the admin logs (US 03.08.01,
     * US 03.12.01).
     *
     * @return one log entry per notification
     */
    suspend fun getAllNotificationLogs(): List<NotificationLog> =
        notifications.get().await().documents.map { doc ->
            NotificationLog(
                id = doc.id,
                recipientId = doc.getString("userId") ?: "",
                senderId = doc.getString("senderId") ?: "",
                message = doc.getString("message") ?: "",
                sentAt = doc.getLong("sentAt") ?: 0L,
                campsiteId = doc.getString("campsiteId") ?: "",
                campsiteName = doc.getString("campsiteName") ?: "",
                type = doc.getString("type") ?: "system"
            )
        }.sortedByDescending { it.sentAt }

    /**
     * Draws winners automatically once the lottery deadline has passed (US 02.05.01). It runs in a
     * transaction so two phones opening the campsite at once can't both draw. The winners are
     * also saved as a lottery, so they can pick their dates in Reservations. Entrants who turned
     * notifications off (US 01.10.01) still win or lose, but aren't sent a notification.
     *
     * @param campsiteId the campsite's Firestore ID
     * @return true only if this call did the draw
     */
    suspend fun resolveLotteryIfDue(campsiteId: String): Boolean {
        return resolveLotteryIfDueInternal(campsiteId)
    }

    /**
     * Draws every lottery in [campsiteList] whose last day to join has passed and that hasn't
     * been drawn yet (US 02.05.01). Home calls this each time it opens, so draws don't wait for
     * someone to open that campsite. A campsite that fails to draw is skipped.
     *
     * @param campsiteList the campsites to check, usually every campsite
     * @param today the date to compare the deadlines with
     * @return how many lotteries this call drew
     */
    suspend fun resolveDueLotteries(campsiteList: List<Campsite>, today: LocalDate = LocalDate.now()): Int =
        campsiteList.filter { it.isDrawDue(today) }
            .count { runCatching { resolveLotteryIfDueInternal(it.id) }.getOrDefault(false) }

    /**
     * Does the work of [resolveLotteryIfDue].
     *
     * @param campsiteId the campsite's Firestore ID
     * @return true only if this call did the draw
     */
    private suspend fun resolveLotteryIfDueInternal(campsiteId: String): Boolean {
        val campRef = campsites.document(campsiteId)
        val lotteryRef = lotteries.document(campsiteId)
        val entrantIds = getLotteryEntrantIds(campsiteId)
        /** looked up before the transaction, since a transaction can't wait on other reads */
        val optedOut = entrantIds.filter { id ->
            !runCatching { wantsNotifications(id) }.getOrDefault(true)
        }.toSet()

        return FirebaseFirestore.getInstance().runTransaction { tx ->
            val camp = tx.get(campRef)
            val alreadyDrawn = (tx.get(lotteryRef).get("winners") as? List<*>)?.isNotEmpty() == true
            val deadline = camp.getString("lotteryDeadline")
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val resolved = camp.getBoolean("lotteryResolved") ?: false

            /** no deadline set, still open, or it was already drawn (here, by the owner, or by another phone) */
            if (!camp.exists() || resolved || alreadyDrawn || deadline == null || !LocalDate.now().isAfter(deadline)) {
                return@runTransaction false
            }

            val site = camp.toCampsite()
            val winners = Lottery.pickWinners(entrantIds, site.numberOfWinners)

            tx.update(campRef, mapOf("lotteryResolved" to true, "winners" to winners))
            tx.set(lotteryRef, Lottery.forCampsite(site, winners, LocalDate.now()))

            /** one notification per entrant, saved together with the draw */
            entrantIds.filter { it !in optedOut }.forEach { id ->
                val msg = if (id in winners) {
                    "Congrats! You won the lottery for ${site.name}. Open Reservations to pick your dates."
                } else {
                    "Sorry, you were not selected in the lottery for ${site.name}."
                }
                tx.set(notifications.document(), hashMapOf(
                    "userId" to id,
                    "message" to msg,
                    "sentAt" to System.currentTimeMillis(),
                    "campsiteId" to campRef.id,
                    "campsiteName" to site.name,
                    "type" to "lottery_result"
                ))
            }
            true
        }.await()
    }
}
