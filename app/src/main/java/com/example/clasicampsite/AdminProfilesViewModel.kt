/**
 * Purpose: Holds admin's list of every profile and removes profiles that break the app policy.
 * Also knows how many campsites each user owns, and removing a user removes those too (US 03.07.01).
 * Outstanding issues: Removing a profile does not yet remove that user's waiting list entries or
 * reservations.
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
import com.example.clasicampsite.model.User
import kotlinx.coroutines.launch

/** Holds admin profiles screen's data. */
class AdminProfilesViewModel : ViewModel() {

    /** the Firestore helper this ViewModel loads and saves through */
    private val database = DatabaseController()

    /** every saved profile, shown to the admin */
    var users by mutableStateOf(listOf<User>())
    /** owner's device ID -> how many campsites they own */
    var campsiteCounts by mutableStateOf(mapOf<String, Int>())
    /** error or status text shown on the screen, empty when there is none */
    var message by mutableStateOf("")
    /** true once the first load from Firestore has finished */
    var loaded by mutableStateOf(false)

    init {
        viewModelScope.launch {
            try {
                users = database.getAllUsers()
                campsiteCounts = database.getAllCampsites().groupingBy { it.ownerId }.eachCount()
            } catch (e: Exception) {
                message = "Couldn't load profiles"
            }
            loaded = true
        }
    }

    /**
     * Deletes [user]'s profile and every campsite they own, then takes them off the list
     *
     * @param user the profile to delete
     */
    fun remove(user: User) {
        viewModelScope.launch {
            try {
                database.deleteCampsitesByOwner(user.id)
                database.deleteUser(user.id)
                users = users.filter { it.id != user.id }
                message = "Profile removed"
            } catch (e: Exception) {
                message = "Couldn't remove profile"
            }
        }
    }
}