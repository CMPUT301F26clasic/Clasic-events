/**
 * Purpose: Unit tests for campsiteScene, which picks the cartoon scene a campsite shows when it
 * has no uploaded photo (mockup design for US 02.01.02's optional image).
 * Outstanding issues: None known.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-29: Cartoon campsite pictures (AI_Usage.md Claude #29)
 */
package com.example.clasicampsite

import com.example.clasicampsite.ui.components.campsiteScene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests campsiteScene. */
class CampsiteSceneTest {

    /** every scene picture a campsite can be given */
    private val allScenes = setOf(
        R.drawable.scene_sunset_lake,
        R.drawable.scene_alpine_meadow,
        R.drawable.scene_misty_forest,
        R.drawable.scene_night_sky,
    )

    /** US 02.01.02: the same campsite gets the same scene every time, so it looks the same on every screen. */
    @Test
    fun sameCampsiteAlwaysGetsSameScene() {
        assertEquals(campsiteScene("aB3dK9xQ2"), campsiteScene("aB3dK9xQ2"))
    }

    /** US 02.01.02: every campsite ID, even a blank one, gets one of the four scenes. */
    @Test
    fun everyIdGetsOneOfTheScenes() {
        for (id in listOf("", "a", "aB3dK9xQ2", "Pigeon Lake Retreat", "x".repeat(200))) {
            assertTrue(campsiteScene(id) in allScenes)
        }
    }

    /** US 02.01.02: different campsites are spread across all four scenes, not stuck on one. */
    @Test
    fun differentCampsitesUseAllFourScenes() {
        val used = (1..40).map { campsiteScene("campsite-$it") }.toSet()
        assertEquals(allScenes, used)
    }
}
