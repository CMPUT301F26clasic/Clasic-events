/**
 * Purpose: Checks that the app can write to and read from Firestore (setup task #49). This isn't
 * a user story itself, but every story that saves data depends on it, starting with saving a
 * profile under the device ID (US 01.07.03, US 01.09.01).
 * Outstanding issues: Uses the live database (collection "connectionTest"), so it needs an
 * internet connection and Firestore rules that allow reads and writes.
 */
package com.example.clasicampsite

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Tests that the Firebase setup works on a real device or emulator (setup #49). */
@RunWith(AndroidJUnit4::class)
class FirestoreConnectionTest {

    /**
     * Setup #49 (needed by US 01.07.03, US 01.09.01): writes a timestamp to Firestore, reads it
     * back from the server, and checks it matches.
     */
    @Test
    fun writeThenReadBackFromServer() = runBlocking {
        val doc = FirebaseFirestore.getInstance()
            .collection("connectionTest")
            .document("ping")
        val sentAt = System.currentTimeMillis()

        withTimeout(15_000) {
            doc.set(mapOf("sentAtMillis" to sentAt)).await()
            val saved = doc.get(Source.SERVER).await().getLong("sentAtMillis")
            assertEquals(sentAt, saved)
        }
    }
}