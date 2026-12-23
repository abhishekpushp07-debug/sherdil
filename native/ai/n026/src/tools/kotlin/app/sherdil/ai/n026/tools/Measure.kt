package app.sherdil.ai.n026.tools

private const val SEEDS = 120L

/** The old fight as balance has it today. Its counts are for people to read, and only what may never happen fails here. */
internal fun measureFight(): String {
    val stories = (1..SEEDS).map(::Story)
    println(stories.joinToString("\n"))
    val faults = stories.flatMap { it.faults }
    check(faults.isEmpty()) { faults.joinToString("; ") }
    val (lives, breaks, givesUp, complete) = listOf(
        stories.count { it.lives }, stories.count { it.breaks }, stories.count { it.gaveUpAfter != null }, stories.count { it.complete },
    )
    return "of $SEEDS fights he lives through $lives, the squad breaks in $breaks, the man near him gives up in $givesUp, and $complete stories are complete"
}
