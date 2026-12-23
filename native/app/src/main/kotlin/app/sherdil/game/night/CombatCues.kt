package app.sherdil.game.night

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

internal enum class CombatCue {
    PISTOL, SMG, PUMP, INSAS, AK, CARBINE, LMG, DMR, SNIPER, LAUNCHER,
    STEP_SNOW, STEP_WOOD, STEP_GRASS, STEP_EARTH, STEP_ICE, WARN, DRY, STRIKE, DOWN, KIT,
    MAG_OUT, MAG_IN, BOLT_OPEN, BOLT_CLOSE, SHELL_IN, BELT_OPEN, BELT_CLOSE,
}

/** A single bank of original, dry, 48 kHz mono clips. Warm it with the level.
 * Callers borrow the arrays read-only. No playback path runs a synthesizer. */
internal class CombatCues {
    operator fun get(id: CombatCue): FloatArray = clips[id.ordinal]

    companion object {
        internal fun synthesize(id: CombatCue): FloatArray {
            val w = Wave(0x7b147b xor ((id.ordinal + 1) * 0x351dc))
            with(w) {
                when (id) {
                    CombatCue.PISTOL -> report(216, 178, 9900, 16, 24, .28)
                    CombatCue.SMG -> report(184, 151, 7300, 19, 21, .38)
                    CombatCue.PUMP -> report(394, 91, 3100, 42, 78, .87)
                    CombatCue.INSAS -> report(316, 132, 6100, 31, 40, .52)
                    CombatCue.AK -> report(356, 107, 4260, 37, 39, .69)
                    CombatCue.CARBINE -> report(271, 155, 7670, 27, 31, .56)
                    CombatCue.LMG -> {
                        report(420, 90, 3720, 51, 54, .84)
                        latch(68, .12, 2140)
                        latch(83, .07, 4570)
                    }
                    CombatCue.DMR -> report(377, 112, 7950, 41, 58, .64)
                    CombatCue.SNIPER -> report(506, 81, 5100, 62, 105, .96)
                    CombatCue.LAUNCHER -> {
                        report(538, 65, 1820, 69, 96, 1.05)
                        noise(18, 94, 120, 700, .37, 14)
                    }
                    CombatCue.STEP_SNOW, CombatCue.STEP_ICE, CombatCue.STEP_GRASS,
                    CombatCue.STEP_EARTH, CombatCue.STEP_WOOD -> footstep(id)
                    CombatCue.KIT -> {
                        // Canvas moves on contact, then the buckles settle against the bag.
                        open(141)
                        noise(0, 17, 180, 1450, .52)
                        latch(21, .43, 1710)
                        latch(36, .29, 2370)
                        latch(63, .14, 1830)
                    }
                    CombatCue.MAG_OUT -> {
                        open(220)
                        // Catch, spring pressure, then the box sliding past the lip.
                        latch(0, .81, 3120)
                        mode(3, 460, 13, .27)
                        noise(7, 54, 410, 2900, .55, 21)
                        noise(53, 32, 725, 5020, .29, 15)
                        latch(101, .32, 1850)
                    }
                    CombatCue.MAG_IN -> {
                        open(155)
                        noise(0, 9, 90, 1310, .94)
                        mode(0, 220, 18, .44)
                        mode(1, 530, 11, .24)
                        latch(7, .84, 3200)
                        latch(22, .31, 2170)
                    }
                    CombatCue.BOLT_OPEN -> {
                        open(178)
                        latch(0, .71, 2390)
                        noise(1, 30, 1100, 7510, .49, 4)
                        mode(3, 811, 23, .18)
                        latch(44, .56, 3500)
                        noise(45, 19, 180, 1980, .40)
                    }
                    CombatCue.BOLT_CLOSE -> {
                        open(138)
                        latch(0, 1.0, 3610)
                        mode(1, 322, 15, .51)
                        noise(2, 8, 240, 2530, .82)
                        latch(12, .52, 2840)
                    }
                    CombatCue.SHELL_IN -> {
                        open(119)
                        noise(0, 9, 670, 4530, .84)
                        mode(2, 612, 10, .33)
                        latch(19, .59, 2430)
                        mode(22, 1180, 9, .17)
                    }
                    CombatCue.BELT_OPEN -> {
                        open(262)
                        latch(0, .89, 1310)
                        mode(1, 345, 25, .43)
                        noise(4, 35, 340, 4500, .42)
                        // Individual links settle at irregular intervals as tension comes off.
                        latch(42, .63, 4250)
                        latch(69, .56, 3120)
                        latch(94, .49, 3570)
                        latch(117, .31, 4300)
                        latch(138, .20, 3400)
                    }
                    CombatCue.BELT_CLOSE -> {
                        open(236)
                        noise(0, 10, 95, 1610, .99)
                        mode(1, 207, 32, .46)
                        mode(2, 411, 26, .37)
                        latch(5, .87, 1870)
                        latch(33, .31, 3180)
                        mode(40, 720, 24, .18)
                        latch(52, .31, 2900)
                    }
                    CombatCue.DRY -> {
                        open(103)
                        latch(0, .91, 2790)
                        latch(14, .49, 3840)
                    }
                    CombatCue.STRIKE -> {
                        open(212)
                        noise(0, 6, 630, 7800, .83)
                        noise(1, 24, 90, 900, .72)
                        mode(1, 138, 22, .52)
                        latch(24, .11, 3400)
                    }
                    CombatCue.WARN -> {
                        open(308)
                        // Two short, pitched gear strikes audible through a mono phone speaker.
                        for (at in intArrayOf(0, 104)) {
                            noise(at, 9, 850, 5700, .41)
                            mode(at, if (at == 0) 960 else 1420, 31, .61)
                            mode(at, 2360, 19, .26)
                        }
                    }
                    CombatCue.DOWN -> {
                        open(572)
                        noise(0, 70, 75, 550, .35)
                        mode(0, 155, 72, .42)
                        mode(159, 102, 86, .52)
                        mode(159, 204, 69, .17)
                    }
                }
                return finish()
            }
        }

        private val clips = Array(CombatCue.entries.size) { synthesize(CombatCue.entries[it]) }
    }
}

