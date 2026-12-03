package br.com.pokerai.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PokerCardRegionPlannerTest {
    @Test
    fun returnsFiveBoardAndTwoHeroCandidatesInsidePortraitFrame() {
        val regions = PokerCardRegionPlanner.portraitCandidates(1_080, 2_400)

        assertEquals(7, regions.size)
        assertEquals(0.435f, regions.first().top, 0.0001f)
        assertEquals(0.675f, regions.last().top, 0.0001f)
        assertEquals(
            listOf("board_1", "board_2", "board_3", "board_4", "board_5", "hero_1", "hero_2"),
            regions.map { it.slot },
        )
        regions.forEach { region ->
            assertTrue(region.left >= 0f)
            assertTrue(region.top >= 0f)
            assertTrue(region.right <= 1f)
            assertTrue(region.bottom <= 1f)
            assertTrue(region.left < region.right)
            assertTrue(region.top < region.bottom)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLandscapeCaptureUntilItHasItsOwnCalibration() {
        PokerCardRegionPlanner.portraitCandidates(2_400, 1_080)
    }
}
