package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class FieldMixTest {
    private val man = Soldier(1, Vec2(40.0, 155.0), 100.0)
    private val world = World(7L, Size(220.0, 200.0), man, 2L)
    private val foe = world.foe(world.addFoe(FoeKind.PEHREDAR, Vec2(50.0, 155.0)))!!
    private val records = ArrayList<SoundStart>()
    private val mix = FieldMix { records.add(it) }.apply { prepare(); enable(true) }
    private val clip = ShortArray(3_200)
    private fun next(vararg events: Event) {
        Rules.EMPTY.step(world, Input())
        world.visible += foe.id
        world.events.addAll(events)
    }
    private fun shot(x: Double = 50.0, z: Double = 155.0) =
        Event.Shot(foe.id, Weapon.INSAS, Vec2(x, z), man.pos, man.id)
    private fun hear(yaw: Double = .0) = mix.observe(world, yaw, emptySet())

    @Test fun replayingAPausedShotDoesNotRestartItAndAReplacedWorldLosesItsTail() {
        next(shot())
        val before = world.fingerprint()
        repeat(3) { hear() }
        assertEquals(1, records.size)
        assertEquals(CombatCue.INSAS, records.single().id)
        assertEquals(before, world.fingerprint())
        mix.render(clip)
        assertTrue(clip.any { it.toInt() != 0 })
        mix.observe(world.copy().also { it.events.clear() }, .0, emptySet())
        mix.render(clip)
        assertTrue(clip.all { it.toInt() == 0 })
        assertEquals(0, mix.playing)
    }

    @Test fun listenerAtSoldierUsesLookForPanWhileDistanceIsInvariantAcrossZoomAndBoom() {
        val lens = ChaseCamera().apply { resize(1280, 720); turn(-yawDegrees, .0); follow(world) }
        fun record() {
            next(shot())
            hear(lens.yawDegrees)
            mix.render(clip)
        }
        record()
        assertEquals(10.0, records.single().distance, .00001)
        assertEquals(.9, records.single().pan, .00001)
        val original = clip.copyOf()
        val eye = Vec3(lens.eyeX, lens.eyeY, lens.eyeZ)
        mix.enable(false)
        mix.enable(true)
        lens.turn(180.0, -24.0)
        lens.follow(world)
        assertTrue((Vec3(lens.eyeX,lens.eyeY,lens.eyeZ) - eye).length > 2.0)
        record()
        assertEquals(-.9, records.last().pan, .00001)
        assertEquals(records.first().distance, records.last().distance, .0)
        assertEquals(records.first().gain, records.last().gain, .0)
        assertTrue(clip.any { it.toInt() != 0 })
        var loud = 0.0
        var soft = 0.0
        for (i in clip.indices step 2) {
            assertEquals(original[i].toDouble(), clip[i+1].toDouble(), 1.0)
            assertEquals(original[i+1].toDouble(), clip[i].toDouble(), 1.0)
            loud += abs(clip[i].toInt())
            soft += abs(clip[i+1].toInt())
        }
        assertTrue(loud > 2 * soft)
    }

    @Test fun exactlyOneMountainReturnAt150MetresAndNoneForNearShots() {
        next(shot(190.0))
        hear()
        assertEquals(2, records.size)
        val (direct, echo) = records
        assertFalse(direct.echo)
        assertTrue(echo.echo)
        assertTrue(echo.gain > .0 && echo.gain < direct.gain * .5)
        assertEquals(12_960L, echo.frame - direct.frame)
        mix.render(ShortArray(FieldMix.RATE * 2))
        assertEquals(0, mix.playing)
        records.clear()
        next(shot())
        hear()
        assertEquals(1, records.size)
    }

    @Test fun actualShotsKeepTickSpacingOnCatchUpAndNoReportPlaysForHoldFireOrDry() {
        val gun = Event.Shot(man.id, Weapon.INSAS, man.pos, foe.pos, foe.id)
        for (tick in 0..7) {
            when (tick) {
                0, 2, 5 -> next(gun, Event.Noise(man.id, man.pos, 80.0))
                6 -> next(Event.Dry(Weapon.INSAS))
                else -> next()
            }
            hear()
            if (tick == 3 || tick == 7) mix.render(ShortArray(4 * clip.size))
        }
        val shots = records.filter { it.id == CombatCue.INSAS }
        assertEquals(listOf(0L, 3200L, 8000L), shots.map { it.frame })
        assertEquals(1, records.count { it.id == CombatCue.DRY })
        assertEquals(4, records.size)
    }

    @Test fun voicesStayAtTwentyFourAndWarningPreemptsExactlyOneStepWithoutClipping() {
        val step = Event.Step(man.id, man.pos, Surface.SNOW, 6.0)
        next(step, *Array(29) { shot() })
        hear()
        assertEquals(24, mix.playing)
        // Fill all slots with quiet steps for the priority boundary.
        mix.enable(false)
        mix.enable(true)
        records.clear()
        next(*Array(30) { step }, Tell(foe.id, Act.SHOT, foe.pos, .5))
        mix.observe(world, .0, setOf(foe.id))
        assertEquals(24, mix.playing)
        assertEquals(CombatCue.WARN, records.last().id)
        assertEquals(CombatCue.STEP_SNOW, records.last().replaced)
        assertEquals(1, records.count { it.replaced != null })
        mix.enable(false)
        mix.enable(true)
        next(*Array(30) { shot() })
        hear()
        mix.render(clip)
        val peak = clip.maxOf { abs(it.toInt()) }
        assertTrue("invalid peak $peak", peak in 23000..32500)
        val source = CombatCues()[CombatCue.INSAS]
        for (i in 0 until clip.size / 2) {
            if (abs(source[i]) > .02f) assertTrue("wrapped at $i", source[i] * clip[2*i+1] > 0f)
        }
    }

    @Test fun mutingClearsQueuedEchoAndDoesNotRevealAnUnheardStepOrAnUnannouncedTell() {
        next(shot(190.0))
        hear()
        assertEquals(2, mix.playing)
        mix.enable(false)
        mix.render(clip)
        assertEquals(0, mix.playing)
        assertTrue(clip.all { it.toInt() == 0 })
        next(shot())
        hear()
        mix.enable(true)
        hear()
        assertEquals(2, records.size)
        next(Event.Step(foe.id, foe.pos, Surface.WOOD, 2.0), Tell(foe.id, Act.SHOT, foe.pos, .5))
        hear()
        assertEquals(2, records.size)
        next(Event.Step(foe.id, foe.pos, Surface.GRASS, 15.0))
        hear()
        assertEquals(CombatCue.STEP_GRASS, records.last().id)
    }

    @Test fun rearAndOccludedReportsLoseTrebleAndOpenDoorRestoresIt() {
        fun treble(yaw: Double): Double {
            mix.enable(false)
            mix.enable(true)
            next(shot())
            hear(yaw)
            mix.render(clip)
            var e = .0
            var h = .0
            for (i in 2 until clip.size step 2) {
                val a = (clip[i]+clip[i+1]).toDouble()
                val delta = a - clip[i-2] - clip[i-1]
                e += a*a
                h += delta*delta
            }
            assertTrue(e > 1e6)
            return sqrt(h/e)
        }
        val front = treble(90.0)
        assertTrue(treble(270.0) < .8 * front)
        val wall = world.addCover(CoverKind.BRICK_WALL, Shape.Box(45.0, 153.0, .30, 4.0))
        assertFalse(lineOfSight(world, man, foe))
        assertTrue(treble(90.0) < .6 * front)
        world.removeCover(wall)
        assertEquals(front, treble(90.0), .00001)
    }
}
