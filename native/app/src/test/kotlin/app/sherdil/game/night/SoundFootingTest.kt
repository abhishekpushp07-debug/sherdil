package app.sherdil.game.night

import app.sherdil.rules.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class SoundFootingTest {
    private val man = Soldier(1, Vec2(40.0, 155.0), 100.0)
    private val world = World(7L, Size(220.0, 200.0), man, 2L, zones = listOf(
        Zone(Shape.Box(35.0, 152.4, 10.0, 5.0), Surface.SNOW, 1.0),
        Zone(Shape.Box(35.0, 130.0, 10.0, 22.4), Surface.WOOD, 1.0)))
    private val starts = mutableListOf<SoundStart>()
    private val mix = FieldMix { starts.add(it) }.apply { prepare(); enable(true) }
    private val pcm = ShortArray(3200)

    @Test fun sixRealPlantsCrossSnowOntoBoardsWithoutAnExtraFootfallOnRedraw() {
        val body = PatrolPose(man.id, true)
        val pulses = mutableListOf<Long>()
        body.observe(world)
        for (tick in 1..160) {
            Rules.BASE.step(world, Input(my = -.45, holdFire = true))
            body.observe(world)
            val step = world.events.filterIsInstance<Event.Step>().singleOrNull()
            if (step != null) {
                assertNotNull("No loaded sole at tick $tick", body.bootContact(world, step))
                pulses.add(world.tick)
            }
            repeat(2) { mix.observe(world, .0, emptySet()) }
            mix.render(pcm)
            if (pulses.size == 6) break
        }
        assertEquals(List(3) { CombatCue.STEP_SNOW } + List(3) { CombatCue.STEP_WOOD }, starts.map { it.id })
        assertEquals(pulses, starts.map { it.tick })
        assertEquals(pulses.map { (it - 1) * 1600L }, starts.map { it.frame })
    }

    @Test fun circleAtWalkingRangeStartsAndEndsInFrontWithAFilteredRear() {
        val foe = world.addFoe(FoeKind.PEHREDAR, Vec2(40.0, 151.0))
        val tape = ByteBuffer.allocate(17 * 10 * pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        val stereo = tape.asShortBuffer()
        for (i in 0..16) {
            val angle = Math.PI * i / 8
            val pos = Vec2(man.pos.x + 4 * kotlin.math.sin(angle), man.pos.y - 4 * kotlin.math.cos(angle))
            repeat(10) { t ->
                Rules.EMPTY.step(world, Input())
                if (t == 0) world.events.add(Event.Step(foe, pos, Surface.WOOD, 6.0))
                mix.observe(world, .0, emptySet())
                mix.render(pcm)
                stereo.put(pcm)
                if (t == 0) {
                    val l = pcm.indices.step(2).sumOf { kotlin.math.abs(pcm[it].toInt()) }
                    val r = pcm.indices.step(2).sumOf { kotlin.math.abs(pcm[it+1].toInt()) }
                    assertTrue(l > 0 && r > 0)
                    if (i % 8 == 0) assertEquals(l, r)
                    else assertEquals(i < 8, r > l)
                }
            }
        }
        assertEquals(17, starts.size)
        for ((i, start) in starts.withIndex()) {
            assertEquals(4.0, start.distance, 1e-6)
            assertEquals(.9 * kotlin.math.sin(Math.PI * i / 8), start.pan, 1e-6)
        }
        assertTrue(starts[8].cut < .3 && starts[0].cut == 1.0 && starts.last().cut == 1.0)
        assertFalse(stereo.hasRemaining())
        File("build/reports").mkdirs()
        File("build/reports/footsteps.pcm").writeBytes(tape.array())
    }

    @Test fun onlyEveryOtherLoadedStepRattlesAndAnEnemyNeverAdvancesTheCount() {
        fun walk(): List<Long> {
            starts.clear()
            val start = world.tick
            repeat(8) {
                Rules.EMPTY.step(world, Input())
                world.events.add(Event.Step(man.id, man.pos, Surface.SNOW, 6.0))
                world.events.add(Event.Step(90L, man.pos, Surface.GRASS, 6.0))
                repeat(2) { mix.observe(world, .0, emptySet()) }
                mix.render(pcm)
            }
            assertEquals(8, starts.count { it.id == CombatCue.STEP_SNOW })
            assertEquals(8, starts.count { it.id == CombatCue.STEP_GRASS })
            return starts.filter { it.id == CombatCue.KIT }.map { it.tick - start }
        }
        man.ammo.add(Calibre.MM556, 90)
        assertEquals(.6, man.load, .0)
        assertTrue(walk().isEmpty())
        man.ammo.add(Calibre.MM9, 1)
        assertEquals(.604, man.load, .00001)
        assertEquals(listOf(2L, 4L, 6L, 8L), walk())
    }
}
