package app.sherdil.ai.fight

import app.sherdil.ai.minds.Tell
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A warning that he has earned with his eyes ends in rounds, also when the soldier ducks before they leave. */
class AnnouncedTest {
    private val rules = Rules.BASE.withFighting()
    private val up = Vec2(30.0, 10.0)

    /** The soldier stands behind a low piece of cover and one man fights him from sandbags. */
    private fun duel(seed: Long, front: CoverKind = CoverKind.STONE_WALL_LOW, kind: FoeKind = FoeKind.BANDOOKCHI) = Scenario(
        "announced", Size(60.0, 60.0), up,
        cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(29.0, 33.0, 3.0, 0.8)), ScenarioCover(front, Shape.Box(27.5, 10.5, 5.0, 0.5), id = 50)),
        foes = listOf(ScenarioFoe(100, kind, Vec2(30.0, 37.0))),
    ).world(seed).also { it.soldier.hp = 1e6 }

    /** The stance counts at once, as it does behind cover. */
    private fun World.play(stance: Stance = Stance.STAND) {
        soldier.stance = stance
        rules.step(this, Input(holdFire = true))
    }

    private val World.plan get() = fighterOf(this, foes[0]).plan

    private fun World.untilWarned() {
        do {
            check(tick < 3000)
            play()
        } while (events.none { it is Tell })
        check(plan?.blind == false)
    }

    /** The soldier stands for so many ticks of the warning, and crouches until the tick before it ends. */
    private fun World.duckAfter(ticks: Int) = repeat(13) { play(if (it < ticks) Stance.STAND else Stance.CROUCH) }

    @Test
    fun `Combat · a man who saw the soldier for most of his warning fires at the place where he saw him`() {
        val counts = mutableMapOf<Boolean, Int>()
        for (kind in listOf(FoeKind.BANDOOKCHI, FoeKind.MACHINEGUN)) for (seed in 1L..4L) for (ticks in 0..13) {
            val name = "$kind $seed, up for $ticks"
            val world = duel(seed, kind = kind)
            world.untilWarned()
            world.duckAfter(ticks)
            val earned = ticks >= 8
            counts[earned] = (counts[earned] ?: 0) + 1
            var rounds = 0
            repeat(60) {
                if (world.plan?.step == Step.DOWN && it > 2) return@repeat
                world.play(Stance.CROUCH)
                for (event in world.events) if (event is Event.Shot) {
                    rounds++
                    assertEquals(up, event.to, name)
                    assertTrue(BlindShot(100, up) in world.events, name)
                    assertTrue(world.foes[0].aiming, name)
                    assertEquals(0, world.plan?.sprayed, name)
                }
            }
            assertEquals(if (earned) kind.weapon.burstRounds else 0, rounds, name)
        }
        assertTrue(counts.values.all { it >= 20 } && counts.size == 2, "$counts")
    }

    @Test
    fun `Combat · the rest of a burst goes to the same place when the soldier ducks in the middle of it`() {
        val world = duel(2, kind = FoeKind.MACHINEGUN)
        world.untilWarned()
        while (world.events.none { it is Event.Shot }) world.play()
        var rounds = world.events.count { it is Event.Shot }
        var blind = 0
        while (world.plan?.step == Step.FIRE) {
            world.play(Stance.CROUCH)
            rounds += world.events.count { it is Event.Shot }
            blind += world.events.count { it == BlindShot(100, up) }
        }
        assertEquals(FoeKind.MACHINEGUN.weapon.burstRounds, rounds)
        assertTrue(blind >= 3, "$blind rounds")
    }

    @Test
    fun `Combat · a burst that has begun is finished even when he saw little of the soldier before it`() {
        val world = duel(2)
        world.untilWarned()
        repeat(9) { world.play(Stance.CROUCH) }
        var rounds = 0
        while (rounds == 0) {
            check(world.tick < 3000)
            world.play()
            rounds += world.events.count { it is Event.Shot }
        }
        assertTrue(world.plan!!.seen < 8)
        repeat(20) {
            world.play(Stance.CROUCH)
            rounds += world.events.count { it is Event.Shot }
        }
        assertEquals(3, rounds)
    }

    @Test
    fun `Combat · a soldier who comes up again in time gets an ordinary burst`() {
        val world = duel(3)
        world.untilWarned()
        repeat(9) { world.play() }
        repeat(3) { world.play(Stance.CROUCH) }
        var rounds = 0
        repeat(20) {
            world.play()
            rounds += world.events.count { it is Event.Shot }
            assertTrue(world.events.none { it is BlindShot })
        }
        assertEquals(3, rounds)
    }

    @Test
    fun `Combat · hard cover stops the announced rounds and thin cover wears down`() {
        for (front in listOf(CoverKind.STONE_WALL_LOW, CoverKind.CRATE)) for (aside in listOf(0.0, 0.8)) {
            var lost = 0.0
            var worn = 0.0
            var blind = 0
            for (seed in 1L..40L) {
                val world = duel(seed, front)
                world.untilWarned()
                world.duckAfter(9)
                val hp = world.soldier.hp
                world.soldier.pos = up + Vec2(aside, 0.0)
                repeat(12) {
                    world.play(Stance.CROUCH)
                    blind += world.events.count { it is BlindShot }
                }
                lost += hp - world.soldier.hp
                worn += front.hp - (world.cover.find { it.id == 50L }?.hp ?: 0.0)
            }
            assertTrue(blind >= 100, "$front: $blind rounds")
            if (front == CoverKind.STONE_WALL_LOW) assertEquals(0.0, lost, "$front, $aside m aside") else assertTrue(worn > 0, "$front")
        }
    }

    @Test
    fun `Combat · nobody fires at a place where the soldier died, and copies do the same`() {
        val world = duel(4)
        world.untilWarned()
        world.duckAfter(9)
        val copy = world.copy()
        repeat(30) {
            world.play(Stance.CROUCH)
            copy.play(Stance.CROUCH)
            assertEquals(world.fingerprint(), copy.fingerprint())
        }
        val other = duel(4)
        other.untilWarned()
        other.duckAfter(9)
        other.soldier.hp = 0.0
        repeat(30) {
            other.play(Stance.CROUCH)
            assertTrue(other.events.none { it is Event.Shot })
        }
    }
}
