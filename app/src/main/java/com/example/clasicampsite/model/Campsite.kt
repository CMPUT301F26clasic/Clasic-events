/**
 * Purpose: Represents a campsite and stores the information needed to display and manage it,
 * including its lottery details and optional waitlist capacity (US 02.04.06, US 02.04.07).
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-24: Campsite photo and map location (AI_Usage.md Claude #15)
 * - ChatGPT (OpenAI), 2026-11-28: Asked ChatGPT to help owners update their campsite lottery
 *   listing and optionally set a maximum waitlist capacity, including help with tests (AI_Usage.md
 *   ChatGPT #2)
 */
package com.example.clasicampsite.model

import java.net.URLEncoder
import java.time.LocalDate

/**
 * Represents a campsite.
 *
 * @property id Unique document ID in Firestore
 * @property ownerId Device ID of the campsite owner who registered it
 * @property name Display name of the campsite
 * @property location Physical location / address of the campsite
 * @property description Amenities and other details written by the owner
 * @property maxOccupancy Maximum number of guests allowed
 * @property pricePerNight Price for one night, in dollars
 * @property tags Short labels such as "lakeside" or "pet friendly"
 * @property rating Average rating (e.g., 0.0 to 5.0)
 * @property availableFrom Start date of availability
 * @property availableTo End date of availability
 * @property numberOfWinners How many entrants the lottery picks
 * @property image Optional promo picture, shrunk and stored as Base64 text, or "" for none
 * @property latitude Map location latitude, or null if the owner hasn't set one
 * @property longitude Map location longitude, or null if the owner hasn't set one
 * @property lotteryDeadline Last day people can join the lottery, or null if there is none
 * @property lotteryResolved True once winners have been drawn automatically (US 02.05.01)
 * @property winners Device IDs of the entrants who won the automatic draw
 * @property lotteryCapacity Most entrants the waitlist can hold, or null for no limit (US 02.03.01)
 * @property lotteryOpens First day people can join the lottery, or null to open right away
 * (US 02.04.03)
 * @property rules The owner's own rules and cancellation policy, one per line, or "" for none
 * (US 02.11.01)
 */
data class Campsite(
    var id: String = "",
    var name: String = "",
    var location: String = "",
    var maxOccupancy: Int = 0,
    var rating: Double = 0.0,
    val availableFrom: LocalDate = LocalDate.of(1970, 1, 1),
    val availableTo: LocalDate = LocalDate.of(1970, 1, 1),
    var numberOfWinners: Int = 0,
    /** Owner fields (US 02.01.02) go last so code that builds a Campsite by position still works. */
    var ownerId: String = "",
    var description: String = "",
    var pricePerNight: Double = 0.0,
    var tags: List<String> = emptyList(),
    var image: String = "",
    var latitude: Double? = null,
    var longitude: Double? = null,
    var lotteryDeadline: LocalDate? = null,
    var lotteryResolved: Boolean = false,
    var winners: List<String> = emptyList(),
    var lotteryCapacity: Int? = null,
    var lotteryOpens: LocalDate? = null,
    var rules: String = ""
) {
    /**
     * Checks if people can join the lottery on [today]: the registration period has started and
     * the last day to join hasn't passed (US 02.04.03).
     *
     * @param today the date to check
     * @return true if the lottery is open for joining
     */
    fun isLotteryOpen(today: LocalDate): Boolean {
        val opens = lotteryOpens
        val deadline = lotteryDeadline
        if (opens != null && today.isBefore(opens)) return false
        if (deadline != null && today.isAfter(deadline)) return false
        return true
    }

    /**
     * Checks if the lottery should be drawn automatically on [today]: its last day to join has
     * passed and it hasn't been drawn yet (US 02.05.01).
     *
     * @param today the date to check
     * @return true if the automatic draw is due
     */
    fun isDrawDue(today: LocalDate): Boolean {
        val deadline = lotteryDeadline ?: return false
        return !lotteryResolved && today.isAfter(deadline)
    }

    /**
     * Builds a map link that opens the campsite's location in a maps app, with its name as the
     * pin label (geolocation feature, US 02.01.02).
     *
     * @return a "geo:" link, or null if the owner hasn't set a map location
     */
    fun mapLink(): String? {
        val lat = latitude ?: return null
        val lng = longitude ?: return null
        val label = URLEncoder.encode(name.ifBlank { "Campsite" }, "UTF-8").replace("+", "%20")
        return "geo:$lat,$lng?q=$lat,$lng($label)"
    }

    /**
     * Builds a Google Maps web link for the campsite's location, used when the phone has no maps
     * app.
     *
     * @return the web link, or null if the owner hasn't set a map location
     */
    fun webMapLink(): String? {
        val lat = latitude ?: return null
        val lng = longitude ?: return null
        return "https://www.google.com/maps/search/?api=1&query=$lat,$lng"
    }
}

/**
 * The filters picked on the campsite list (US 01.01.02).
 *
 * @property location Text the campsite location must contain, or "" for any
 * @property guests Number of guests the campsite must fit, or null for any
 * @property startDate First night of the stay, or null
 * @property endDate Last night of the stay, or null
 */
data class CampsiteFilter(
    val location: String = "",
    val guests: Int? = null,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null
) {
    val activeCount: Int
        get() = listOf(
            location.isNotBlank(),
            guests != null,
            startDate != null,
            endDate != null
        ).count { it }
}

