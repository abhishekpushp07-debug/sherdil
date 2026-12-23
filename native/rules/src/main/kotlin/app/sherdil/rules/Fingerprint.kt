package app.sherdil.rules

/** A running 64-bit FNV-1a hash of typed values. Equal states written in the same order give equal results. */
class Digest {
    var value = -0x340d631b7bdddcdbL
        private set

    fun add(bits: Long) {
        for (shift in 0 until 64 step 8) value = (value xor (bits ushr shift and 0xff)) * 0x100000001b3L
    }

    fun add(number: Int) = add(number.toLong())

    /** Every bit counts, except that the two zeros are one number. */
    fun add(number: Double) = add((number + 0.0).toRawBits())

    fun add(flag: Boolean) = add(if (flag) 1 else 0)

    fun add(text: String) {
        add(text.length)
        for (char in text) add(char.code)
    }

    fun add(choice: Enum<*>?) = add(choice?.ordinal ?: -1)

    fun add(point: Vec2) {
        add(point.x)
        add(point.y)
    }

    /** Writes whether the value is there before the value itself, so a gap never looks like a value. */
    fun <T : Any> addOptional(value: T?, write: Digest.(T) -> Unit) {
        add(value != null)
        if (value != null) write(value)
    }

    /** Writes the length first, so neighbouring lists never run together. */
    fun <T> addAll(values: Collection<T>, write: Digest.(T) -> Unit) {
        add(values.size)
        for (value in values) write(value)
    }
}

/**
 * Two worlds with the same fingerprint play on in the same way. A new field in the world belongs here too. Controls and
 * events are left out, because the next step replaces them. Terrain is known by the scenario's id.
 */
fun World.fingerprint(): String = print(parts.entries)

/** The authored world with its setups. A phase may already have made its own empty part before the first tick, and that changes nothing. */
fun World.startFingerprint(): String = print(parts.entries.filter { it.key in authored })

private fun World.print(parts: Collection<Map.Entry<String, Part>>): String {
    val digest = Digest()
    with(digest) {
        add(scenarioId.orEmpty())
        add(size.w)
        add(size.h)
        add(weather)
        addAll(zones) { it.digest(this) }
        addAll(lamps) { add(it) }
        // A map without decks keeps the print it had before there were any.
        if (decks.isNotEmpty()) addAll(decks) { it.digest(this) }
        addAll(lights) {
            add(it.at)
            add(it.radius)
            add(it.until)
        }
        addAll(tied) { add(it) }
        add(seed)
        add(tick)
        add(status)
        addOptional(death) { it.digest(this) }
        add(nextId)
        rng.digest(this)
        add(options.difficulty)
        add(options.autoReload)
        add(options.autoSidearm)
        lastControls.digest(this)
        soldier.digest(this)
        addAll(foes) { it.digest(this) }
        addAll(visible) { add(it) }
        addAll(civilians) { it.digest(this) }
        addAll(items) { it.digest(this) }
        addAll(cover) { it.digest(this) }
        addAll(parts) { (name, part) ->
            add(name)
            part.digest(this)
        }
    }
    return digest.value.toULong().toString(16).padStart(16, '0')
}
