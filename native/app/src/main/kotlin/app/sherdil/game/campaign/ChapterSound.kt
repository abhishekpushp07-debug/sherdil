package app.sherdil.game.campaign

import app.sherdil.game.night.CombatCue
import app.sherdil.game.night.CombatCues
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/** One sound source per operation. The simulation publishes snapshots and the audio worker owns sampling. */
internal class ChapterSound(private val operation: Int) {
    private val profile = when (operation) {
        2 -> Atmosphere(.024f, .13f, .11f, .045f, .16, 132.0)
        3 -> Atmosphere(.085f, .20f, .14f, .095f, .28, 118.0)
        4 -> Atmosphere(.015f, .25f, .12f, .054f, .42, 143.0)
        else -> error("No chapter sound for operation $operation")
    }
    private val clips = ChapterClips.cues
    private val playheads = IntArray(clips.size) { -1 }
    private val directLeft = FloatArray(clips.size) { clips[it].left }
    private val directRight = FloatArray(clips.size) { clips[it].right }
    private var pendingCues = 0
    private var pendingSniperPan = 0f
    private var desiredRisk = 0f
    private var wantsBed = true
    private var previousStep = -1
    private var previousReport: Baaz.Report? = null
    private var lastLedgeTick = -1
    private var previousRounds = 0
    private var warned = false

    private val random = SoundNoise(0x372c4c0 xor (operation * 0x10382))
    private var leftAir = 0f
    private var rightAir = 0f
    private var commonAir = 0f
    private var slowAir = 0f
    private var weatherPhase = 0
    private var flutterPhase = 1 shl 29
    private var pressurePhase = 0
    private val weatherStep = phaseStep(profile.windSpeed)
    private val flutterStep = phaseStep(profile.windSpeed * 1.64)
    private val pressureStep = phaseStep(profile.tensionPitch)
    private var tension = 0f
    private var bedGain = 0f

    /** The audio pump owns playheads. Do not replay a sniper report after a phone call. */
    @Synchronized fun enable(active: Boolean) {
        pendingCues = 0
        if (!active) playheads.fill(-1)
    }

    /** May be called once per fixed tick or after a repeated draw of the same snapshot. */
    @Synchronized
    fun observe(chapter: Chapter) {
        val phase = chapter.step
        val live = chapter.result == Result.LIVE
        val risk = if (live) chapter.risk.coerceIn(0f, 1f) else 0f
        if (chapter.roundsFired > previousRounds) enqueue(if (operation == 3) BELT else RIFLE)
        previousRounds = chapter.roundsFired

        if (live && phase != previousStep) {
            if (operation == 2 && phase == 3) enqueue(BELL)
            if (operation == 3 && phase == 1) enqueue(CLIFF)
        }
        if (chapter is Rasad && chapter.ledgeShot && chapter.slideTick != lastLedgeTick) {
            lastLedgeTick = chapter.slideTick
            enqueue(LEDGE)
        }
        if (operation == 4 && chapter is Baaz) {
            val report = chapter.lastReport
            if (report != null && report !== previousReport) {
                val east = report.sourceEast - report.listenerEast
                val width = 8.0 + .055 * abs(report.sourceNorth - report.listenerNorth)
                pendingSniperPan = (east / width).coerceIn(-.44, .44).toFloat()
                previousReport = report
                enqueue(SNIPER)
            }
        }
        if (risk >= .48f && !warned) {
            enqueue(CRISIS)
            warned = true
        } else if (risk <= .24f) {
            warned = false
        }
        previousStep = phase
        desiredRisk = risk
        wantsBed = live
    }

    /** Overwrites PCM16 interleaved left/right samples at 48 kHz. Call from one audio worker. */
    fun render(stereo: ShortArray) {
        require(stereo.size % 2 == 0)
        val risk: Float
        val bed: Float
        synchronized(this) {
            risk = desiredRisk
            bed = if (wantsBed) 1f else 0f
            for (index in playheads.indices) {
                if (pendingCues and (1 shl index) == 0) continue
                playheads[index] = 0
                if (index == SNIPER) {
                    directLeft[index] = clips[index].left * (1f - pendingSniperPan)
                    directRight[index] = clips[index].right * (1f + pendingSniperPan)
                }
            }
            pendingCues = 0
        }
        var i = 0
        while (i < stereo.size) {
            val mid = random.next()
            commonAir += (mid - commonAir) * .015f
            slowAir += (commonAir - slowAir) * .006f
            leftAir += (random.next() - leftAir) * profile.airCut
            rightAir += (random.next() - rightAir) * profile.airCut

            weatherPhase += weatherStep
            flutterPhase += flutterStep
            pressurePhase += pressureStep
            val gust = .77f + .18f * wave(weatherPhase) + .10f * wave(flutterPhase)
            val center = (commonAir - slowAir) * profile.wind + slowAir * .19f
            val sparkle = (mid - commonAir) * profile.spray * (.42f + .32f * wave(flutterPhase))
            tension += (risk - tension) * .00064f
            bedGain += (bed - bedGain) * .00048f
            val warning = (.011f * wave(pressurePhase) + .007f * wave(pressurePhase * 2)) * tension
            var left = ((center + profile.width * leftAir) * gust + sparkle + warning) * bedGain
            var right = ((center + profile.width * rightAir) * gust - .43f * sparkle + warning) * bedGain

            for (index in playheads.indices) {
                val position = playheads[index]
                if (position < 0) continue
                val clip = clips[index]
                val samples = clip.samples
                if (position < samples.size) {
                    val front = samples[position]
                    left += front * directLeft[index]
                    right += front * directRight[index]
                }
                val tail = position - clip.delay
                if (tail in samples.indices) {
                    val reply = samples[tail]
                    left += reply * clip.reflection
                    right += reply * clip.reflection * 1.21f
                }
                playheads[index] = if (position + 1 == samples.size + clip.delay) -1 else position + 1
            }

            stereo[i++] = pcm(left)
            stereo[i++] = pcm(right)
        }
    }

