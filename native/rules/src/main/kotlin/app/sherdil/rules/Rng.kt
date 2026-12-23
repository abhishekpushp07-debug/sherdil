package app.sherdil.rules

/** Seeded random numbers (mulberry32). The rules draw from here and nowhere else. */
class Rng private constructor(internal var state: Int) {
    constructor(seed: Long) : this(seed.toInt())

    /** The next draw, from 0 up to but not including 1. */
    fun next(): Double {
        state += 0x6d2b79f5
        var t = state
        t = (t xor (t ushr 15)) * (t or 1)
        t = t xor (t + (t xor (t ushr 7)) * (t or 61))
        return (t xor (t ushr 14)).toUInt().toDouble() / 4294967296.0
    }

    fun between(low: Double, high: Double) = low + (high - low) * next()

    /** A whole number from 0 up to but not including the limit. */
    fun below(limit: Int): Int {
        require(limit > 0) { "A draw needs a positive limit, not $limit" }
        return (next() * limit).toInt()
    }

    fun <T> pick(from: List<T>): T = from[below(from.size)]

    fun copy() = Rng(state)

    internal fun digest(into: Digest) = into.add(state)
}
