package app.sherdil.ai.senses.tools

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Random
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max

/** One sound of a scene, as it is at the listener's ear. */
private class Take(val name: String, val tick: Long, val at: Vec2, val radius: Double, val metres: Double) {
    val loud = if (metres <= radius) radius / max(1.0, metres) else 0.0
    var hidden = false
}

private const val STRANGER = 9_000L
private const val FRIEND = 11L
private const val SECONDS = 5
private val EAR = Vec2(100.0, 100.0)
private val BESIDE = Vec2(104.0, 90.0)

/** He runs past behind two foes who look away, and one of them listens. Each clip has another gun firing on every second step. */
fun Report.mix() {
    // A gun far away is louder than far feet, but feet close by are louder still.
    clip("clue", STRANGER, Vec2(100.0, 60.0), outcomes = setOf("follows the step", "follows the shot"))
    // The gun of his friend is no clue. It only hides feet that are far quieter.
    clip("mask", FRIEND, BESIDE, outcomes = setOf("follows the step", "follows nothing"))
}

private fun Report.clip(name: String, who: Long, gunAt: Vec2, outcomes: Set<String>) {
    var steps = 0
    val rules = GAME.with(Stage.NOISE) { world ->
        if (world.events.any { it is Event.Step } && steps++ % 2 == 0) world.events += Event.Noise(who, gunAt, 80.0)
    }
    val foes = listOf(10L to EAR, FRIEND to BESIDE).map { (id, at) -> Foe(id, FoeKind.BANDOOKCHI, at, FoeKind.BANDOOKCHI.hp, Routine.Stand) }
    val world = field(Vec2(90.0, 103.0), foes)
    val sense = Senses.of(world)[10]
    val takes = mutableListOf<Take>()
    val seen = mutableSetOf<String>()

    println("$name: feet are on the left, the gun is on the right")
    repeat(SECONDS * TICKS_PER_SECOND) {
        val tick = world.tick
        rules.step(world, Input(mx = 0.8, holdFire = true))
        val now = world.events.mapNotNull { event ->
            when (event) {
                is Event.Step -> Take("step", tick, event.at, event.radius, distance(EAR, event.at))
                is Event.Noise -> Take("shot", tick, event.at, event.radius, distance(EAR, event.at))
                else -> null
            }
        }
        val shot = now.find { it.name == "shot" }
        if (shot != null) for (take in now) take.hidden = take !== shot && take.loud * 3 <= shot.loud
        takes += now

        val best = now.filter { it.loud > 0.0 && !it.hidden && (it !== shot || who != FRIEND) }.maxByOrNull { it.loud }
        val followed = sense.heard?.takeIf { it.tick == tick }?.at
        require(followed == best?.at) { "$name, tick $tick: he follows $followed and not ${best?.at}" }
        if (shot != null) seen += if (best == null) "follows nothing" else "follows the ${best.name}"
        for (take in now) println(
            "%5.2f s  %s at (%5.1f, %5.1f)  %4.0f m carried, %4.1f m away  loudness %4.2f%s%s".format(
                take.tick.toDouble() / TICKS_PER_SECOND, take.name, take.at.x, take.at.y, take.radius, take.metres, take.loud,
                if (take.hidden) "  hidden by the shot" else "", if (take.at == followed) "  <- he follows this" else "",
            ),
        )
        checked += now.size
    }
    require(!sense.seesNow && sense.lastSeen == null) { "$name: he saw the soldier, so the clip is not about sound" }
    require(seen == outcomes) { "$name: with a shot in the air he only $seen" }
    record(name, takes)
}

private const val RATE = 22_050
private const val TICK_FRAMES = RATE / TICKS_PER_SECOND
private const val PEAK = 0.9

/** Writes what reaches his ear, for a person to hear. Then it reads it back and compares every peak with the loudness it stands for. */
private fun Report.record(name: String, takes: List<Take>) {
    val heard = takes.filter { it.loud > 0.0 && !it.hidden }
    val loudest = heard.maxOf { it.loud }
    val mix = Array(2) { DoubleArray((SECONDS + 1) * RATE) }
    for (take in heard) {
        val channel = mix[take.side]
        val sound = if (take.name == "step") STEP else SHOT
        for (index in sound.indices) channel[take.start + index] += sound[index] * PEAK * take.loud / loudest
    }
    val file = File("build/mix-$name.wav")
    write(file, mix)

    val back = read(file)
    var worst = 0.0
    for (take in heard) {
        val channel = back[take.side]
        val peak = (take.start until take.start + LONGEST).maxOf { abs(channel[it]) }
        worst = max(worst, abs(peak / (PEAK * take.loud / loudest) - 1))
    }
    println("${file.absolutePath}: ${heard.size} sounds, peaks off by at most %.2f %%".format(worst * 100))
    require(worst < 0.02) { "$name: a peak in the clip does not match its loudness" }
}

private val Take.side get() = if (name == "step") 0 else 1
private val Take.start get() = tick.toInt() * TICK_FRAMES
private val STEP = burst(seconds = 0.09, fade = 0.02, smooth = 0.85)
private val SHOT = burst(seconds = 0.25, fade = 0.05, smooth = 0.3)
private val LONGEST = max(STEP.size, SHOT.size)

/** A short crack of noise that fades away. Its highest peak is 1, and more smoothing makes it duller. */
private fun burst(seconds: Double, fade: Double, smooth: Double): DoubleArray {
    val random = Random(1)
    var last = 0.0
    val sound = DoubleArray((seconds * RATE).toInt()) { index ->
        last = smooth * last + (1 - smooth) * (random.nextDouble() * 2 - 1)
        last * exp(-index / (fade * RATE))
    }
    val peak = sound.maxOf { abs(it) }
    return DoubleArray(sound.size) { sound[it] / peak }
}

private val FORMAT = AudioFormat(RATE.toFloat(), 16, 2, true, false)

private fun write(file: File, channels: Array<DoubleArray>) {
    val frames = channels[0].size
    val bytes = ByteArray(frames * FORMAT.frameSize)
    for (frame in 0 until frames) for (channel in 0..1) {
        val value = (channels[channel][frame] * Short.MAX_VALUE).toInt()
        bytes[frame * 4 + channel * 2] = value.toByte()
        bytes[frame * 4 + channel * 2 + 1] = (value shr 8).toByte()
    }
    file.parentFile.mkdirs()
    AudioSystem.write(AudioInputStream(ByteArrayInputStream(bytes), FORMAT, frames.toLong()), AudioFileFormat.Type.WAVE, file)
}

private fun read(file: File): Array<DoubleArray> {
    val bytes = AudioSystem.getAudioInputStream(file).use { it.readAllBytes() }
    return Array(2) { channel ->
        DoubleArray(bytes.size / FORMAT.frameSize) { frame ->
            val at = frame * 4 + channel * 2
            ((bytes[at + 1].toInt() shl 8) or (bytes[at].toInt() and 0xff)).toDouble() / Short.MAX_VALUE
        }
    }
}
