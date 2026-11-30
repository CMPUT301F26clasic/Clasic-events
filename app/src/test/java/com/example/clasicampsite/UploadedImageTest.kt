/**
 * Purpose: Unit tests for gathering the uploaded images the admin can browse and remove:
 * profile pictures and campsite promo photos (US 03.06.01, US 03.03.01).
 * Outstanding issues: None known.
 */
package com.example.clasicampsite

import com.example.clasicampsite.model.Campsite
import com.example.clasicampsite.model.UploadedImage
import com.example.clasicampsite.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests UploadedImage.gather. */
class UploadedImageTest {

    /** sample profiles, some with a picture */
    private val users = listOf(
        User(id = "user-1", name = "Ana", profileImage = "abc"),
        User(id = "user-2", name = "Ben"),
        User(id = "owner-1", name = "Cara"),
    )
    /** sample campsites, some with a promo photo */
    private val campsites = listOf(
        Campsite(id = "camp-1", name = "Lake Spot", ownerId = "owner-1", image = "xyz"),
        Campsite(id = "camp-2", name = "No Photo Spot", ownerId = "owner-1"),
    )

    /** US 03.06.01: profile pictures and campsite photos are both listed, and nothing without a picture */
    @Test
    fun listsProfilePicturesAndCampsitePhotos() {
        val images = UploadedImage.gather(users, campsites)
        assertEquals(listOf("user-1", "campsite_camp-1"), images.map { it.key })
    }

    /** US 03.06.01: a campsite photo shows the campsite and the owner who uploaded it */
    @Test
    fun campsitePhotoNamesItsCampsiteAndOwner() {
        val photo = UploadedImage.gather(users, campsites).first { it.isCampsite }
        assertEquals("Lake Spot", photo.campsiteName)
        assertEquals("Cara", photo.uploaderName)
        assertEquals("camp-1", photo.ownerId)
    }

    /** US 03.03.01: a profile picture points at the user it would be removed from */
    @Test
    fun profilePicturePointsAtItsUser() {
        val picture = UploadedImage.gather(users, campsites).first { !it.isCampsite }
        assertFalse(picture.isCampsite)
        assertEquals("user-1", picture.ownerId)
        assertEquals("Ana", picture.uploaderName)
    }

    /** US 03.06.01: an owner with no profile shows as (no name) */
    @Test
    fun unknownOwnerShowsNoName() {
        val orphan = Campsite(id = "camp-3", name = "Orphan", ownerId = "gone", image = "img")
        val photo = UploadedImage.gather(emptyList(), listOf(orphan)).single()
        assertTrue(photo.isCampsite)
        assertEquals("(no name)", photo.uploaderName)
    }
}
