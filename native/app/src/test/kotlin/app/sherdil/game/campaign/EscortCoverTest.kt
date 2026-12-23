package app.sherdil.game.campaign

import org.junit.Assert.*
import org.junit.Test

class EscortCoverTest {
    @Test fun onlyAnOccluderBetweenTheCameraAndAnActiveEscortIsCutAway() {
        val lens = RouteLens().apply { follow(.0, 4.3) }
        val actors = EscortGait()
        assertFalse(blocksEscort(Feature.SCHOOL, .0, 4.0, 1.0, lens, actors))
        actors.put(Feature.FAMILY_F, .0, 12.0, 1.0)
        assertTrue(blocksEscort(Feature.SCHOOL, .0, 4.0, 1.0, lens, actors))
        assertFalse(blocksEscort(Feature.SCHOOL, .0, 16.0, 1.0, lens, actors))
        assertFalse(blocksEscort(Feature.SCHOOL, 6.0, 4.0, 1.0, lens, actors))
        assertFalse(blocksEscort(Feature.ROCK, .0, 4.0, 3.1, lens, actors))
    }

    @Test fun aRayCanHitTheRidgeAndClearTheEaveAtTheSameHeight() {
        val lens = RouteLens().apply { follow(.0, 4.3) }
        val center = EscortGait().apply { put(Feature.MULE, .0, 12.0, .84) }
        assertTrue(blocksEscort(Feature.HOUSE, .0, 4.0, .63, lens, center))

        lens.follow(1.83, 4.3)
        val outside = EscortGait().apply { put(Feature.MULE, 1.83, 12.0, .84) }
        assertFalse(blocksEscort(Feature.HOUSE, .0, 4.0, .63, lens, outside))
    }

    @Test fun cedarCanopyBlocksACompanionButLowOrOffAxisGrowthDoesNot() {
        val lens = RouteLens().apply { follow(.0, 4.3) }
        val actors = EscortGait().apply { put(Feature.MULE, .0, 12.0, .84) }
        assertTrue(blocksEscort(Feature.TREE, .0, 4.0, 1.0, lens, actors))
        assertFalse(blocksEscort(Feature.TREE, .0, 4.0, .1, lens, actors))
        assertFalse(blocksEscort(Feature.TREE, 4.0, 4.0, 1.0, lens, actors))
    }
}
