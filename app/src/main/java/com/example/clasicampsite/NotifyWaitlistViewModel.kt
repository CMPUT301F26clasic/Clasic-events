/**
 * Purpose: Loads a campsite's lottery waitlist and sends the owner's notification to
 * everyone on it who hasn't turned notifications off (US 02.10.01).
 * Outstanding issues: Sends notifications one at a time, so a very long waitlist takes
 * a few seconds.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-27: Owner notifies the waitlist (AI_Usage.md Claude #22)
 */
package com.example.clasicampsite

import android.app.Application
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.WaitlistNotice
import kotlinx.coroutines.launch

/** Holds what the Notify Waitlist screen needs, so it survives screen rotations. */
class NotifyWaitlistViewModel(application: Application) : AndroidViewModel(application) {

    /** the Firestore helper this ViewModel loads and saves through */
    private val database = DatabaseController()

    /** The phone's ID, used as the owner ID */
    val deviceId: String = Settings.Secure.getString(application.contentResolver, Settings.Secure.ANDROID_ID)

    /** name of the campsite whose waitlist is being notified */
    var campsiteName by mutableStateOf("")
    /** Device IDs of everyone on this campsite's waitlist */
    var waitlistUserIds by mutableStateOf<List<String>>(emptyList())
    /** the message the owner is typing */
    var message by mutableStateOf("")
    /** result shown after sending, such as how many entrants got it, or an error */
    var status by mutableStateOf("")
    /** true once the first load from Firestore has finished */
    var loaded by mutableStateOf(false)
    /** true while the notifications are being sent, so Send can be disabled */
    var sending by mutableStateOf(false)
    /** Only the phone that registered the campsite can notify its waitlist */
    var isOwner by mutableStateOf(false)

    /** Firestore ID of the campsite whose waitlist is loaded */
    private var campsiteId = ""
    /** true after start() has run once, so the waitlist is not reloaded */
    private var started = false

    /**
     * Runs once when the screen opens: loads the campsite and its waitlist.
     *
     * @param campsiteId the campsite whose waitlist to load
     */
    fun start(campsiteId: String) {
        if (started) return
        started = true
        this.campsiteId = campsiteId
        viewModelScope.launch {
            try {
                val campsite = database.getCampsite(campsiteId)
                if (campsite == null) {
                    status = "Campsite not found"
                } else {
                    campsiteName = campsite.name
                    isOwner = campsite.ownerId == deviceId
                    if (!isOwner) status = "Only the campsite's owner can notify its waitlist"
                    waitlistUserIds = database.getLotteryEntrants(campsiteId)
                        .map { it.userId }
                        .filter { it.isNotBlank() }
                        .distinct()
                }
            } catch (e: Exception) {
                status = "Couldn't load the waitlist"
            }
            loaded = true
        }
    }

    /**
     * Checks the message, then sends it to everyone on the waitlist except people who
     * turned notifications off. Shows how many it was sent to.
     */
    fun send() {
        if (sending || !isOwner) return
        val notice = WaitlistNotice(campsiteName, message)
        val error = notice.errorMessage(waitlistUserIds.size)
        if (error != null) {
            status = error
            return
        }
        sending = true
        status = ""
        viewModelScope.launch {
            try {
                val optedOut = waitlistUserIds.filter { !database.getUser(it).notificationsEnabled }.toSet()
                val recipients = WaitlistNotice.recipients(waitlistUserIds, optedOut)
                /**
                 * One send time for everyone, so Sent Notifications (US 02.10.02) shows it as one send.
                 */
                val sentAt = System.currentTimeMillis()
                for (userId in recipients) {
                    database.sendOwnerNotification(userId, notice.fullText(), deviceId, campsiteId, sentAt)
                }
                status = WaitlistNotice.sentSummary(recipients.size, optedOut.size)
                if (recipients.isNotEmpty()) message = ""
            } catch (e: Exception) {
                status = "Couldn't send the notification"
            }
            sending = false
        }
    }
}
