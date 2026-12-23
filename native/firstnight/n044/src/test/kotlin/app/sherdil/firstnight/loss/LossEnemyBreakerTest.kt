package app.sherdil.firstnight.loss

import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.withMission
import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hostile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A retry begins from a copy of the night. At a boundary most men are calm, so here the copies are made in the fight. */
class LossEnemyBreakerTest {
    private val rules = FirstNight.rules.withMission().withLossRecord { null }

    /** He never dies and never runs dry, so the fight goes on. */
    private fun World.keepUp() {
        soldier.hp = 100.0
        if (soldier.ammo[Calibre.MM556] == 0) soldier.ammo.add(Calibre.MM556, 20)
    }

    /** Waits for some seconds, goes for the men for some, and then for a man who has given up, to tie him. */
    private fun Player.input(world: World): Input {
        val attacked = Night.of(world).step?.id.let { it != "chowki7_reach" && it != "chowki7_plant" }
        return when {
            !attacked || world.foes.none { it.hostile } -> work(world)
            world.tick / 300 % 3 == 0L -> Input(aad = world.tick / 60 % 2 == 0L)
            world.tick / 300 % 3 == 1L -> hunt(world)
            else -> world.foes.find { it.surrendered && it.hp > 0.0 }?.let { walk(world, it.pos).copy(tie = true) } ?: hunt(world)
        }
    }

    @Test
    fun `Loss enemy · a copy made at any moment of the fight goes on as the night does, and neither disturbs the other`() {
        var shots = 0
        for (seed in 1L..SEEDS) {
            val world = FirstNight.mission.start(seed)
            val player = Player()
            var copy = world.copy()
            while (world.status == Status.PLAYING && world.tick < 4500) {
                if (world.tick % 15 == 0L) {
                    assertEquals(world.fingerprint(), copy.fingerprint(), "Seed $seed, up to tick ${world.tick}")
                    copy = world.copy()
                    assertEquals(world.fingerprint(), copy.fingerprint(), "Seed $seed, copied at tick ${world.tick}")
                }
                for (one in listOf(copy, world)) one.keepUp()
                val input = player.input(world)
                for (one in listOf(copy, world)) rules.step(one, input)
                shots += world.events.count { it is Event.Shot && it.target == world.soldier.id }
            }
            assertTrue(world.tick > 1000, "Seed $seed was over at ${world.tick}")
        }
        assertTrue(shots > 20, "Only $shots shots at him, which is no fight")
    }
}

private const val SEEDS = 6L
