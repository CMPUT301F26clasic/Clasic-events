/**
 * Purpose: Holds the admin's list of uploaded images, both profile pictures and campsite promo
 * images, and removes ones that break the app policy (US 03.06.01, US 03.03.01).
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-26: Removing owners and admin images (AI_Usage.md Claude #18)
 */
package com.example.clasicampsite

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.UploadedImage
import kotlinx.coroutines.launch

/** Holds admin images screen's data. */
class AdminImagesViewModel : ViewModel() {

    /** the Firestore helper this ViewModel loads and saves through */
    private val database = DatabaseController()

    /** every uploaded profile picture and campsite promo image */
    var images by mutableStateOf(listOf<UploadedImage>())
    /** error or status text shown on the screen, empty when there is none */
    var message by mutableStateOf("")
    /** true once the first load from Firestore has finished */
    var loaded by mutableStateOf(false)

    init {
        viewModelScope.launch {
            try {
                images = UploadedImage.gather(database.getAllUsers(), database.getCampsites())
            } catch (e: Exception) {
                message = "Couldn't load images"
            }
            loaded = true
        }
    }

    /**
     * Removes [image] and takes it off the list. The user's profile or the campsite stays.
     *
     * @param image the profile picture or promo image to remove
     */
    fun removeImage(image: UploadedImage) {
        viewModelScope.launch {
            try {
                if (image.isCampsite) {
                    database.removeCampsiteImage(image.ownerId)
                } else {
                    database.removeProfileImage(image.ownerId)
                }
                images = images.filter { it.key != image.key }
                message = "Image removed"
            } catch (e: Exception) {
                message = "Couldn't remove image"
            }
        }
    }
}
