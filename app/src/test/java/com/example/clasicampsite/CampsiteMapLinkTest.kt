/**
 * Purpose: Unit tests for the map links that let entrants see a campsite's location on a map
 * (geolocation feature, US 02.01.02).
 * Outstanding issues: None known.
 */
package com.example.clasicampsite

import com.example.clasicampsite.model.Campsite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Tests Campsite.mapLink and Campsite.webMapLink. */
class CampsiteMapLinkTest {

    /** US 02.01.02: a campsite with a map location links to those coordinates with its name */
    @Test
    fun mapLinkUsesCoordinatesAndName() {
        val campsite = Campsite(name = "Two Jack Lakeside", latitude = 51.2, longitude = -115.5)
        assertEquals("geo:51.2,-115.5?q=51.2,-115.5(Two%20Jack%20Lakeside)", campsite.mapLink())
    }

    /** US 02.01.02: the web link points at the same coordinates */
    @Test
    fun webLinkUsesCoordinates() {
        val campsite = Campsite(name = "Two Jack Lakeside", latitude = 51.2, longitude = -115.5)
        assertEquals("https://www.google.com/maps/search/?api=1&query=51.2,-115.5", campsite.webMapLink())
    }

    /** US 02.01.02: without a map location there is no link, so no map button is shown */
    @Test
    fun noLocationMeansNoLink() {
        val campsite = Campsite(name = "Hidden Site", latitude = 51.2, longitude = null)
        assertNull(campsite.mapLink())
        assertNull(campsite.webMapLink())
    }

    /** US 02.01.02: symbols in the name don't break the link */
    @Test
    fun nameWithSymbolsIsEncoded() {
        val campsite = Campsite(name = "Pine & Lake (East)", latitude = 53.0, longitude = -118.0)
        assertEquals("geo:53.0,-118.0?q=53.0,-118.0(Pine%20%26%20Lake%20%28East%29)", campsite.mapLink())
    }
}
