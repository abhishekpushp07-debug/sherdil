package app.sherdil.rules

/** The controls of one run. An entry holds until the next one, so only changes are kept. */
class InputLog(
    val scenario: String,
    val seed: Long,
    entries: List<Pair<Long, Input>> = emptyList(),
    end: Long = 0,
    val options: Options = Options(),
    start: String? = null,
) {
    private val changes = entries.toMutableList()
    val entries: List<Pair<Long, Input>> get() = changes

    /** The first tick that is not in the log. */
    var end = end
        private set

    /** The fingerprint of the authored world this run began in. Save it with the log, so a changed scenario is refused. */
    var start = start
        private set

    /** Call this just before the step that uses the input. */
    fun record(world: World, input: Input) {
        if (world.status != Status.PLAYING) return
        require(world.seed == seed) { "This log is for seed $seed, not ${world.seed}" }
        require(world.scenarioId == scenario) { "This log is for $scenario, not ${world.scenarioId}" }
        require(world.options == options) { "This log is for $options, not ${world.options}" }
        require(world.tick == end) { "This log ends at tick $end, but the world is at ${world.tick}" }
        if (end == 0L) start = world.startFingerprint()
        if (input != (changes.lastOrNull()?.second ?: Input())) changes += end to input
        end++
    }

    fun play(scenario: Scenario, rules: Rules): World {
        require(scenario.id == this.scenario) { "This log is for ${this.scenario}, not ${scenario.id}" }
        return play(scenario.world(seed, options), rules)
    }

    /** Plays on in this world, which must be just as it was before the first recorded tick. A mission that prepares its own world starts here. */
    fun play(world: World, rules: Rules): World {
        require(world.scenarioId == scenario && world.seed == seed && world.options == options) {
            "This log is for $scenario with seed $seed and $options, not ${world.scenarioId} with ${world.seed} and ${world.options}"
        }
        require(world.tick == 0L) { "A log starts at tick 0, not ${world.tick}" }
        require(start == null || start == world.startFingerprint()) { "This log began in another start of $scenario, with other people, items, cover or setups" }
        val pilot = script(*changes.toTypedArray())
        while (world.tick < end && world.status == Status.PLAYING) rules.step(world, pilot(world))
        return world
    }
}

/** The end of one finished or stopped run. Kills are the soldier's own. */
class Outcome(val world: World, val kills: Int) {
    val status = world.status
    val ticks = world.tick
    val hp = world.soldier.hp
    val fingerprint = world.fingerprint()
}

/** Plays until the run is won or lost, or until the tick limit. */
fun Scenario.run(seed: Long, rules: Rules, pilot: Pilot, maxTicks: Long): Outcome {
    require(maxTicks >= 0) { "A run needs a tick limit of 0 or more, not $maxTicks" }
    val world = world(seed)
    var kills = 0
    while (world.tick < maxTicks && world.status == Status.PLAYING) {
        rules.step(world, pilot(world))
        // Events last one tick, so they are counted here.
        kills += world.events.count { it is Event.Kill && it.who == world.soldier.id && it.target != world.soldier.id }
    }
    return Outcome(world, kills)
}
