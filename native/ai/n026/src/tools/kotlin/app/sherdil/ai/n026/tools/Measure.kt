package app.sherdil.ai.n026.tools

private const val SEEDS = 120L

/** The old fight as balance has it today. Its counts are for people to read, and only what may never happen fails here. */
internal fun measureFight(): String {
    val person = (1..SEEDS).map { Story(it) }
    println(person.joinToString("\n"))
    val fixed = (1..SEEDS).map { Story(it, player = steadyPlayer()) }
    println("He reacts like a person, in 0.35 to 0.7 s: ${counts(person)}")
    println("He always reacts in 0.4 s: ${counts(fixed)}")
    val faults = (person + fixed).flatMap { it.faults }
    check(faults.isEmpty()) { faults.joinToString("; ") }
    return "counted $SEEDS fights with each"
}

private fun counts(stories: List<Story>) =
    "lives ${stories.count { it.lives }}, the squad breaks ${stories.count { it.breaks }}, " +
        "the man near him gives up ${stories.count { it.gaveUpAfter != null }}, complete ${stories.count { it.complete }}"
