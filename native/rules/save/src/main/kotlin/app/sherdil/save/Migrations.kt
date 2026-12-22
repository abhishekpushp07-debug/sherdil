package app.sherdil.save

/** Step n turns a payload of format n into one of format n + 1. They work in memory, and the file stays as it is. */
internal val MIGRATIONS: List<(ByteArray) -> ByteArray> = listOf(::addSidearmOption)

/** The format this game writes. */
internal val FORMAT = MIGRATIONS.size + 1

internal fun migrate(format: Int, payload: ByteArray) = MIGRATIONS.drop(format - 1).fold(payload) { old, step -> step(old) }

/** Format 1 held only the reload option, in its first byte. He never drew his pistol by himself then. */
private fun addSidearmOption(old: ByteArray) = old.copyOfRange(0, 1) + 0 + old.copyOfRange(1, old.size)
