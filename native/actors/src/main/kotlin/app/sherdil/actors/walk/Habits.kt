package app.sherdil.actors.walk

import app.sherdil.rules.DT
import kotlin.math.PI
import kotlin.math.floor

/** The small things that make one man differ from the next while he waits. They depend only on who he is and on the tick. */
internal class Habits(private val id: Long, private val seed: Long) {
    private val breathSeconds = 3.3 + 1.6 * own(1, 0.6180)
    private val breathStart = own(2, 0.7321)
    private val glanceTicks = 125 + 60 * own(3, 0.4142)
    private val glanceStart = own(4, 0.3028)

    /** From 0 to 1. The spread keeps neighbouring ids apart, and a different one for each habit keeps any two men from sharing them all. */
    private fun own(what: Long, spread: Double): Double {
        val share = chance(what) + id * spread
        return share - floor(share)
    }

    private fun chance(what: Long): Double {
        var bits = seed * -0x61c8864680b583ebL + what * -0x4b47d0c5a1a6f3e9L
        bits = (bits xor (bits ushr 30)) * -0x40a7b892e31b1a47L
        bits = (bits xor (bits ushr 27)) * -0x6b2fb644ecceee15L
        return ((bits xor (bits ushr 31)) ushr 11).toDouble() / (1L shl 53)
    }

    /** From -1, empty, to 1, full. He breathes in faster than he breathes out. */
    fun breath(tick: Long): Double {
        val turn = 2 * PI * (tick * DT / breathSeconds + breathStart)
        return StrictMath.sin(turn + 0.35 * StrictMath.sin(turn))
    }

    /** How far he leans his weight to one side, in metres. It goes slowly over and back, never quite in time with his breath. */
    fun shift(tick: Long): Double {
        val turn = 2 * PI * (tick * DT / (2.3 * breathSeconds) + glanceStart)
        return 0.009 * StrictMath.sin(turn + 0.8 * StrictMath.sin(turn))
    }

    /** How far he looks aside, in radians. Once in every few seconds he turns his head, holds it and comes back. */
    fun glance(tick: Long): Double {
        val time = tick / glanceTicks + glanceStart
        val round = floor(time)
        val nature = (round.toLong() + 1) * 8 + 100 * id
        val since = (time - round - 0.1 - 0.3 * chance(nature)) * glanceTicks
        val hold = 22 + 18 * chance(nature + 1)
        val turned = ease(since / 9) * (1 - ease((since - 9 - hold) / 13))
        val aside = 0.45 + 0.45 * chance(nature + 2)
        return if (chance(nature + 3) < 0.5) -aside * turned else aside * turned
    }
}

/** From 0 to 1 with a soft start and a soft end. */
internal fun ease(t: Double): Double {
    val x = t.coerceIn(0.0, 1.0)
    return x * x * (3 - 2 * x)
}