private const val PER_MS = 48
private const val RAD = 2.0 * PI / 48_000

private class Wave(private var state: Int) {
    private lateinit var data: FloatArray

    fun open(ms: Int) { data = FloatArray(ms * PER_MS) }

    private fun random(): Double {
        var x = state
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        state = x xor (x shl 5)
        return state / 2147483648.0
    }

    /** Difference of two one-pole bands. Exponential release; times in ms. */
    fun noise(at: Int, decay: Int, low: Int, high: Int, gain: Double, attack: Int = 0) {
        val start = at * PER_MS
        val stop = minOf(data.size, start + 7 * decay * PER_MS)
        val fast = 1.0 - exp(-RAD * high)
        val slow = 1.0 - exp(-RAD * low)
        val release = exp(-1.0 / (decay * PER_MS))
        var env = gain / sqrt(fast)
        var a = .0
        var b = .0
        val ramp = 1.0 / maxOf(3, attack * PER_MS)
        for (i in start until stop) {
            val x = random()
            a += fast * (x - a)
            b += slow * (x - b)
            data[i] += ((a - b) * env * minOf(1.0, (i - start) * ramp)).toFloat()
            env *= release
        }
    }

    /** Resonant decay evaluated by a two-sample recurrence. */
    fun mode(at: Int, hz: Int, decay: Int, gain: Double) {
        val start = at * PER_MS
        val stop = minOf(data.size, start + 7 * decay * PER_MS)
        val r = exp(-1.0 / (decay * PER_MS))
        val a = 2 * r * cos(RAD * hz)
        val b = r * r
        var prev = -sin(RAD * hz) * gain
        var now = .0
        for (i in start until stop) {
            data[i] += now.toFloat()
            val next = a * now - b * prev
            prev = now
            now = next
        }
    }

    fun latch(at: Int, level: Double, hz: Int) {
        noise(at, 2, 1060, 10600, level)
        mode(at, hz, 5, level * .35)
        mode(at + 1, hz * 13 / 8, 3, level * .16)
        noise(at + 4, 3, 240, 2870, level * .55)
    }

    fun report(ms: Int, body: Int, edge: Int, decay: Int, cycle: Int, weight: Double) {
        open(ms)
        // Pressure front, port blast, short chest resonance, then a diffuse tail.
        noise(0, 4, edge / 5, edge, 1.06)
        noise(0, 13, 350, edge / 2, .72)
        noise(1, decay, body, body * 7, weight, 1)
        mode(0, body * 3, 6, .28)
        mode(1, body, decay / 2, weight * .83)
        noise(6, decay * 3 / 2, 54, body * 3, weight * .54, 4)
        noise(14, decay, 420, edge / 2, .19, 5)
        latch(cycle, .17, edge / 2 + 180)
        // Close reflections, distinct from the mixer's distant mountain return.
        for (i in data.lastIndex downTo 14 * PER_MS) {
            data[i] += data[i - 14 * PER_MS] * .13f - data[i - 9 * PER_MS] * .18f
        }
    }

    fun footstep(surface: CombatCue) {
        open(254)
        val wood = surface == CombatCue.STEP_WOOD
        val grass = surface == CombatCue.STEP_GRASS
        // Heel load and delayed toe compression.
        noise(0, 15, 70, 440, .51, 1)
        mode(1, if (wood) 153 else 102, 13, .34)
        noise(45, 22, 95, 510, .22, 5)
        when (surface) {
            CombatCue.STEP_WOOD -> {
                mode(0, 182, 48, .59)
                mode(2, 317, 26, .28)
                mode(47, 182, 21, .21)
                noise(0, 6, 690, 4450, .49)
                noise(78, 17, 390, 870, .05, 7)
            }
            CombatCue.STEP_ICE -> {
                noise(0, 7, 920, 7400, .63)
                mode(2, 2050, 18, .15)
                noise(34, 45, 2300, 12600, .32, 19)
                noise(86, 17, 1530, 8800, .26, 7)
            }
            CombatCue.STEP_SNOW -> {
                noise(0, 39, 230, 2170, .35, 6)
                noise(49, 36, 420, 3380, .26, 8)
                // Clusters of snow crystals collapsing a few milliseconds apart.
                repeat(27) {
                    val t = (58.0 + random() * 58).toInt()
                    noise(t, 2, 1250, 5850, .18 + random() * .1)
                }
            }
            else -> {
                noise(4, 29, 150, 1080, .29, 5)
                noise(39, 35, 350, if (grass) 1490 else 2450, .25, 11)
                repeat(if (grass) 6 else 12) {
                    val t = (61 + random() * 58).toInt()
                    noise(t, if (grass) 8 else 2, 820, if (grass) 2240 else 4200, .12, 1)
                }
            }
        }
    }

    fun finish(): FloatArray {
        var mean = .0
        var peak = .00001
        for (i in data.indices) {
            mean += .003 * (data[i] - mean)
            val x = data[i] - mean
            val y = x / (1.0 + .46 * abs(x))
            val fade = minOf(1.0, (data.lastIndex - i) / (18.0 * PER_MS))
            data[i] = (y * fade).toFloat()
            peak = maxOf(peak, abs(y))
        }
        val gain = (.90 / peak).toFloat()
        for (i in data.indices) data[i] *= gain
        return data
    }
}