    private fun enqueue(index: Int) {
        pendingCues = pendingCues or (1 shl index)
    }

    private fun pcm(value: Float) = (value.coerceIn(-.82f, .82f) * 32767f).toInt().toShort()

    companion object {
        const val RATE = 48_000
    }
}

private class Atmosphere(
    val airCut: Float, val wind: Float, val width: Float,
    val spray: Float, val windSpeed: Double, val tensionPitch: Double,
)

private class SoundNoise(private var state: Int) {
    fun next(): Float {
        state = state xor (state shl 13)
        state = state xor (state ushr 17)
        state = state xor (state shl 5)
        return (state ushr 8) * (2f / 16_777_216f) - 1f
    }
}

private const val BELL = 0
private const val CLIFF = 1
private const val SNIPER = 2
private const val CRISIS = 3
private const val BELT = 4
private const val RIFLE = 5
private const val LEDGE = 6
private const val RATE = ChapterSound.RATE
private val waveTable = FloatArray(2048) { sin(2 * PI * it / 2048).toFloat() }
private fun wave(phase: Int) = waveTable[phase ushr 21]
private fun phaseStep(hz: Double) = (hz * (4_294_967_296.0 / RATE)).toInt()

private class ChapterClip(
    val samples: FloatArray, val left: Float, val right: Float, val delay: Int, val reflection: Float,
)

private object ChapterClips {
    val cues = arrayOf(
        ChapterClip(bell(), .78f, .55f, 2219, .16f),
        ChapterClip(cliff(), .62f, .80f, 1240, .19f),
        ChapterClip(CombatCues.synthesize(CombatCue.SNIPER), .38f, .38f, 2560, .13f),
        ChapterClip(crisis(), .48f, .54f, 372, .10f),
        ChapterClip(CombatCues.synthesize(CombatCue.LMG), .37f, .36f, 1883, .12f),
        ChapterClip(CombatCues.synthesize(CombatCue.DMR), .42f, .38f, 2320, .14f),
        ChapterClip(CombatCues.synthesize(CombatCue.AK), .23f, .43f, 2176, .15f),
    )

    private fun bell(): FloatArray {
        val length = RATE * 11 / 5
        val samples = FloatArray(length)
        val modes = doubleArrayOf(398.0, 594.0, 789.0, 1147.0, 1631.0)
        val gain = doubleArrayOf(.19, .083, .15, .062, .054)
        val fade = doubleArrayOf(2.6, 4.2, 1.82, 5.8, 8.6)
        for (strike in listOf(0, RATE * 74 / 100)) {
            for (index in modes.indices) {
                var phase = 0
                val pitch = phaseStep(modes[index])
                var volume = gain[index] * if (strike == 0) 1.0 else .68
                val decay = exp(-fade[index] / RATE)
                for (frame in strike until length) {
                    val age = frame - strike
                    val attack = minOf(1.0, age / 113.0)
                    val ending = minOf(1.0, (length - frame) / 3500.0)
                    samples[frame] += (wave(phase) * volume * attack * ending).toFloat()
                    phase += pitch
                    volume *= decay
                }
            }
        }
        return samples
    }

    private fun cliff(): FloatArray {
        val noise = SoundNoise(0x594a491)
        val samples = FloatArray(RATE * 9 / 5)
        var rumble = 0f
        var scrape = 0f
        var phase = 0
        val steps = intArrayOf(0, 8000, 16400, 30100)
        val powers = floatArrayOf(.81f, .66f, .52f, .31f)
        for (i in samples.indices) {
            val fresh = noise.next()
            rumble += (fresh - rumble) * .036f
            scrape += (fresh - scrape) * .29f
            val duration = i.toFloat() / samples.size
            val body = minOf(1f, i / 1900f) * (1f - duration) * (1f - duration)
            phase += phaseStep(101.0 - duration * 39)
            var rubble = 0f
            for (index in steps.indices) {
                val age = i - steps[index]
                if (age in 0..7000) {
                    val falloff = 1f - age / 7000f
                    rubble += minOf(1f, age / 78f) * falloff * falloff * powers[index]
                }
            }
            samples[i] = (2.65f * rumble + .31f * wave(phase)) * body + (scrape - rumble) * rubble * .61f
        }
        return samples
    }

    private fun crisis(): FloatArray {
        val length = RATE / 2
        return FloatArray(length) { i ->
            val second = i - RATE / 6
            val age = if (second < 0) i else second
            val energy = minOf(1f, age / 305f) * maxOf(0f, 1f - age / 12300f)
            val rise = minOf(age, 11000)
            val phase = phaseStep(if (second < 0) 196.0 else 247.0) * age + rise * rise / 2
            (.29f * wave(phase) + .08f * wave(phase * 2)) * energy * energy
        }
    }
}
