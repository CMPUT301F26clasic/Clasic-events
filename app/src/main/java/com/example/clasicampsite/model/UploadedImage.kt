/**
 * Purpose: One uploaded image the admin can browse and remove (US 03.06.01, US 03.03.01):
 * either a user's profile picture or a campsite's promo image.
 * Outstanding issues: None.
 */
package com.example.clasicampsite.model

/**
 * An uploaded image and who it belongs to.
 *
 * @property key unique key for the list and test tags: the user's device ID for a profile
 * picture, or "campsite_" plus the campsite ID for a promo image
 * @property isCampsite true for a campsite promo image, false for a profile picture
 * @property ownerId the user ID or campsite ID the image belongs to
 * @property uploaderName name of the user who uploaded it, or "(no name)"
 * @property campsiteName the campsite's name for a promo image, or "" for a profile picture
 * @property image the picture as Base64 text
 */
data class UploadedImage(
    val key: String,
    val isCampsite: Boolean,
    val ownerId: String,
    val uploaderName: String,
    val campsiteName: String,
    val image: String,
) {
    companion object {
        /**
         * Gathers every uploaded image: profile pictures first, then campsite promo images.
         * Users and campsites without a picture are left out.
         *
         * @param users every saved user
         * @param campsites every saved campsite
         * @return the uploaded images
         */
        fun gather(users: List<User>, campsites: List<Campsite>): List<UploadedImage> {
            val names = users.associate { it.id to it.name.ifBlank { "(no name)" } }
            val profilePictures = users.filter { it.profileImage.isNotEmpty() }.map { user ->
                UploadedImage(
                    key = user.id,
                    isCampsite = false,
                    ownerId = user.id,
                    uploaderName = names[user.id] ?: "(no name)",
                    campsiteName = "",
                    image = user.profileImage,
                )
            }
            val promoImages = campsites.filter { it.image.isNotEmpty() }.map { campsite ->
                UploadedImage(
                    key = "campsite_${campsite.id}",
                    isCampsite = true,
                    ownerId = campsite.id,
                    uploaderName = names[campsite.ownerId] ?: "(no name)",
                    campsiteName = campsite.name.ifBlank { "(no name)" },
                    image = campsite.image,
                )
            }
            return profilePictures + promoImages
        }
    }
}
