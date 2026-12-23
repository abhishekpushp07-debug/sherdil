package app.sherdil.ai.pressure

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A man who is badly hurt gets away from the soldier. */
class FallBackTest {
    private val place = Vec2(50.0, 50.0)
    private val rules = Rules.BASE.withPressure()

    /** The soldier has a blade in his hand, so he hurts nobody. A man faces him 20 m away, with a rock beside him and more behind him. */
    private fun fight(kind: FoeKind = FoeKind.BANDOOKCHI, rocks: List<Double> = listOf(28.0, 24.5, 20.0, 14.0)) = field().also {
        it.soldier.hand = Slot.KHUKRI
        it.soldier.hp = 1e9
        for (y in rocks) it.piece(CoverKind.ROCK, 49.0, y, 51.0, y + 1.0)
        it.man(50.0, 27.0, kind).heading = PI
    }

    private fun World.run(ticks: Int, each: World.() -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each()
    }

    /** How much farther from the soldier he ends after he is hurt this much. */
    private fun World.goesBack(foe: Foe, hp: Double): Double {
        run(90)
        val before = distance(foe.pos, place)
        foe.hp = hp
        run(200)
        return distance(foe.pos, place) - before
    }

    @Test
    fun `Flank · a hurt man retreats to farther cover`() {
        fun metres(hp: Double, kind: FoeKind = FoeKind.BANDOOKCHI) = fight(kind).let { it.goesBack(it.foes[0], hp) }
        assertTrue(metres(34.0) in 6.0..9.0, "He takes the nearest rock that is far enough: ${metres(34.0)}")
        assertTrue(metres(36.0) < 1.0)
        assertTrue(metres(35.0) < 1.0, "Below, not at")
        assertTrue(metres(31.0, FoeKind.DHAAVA) >= 6.0, "Of 90, what counts is his own kind")
        assertTrue(metres(1.0, FoeKind.BHAARI) < 1.0, "He never takes cover")
    }

    @Test
    fun `Flank · a hurt man stays down, and where he is when no cover lies farther back`() {
        val world = fight()
        val man = world.foes[0]
        world.goesBack(man, 34.0)
        val there = man.pos
        assertEquals(there, fighterOf(world, man).spot?.at, "The fight knows his new cover")
        world.run(100) {
            assertEquals(there to Stance.CROUCH, man.pos to man.stance)
            assertEquals(Pose.KNEEL, mindOf(this, man).pose)
        }

        val near = fight(rocks = listOf(28.0, 24.5))
        assertTrue(near.goesBack(near.foes[0], 34.0) < 1.0)
        near.run(100) { assertEquals(Stance.CROUCH, foes[0].stance) }
    }

    @Test
    fun `Flank · a hurt man does not run round`() {
        val runner = fight(FoeKind.DHAAVA)
        runner.run(60)
        assertEquals(1, Pressure.of(runner).flanks.size)
        runner.foes[0].hp = 10.0
        runner.run(1)
        assertEquals(0, Pressure.of(runner).flanks.size)
    }

    @Test
    fun `Flank · a hurt man who runs for an exit or gives up is left alone`() {
        for (way in listOf<World.(Foe) -> Unit>({ mindOf(this, it).out = true }, { it.surrendered = true }, { Senses.of(this)[it].far = true })) {
            val world = fight()
            val man = world.foes[0]
            world.run(90)
            man.hp = 34.0
            world.run(5)
            assertEquals(1, Pressure.of(world).hurt.size)
            world.way(man)
            world.run(1)
            assertEquals(0, Pressure.of(world).hurt.size)
        }
    }

    @Test
    fun `Flank · a hurt man fights back when the soldier comes round his cover`() {
        val world = fight()
        val man = world.foes[0]
        world.goesBack(man, 34.0)
        world.soldier.pos = Vec2(65.0, 14.0)
        // He hears one shot from there.
        val noisy = rules.with(Stage.FIRE) { if (it.tick == 291L) it.events += Event.Noise(0, it.soldier.pos, 60.0) }
        var shots = 0
        repeat(200) {
            noisy.step(world, Input(holdFire = true))
            shots += world.events.count { it is Event.Shot && it.who == man.id }
        }
        assertTrue(shots > 0)
    }

    @Test
    fun `Flank · a hurt man with a grenade throws nothing, and a hurt rifleman does not push`() {
        val world = field().also {
            it.soldier.hp = 1e9
            it.piece(CoverKind.SANDBAG_WALL, 10.0, 48.8, 90.0, 49.4)
            it.man(50.0, 30.0, FoeKind.GOLABAAZ).heading = PI
            for (x in listOf(47.0, 53.0)) it.man(x, 28.0).heading = PI
        }
        repeat(400) {
            if (it == 90) for (foe in world.foes) foe.hp = 20.0
            rules.step(world, Input(aad = it >= 60, holdFire = true))
        }
        assertEquals(null, Pressure.of(world).lastTry)
        assertEquals(null, Pressure.of(world).lastPush)
    }
}
