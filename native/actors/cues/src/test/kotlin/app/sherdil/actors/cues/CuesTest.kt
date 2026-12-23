package app.sherdil.actors.cues

import app.sherdil.actors.cues.tools.Frame
import app.sherdil.actors.cues.tools.REAL
import app.sherdil.actors.cues.tools.duel
import app.sherdil.actors.cues.tools.film
import app.sherdil.actors.foe.Deed
import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Vec3
import app.sherdil.ai.fight.BlindShot
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.pressure.Yell
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.math.acos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CuesTest {
    private fun degrees(a: Vec3, b: Vec3) = Math.toDegrees(acos((a.unit() dot b.unit()).coerceIn(-1.0, 1.0)))

    @Test
    fun `Cues · by the real rules every gun is on the soldier before the first shot of each warning`() {
        for (kind in listOf(FoeKind.PEHREDAR, FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.NISHANCHI)) {
            val frames = film(duel(kind), 900)
            val firsts = frames.indices.filter { i -> i > 0 && frames[i].fires() && frames.subList(maxOf(0, i - 12), i).none { it.fires() } }
            assertTrue(firsts.size >= 2, "$kind fires ${firsts.size} times")
            for (first in firsts) {
                assertTrue(frames.subList(maxOf(0, first - 75), first - 14).any { frame -> frame.events.any { it is Tell } }, "$kind warned at least half a second before")
                val shot = frames[first].events.filterIsInstance<Event.Shot>().first()
                val way = Vec3(shot.to.x - shot.from.x, 0.0, shot.to.y - shot.from.y)
                for (frame in frames.subList(first - 4, first + 1)) {
                    assertEquals(Deed.AIM, frame.doing?.deed)
                    val off = degrees(frame.drawn.gun!!.frame.turn * Vec3.FORWARD, way)
                    assertTrue(off < 1.0, "$kind points $off degrees beside him at ${frame.tick}")
                }
            }
            assertTrue(frames.any { it.doing?.deed == Deed.WATCH && it.tick > frames[firsts[0]].tick }, "$kind lowers it between")
        }
    }

    private fun Frame.fires() = events.any { it is Event.Shot && it.who == 1L }

    /** After he has lost the soldier behind the wall, he fires blind at the old place. */
    @Test
    fun `Cues · a soldier who has moved unseen is not given away by the gun`() {
        val wall = ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(48.0, 55.0, 30.0, 1.0))
        val seen = listOf(Vec2(58.0, 60.0), Vec2(66.0, 62.0)).map { hidden ->
            // He sees the soldier for three seconds, and then the soldier is behind the wall.
            film(duel(cover = listOf(wall)), 600, rules = REAL.with(Stage.INPUT) { if (it.tick >= 90) it.soldier.pos = hidden })
        }
        assertTrue(seen[1].any { frame -> frame.tick > 100 && frame.events.any { it is BlindShot } }, "He still fires at the place he knew")
        for ((a, b) in seen[0].zip(seen[1])) {
            assertEquals(a.doing, b.doing, "tick ${a.tick}")
            assertEquals(a.drawn.gun?.frame, b.drawn.gun?.frame, "tick ${a.tick}")
        }
    }

    @Test
    fun `Cues · each pose, warning and call becomes one thing he does`() {
        val world = duel()
        val foe = world.foe(1)!!
        val cues = Cues()
        fun tick(change: () -> Unit = {}) = Rules.EMPTY.step(world, Input()).also { change(); cues.observe(world) }.let { cues[1]!! }
        for ((pose, deed) in listOf(Pose.WARM to Deed.WARM, Pose.LIE to Deed.LIE, Pose.TALK to Deed.TALK, Pose.WORK to Deed.WORK, Pose.SIT to Deed.SIT, Pose.STAND to Deed.WATCH)) {
            mindOf(world, foe).pose = pose
            val first = tick()
            assertEquals(deed to foe.kind.weapon, first.deed to first.weapon)
            assertEquals(first, tick(), "It began once")
        }
        assertEquals(Deed.SHOUT, tick { world.events += Yell(1, foe.pos) }.deed)
        assertEquals(Deed.THROW to 36, tick { startTell(world, foe, Act.THROW, 1.2) }.let { it.deed to it.ticks })
        assertEquals(Weapon.SMG, tick { world.events += Event.Shot(1, Weapon.SMG, foe.pos, foe.pos, 0) }.weapon, "He has picked up another gun")
        mindOf(world, foe).out = true
        assertEquals(Deed.FLEE to Weapon.SMG, tick().let { it.deed to it.weapon })
        foe.surrendered = true
        assertEquals(Deed.SURRENDER to null, tick().let { it.deed to it.weapon })
    }

    /** The world no longer lists a tied man, so his place comes with the cue. */
    @Test
    fun `Cues · a tied man is shown where he was tied, also in a loaded game`() {
        val world = duel()
        val foe = world.foe(1)!!
        foe.surrendered = true
        world.soldier.pos = foe.pos + Vec2(1.0, 0.0)
        val rules = Rules.BASE.withMorale()
        repeat(90) { if (world.foe(1) != null) rules.step(world, Input(tie = true)) }
        assertEquals(null, world.foe(1))
        val tied = Cues().also { it.observe(world) }[1]!!
        assertEquals(Deed.TIED to null, tied.deed to tied.weapon)
        assertEquals(Placement(Vec3(foe.pos.x, world.terrain.height(foe.pos), foe.pos.y), foe.heading), tied.place)
        val body = FoeBody(1).also { it.observe(world, tied) }
        assertEquals(tied.place, body.sample(1.0)!!.placement)
    }

    @Test
    fun `Cues · looking leaves the world as it was`() {
        val (seen, alone) = duel() to duel()
        val cues = Cues()
        repeat(200) {
            for (world in listOf(seen, alone)) REAL.step(world, Input(holdFire = true))
            cues.observe(seen)
        }
        assertEquals(alone.fingerprint(), seen.fingerprint())
        val bare = duel()
        val before = bare.fingerprint()
        Cues().observe(bare)
        assertEquals(before, bare.fingerprint())
    }
}
