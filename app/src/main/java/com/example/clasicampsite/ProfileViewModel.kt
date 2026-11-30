/**
 * Purpose: Holds what Profile screen shows and talks to database. Loads user for
 * this device, saves their details, notification and color blind settings and deletes their profile
 * Also counts how many trips the user has booked, for the header.
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-25: Admin roles and View as (AI_Usage.md Claude #17)
 * - Claude (Anthropic), 2026-11-27: Colour blind mode (WOW factor) (AI_Usage.md Claude #23)
 * - Claude (Anthropic), 2026-11-29: Profile and admin screen redesign (AI_Usage.md Claude #30)
 */
package com.example.clasicampsite

import android.annotation.SuppressLint
import android.app.Application
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.User
import kotlinx.coroutines.launch
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream

/** Holds Profile screen's data. */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    /** the Firestore helper this ViewModel loads and saves through */
    private val database = DatabaseController()

    /** This device's ID */
    @SuppressLint("HardwareIds")
    val deviceId: String = Settings.Secure.getString(application.contentResolver, Settings.Secure.ANDROID_ID)

    /** the name typed into the profile */
    var name by mutableStateOf("")
    /** the email typed into the profile */
    var email by mutableStateOf("")
    /** the optional phone number typed into the profile */
    var phone by mutableStateOf("")
    /** false when the user opted out of notifications (US 01.10.01) */
    var notificationsEnabled by mutableStateOf(true)
    /** the profile picture as Base64 text, empty when there is none */
    var profileImage by mutableStateOf("")
    /** result of the last save or delete, shown under the form */
    var message by mutableStateOf("")
    /** true once the first load from Firestore has finished */
    var loaded by mutableStateOf(false)

    /** Whether this user is an admin. Only shown, never edited here (set in Firebase). */
    var admin by mutableStateOf(false)
        private set

    /** How many active reservations this user has, shown as "trips booked" in the header. */
    var tripCount by mutableStateOf(0)
        private set

    init {
        viewModelScope.launch {
            try {
                val user = database.getUser(deviceId)
                name = user.name
                email = user.email
                phone = user.phone
                notificationsEnabled = user.notificationsEnabled
                profileImage = user.profileImage
                admin = user.admin
                ColorBlindMode.mode = user.colorMode
            } catch (e: Exception) {
                message = "Couldn't load your profile"
            }
            loaded = true
            /** separate try, so a failed count doesn't stop the profile from loading */
            try {
                tripCount = database.getReservationsForUser(deviceId).count { it.status == "active" }
            } catch (e: Exception) {
                tripCount = 0
            }
        }
    }

    /** Checks details and saves them if valid */
    fun save() {
        val user = User(
            id = deviceId,
            name = name.trim(),
            email = email.trim(),
            phone = phone.trim(),
            notificationsEnabled = notificationsEnabled,
            profileImage = profileImage,
            admin = admin,
            colorMode = ColorBlindMode.mode,
        )
        val error = user.errorMessage()
        if (error != null) {
            message = error
            return
        }
        viewModelScope.launch {
            try {
                database.saveUser(user)
                message = "Profile saved"
            } catch (e: Exception) {
                message = "Couldn't save your profile"
            }
        }
    }

    /**
     * Switches the color blind mode right away and saves it, so it stays picked after leaving Profile.
     *
     * @param mode the mode to use: "regular", "protanopia", "deuteranopia" or "tritanopia"
     */
    fun setColorMode(mode: String) {
        ColorBlindMode.mode = mode
        viewModelScope.launch {
            try {
                database.saveColorMode(deviceId, mode)
            } catch (e: Exception) {
                message = "Couldn't save color blind mode"
            }
        }
    }

    /**
     * Shrinks the picture at [uri] to 300 pixels wide and stores it as text, so it can be saved
     * in Firestore with the rest of the profile when Save changes is pressed.
     *
     * @param uri the picture the user picked
     */
    fun setImage(uri: Uri) {
        val input = getApplication<Application>().contentResolver.openInputStream(uri) ?: return
        val original = BitmapFactory.decodeStream(input)
        input.close()
        if (original == null) return

        val height = original.height * 300 / original.width
        val small = Bitmap.createScaledBitmap(original, 300, height, true)
        val bytes = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, 70, bytes)
        profileImage = Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Deletes device's profile, then runs [onDeleted]
     *
     * @param onDeleted called after the profile is deleted
     */
    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            try {
                database.deleteUser(deviceId)
                onDeleted()
            } catch (e: Exception) {
                message = "Couldn't delete your profile"
            }
        }
    }
}