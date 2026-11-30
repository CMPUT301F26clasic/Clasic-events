/**
 * Purpose: Holds the admin's list of every campsite.
 * Outstanding issues: Anyone can open this screen for now. It should only show for admins once
 * roles are added.
 */

/**
 * The following campsite removal logic and confirmation dialog are from Google, Gemini,
 * "Add ability for admin to remove campsites (#39)", 2026-11-30
 */
package com.example.clasicampsite

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.model.Campsite
import kotlinx.coroutines.launch

/** Holds admin campsites screen's data. */
class AdminCampsitesViewModel : ViewModel() {

    /** the Firestore helper this ViewModel loads and saves through */
    private val database = DatabaseController()

    /** every campsite in the app, shown to the admin */
    var campsites by mutableStateOf(listOf<Campsite>())
    /** error or status text shown on the screen, empty when there is none */
    var message by mutableStateOf("")
    /** true once the first load from Firestore has finished */
    var loaded by mutableStateOf(false)

    init {
        viewModelScope.launch {
            try {
                campsites = database.getAllCampsites()
            } catch (e: Exception) {
                message = "Couldn't load campsites"
            }
            loaded = true
        }
    }

    /**
     * Deletes [campsite] from Firestore and takes it off the list.
     *
     * @param campsite the campsite to delete
     */
    fun removeCampsite(campsite: Campsite) {
        viewModelScope.launch {
            try {
                database.deleteCampsite(campsite.id)
                campsites = campsites.filter { it.id != campsite.id }
                message = "Campsite removed"
            } catch (e: Exception) {
                message = "Couldn't remove campsite"
            }
        }
    }
}