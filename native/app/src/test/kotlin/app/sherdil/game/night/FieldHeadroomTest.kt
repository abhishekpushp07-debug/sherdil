package app.sherdil.game.night

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.*
import org.junit.Test

class FieldHeadroomTest {
    private val man = Soldier(1L, Vec2(40.0, 155.0), 100.0)
    private val world = World(7L, Size(220.0, 200.0), man, 2L)
    private val foe = world.foe(world.addFoe(FoeKind.PEHREDAR, Vec2(50.0, 155.0)))!!
    private val shot = Event.Shot(man.id, Weapon.INSAS, man.pos, foe.pos, foe.id)
    private val pcm = ShortArray(3200)

    private fun record(name: String, channels: Int, samples: ShortArray) {
        val data = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        data.asShortBuffer().put(samples)
        assertEquals(channels * FieldMix.RATE, samples.size)
        File("build/reports").mkdirs()
        File("build/reports/$name.pcm").writeBytes(data.array())
    }

    @Test fun twentyFourAlignedReportsKeepTheirPolarityAndDecayBelowFullScale() {
        val mix = FieldMix().apply { prepare(); enable(true) }
        val samples = ShortArray(2 * FieldMix.RATE)
        val starts = setOf(0, 2, 5)
        val source = CombatCues()[CombatCue.INSAS]
        val frames = pcm.size / 2
        var hot = 0
        for (tick in 0 until TICKS_PER_SECOND) {
            Rules.EMPTY.step(world, Input())
            if (tick in starts) repeat(24) { world.events.add(shot) }
            mix.observe(world, .0, emptySet())
            if (tick in starts) assertEquals(24, mix.playing)
            mix.render(pcm)
            pcm.copyInto(samples, tick * pcm.size)
            val offset = tick * frames
            for (i in 0 until frames) {
                val v = pcm[2*i].toInt()
                assertEquals(v, pcm[2*i+1].toInt())
                assertTrue(abs(v) < 32113)
                // 24 identical aligned voices remain occupied during subsequent shots.
                // Full-scale checks include the whole decay and following silence.
                if (i + offset < source.size && abs(source[i + offset]) > .10) {
                    assertTrue(source[i + offset] * v > 0)
                    if (abs(v) > 29000) hot++
                }
            }
        }
        assertTrue(hot > 50)
        assertEquals(0, mix.playing)
        assertTrue(samples.takeLast(pcm.size).all { it == 0.toShort() })
        record("field-peak", 2, samples)
    }

    @Test fun bothWarningNotesSurviveMonoDownmixDuringFootstepsAndAnInsasBurst() {
        fun take(alarm: Boolean, battle: Boolean): ShortArray {
            val mix = FieldMix().apply { prepare(); enable(true) }
            val mono = ShortArray(FieldMix.RATE)
            for (tick in 0 until TICKS_PER_SECOND) {
                Rules.EMPTY.step(world, Input())
                if (battle) {
                    if (tick == 0 || tick == 2 || tick == 5) world.events.add(shot)
                    if (tick % 8 == 0) world.events.add(Event.Step(man.id, man.pos, Surface.SNOW, 6.0))
                }
                if (alarm && tick == 0) world.events.add(Tell(foe.id, Act.SHOT, foe.pos, .5))
                mix.observe(world, .0, setOf(foe.id))
                mix.render(pcm)
                for (i in 0 until pcm.size / 2) mono[tick * pcm.size / 2 + i] =
                    ((pcm[2*i] + pcm[2*i+1]) / 2).toShort()
            }
            return mono
        }
        val isolated = take(true, false)
        val masked = take(true, true)
        val control = take(false, true)
        fun similarity(start: Int, signal: ShortArray): Double {
            var squared = .0
            var level = .0
            var dot = .0
            for (i in start * 48 until (start + 44) * 48) {
                val a = isolated[i].toDouble()
                val b = signal[i].toDouble()
                squared += a*a
                level += b*b
                dot += a*b
            }
            assertTrue(squared > 1e7 && level > 1e7)
            return dot / sqrt(squared * level)
        }
        for (at in listOf(0, 104)) {
            val on = similarity(at, masked)
            val off = similarity(at, control)
            println("Warning at $at ms in mono $on, without $off")
            assertTrue(on > .35 && on - abs(off) > .30)
        }
        record("field-mono", 1, masked)
    }
}
