package app.sherdil.firstnight

import app.sherdil.ai.n027.atLevel
import app.sherdil.rules.Calibre
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Digest
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.contains

enum class StepKind(val id: String) {
    REACH("reach"),
    PLANT("plant"),
    DEFEND("defend"),
    COLLECT("collect"),
    MARK("mark"),
    RESCUE("rescue"),
    ESCORT("escort"),
    DESTROY("destroy"),
    KILL("kill"),
    EXTRACT("extract"),
    DEFUSE("defuse"),
    SURVIVE("survive"),
}

/** The chain of this night. These five kinds have rules, and each has its own class of step. */
internal val PLAYED = listOf(StepKind.REACH, StepKind.PLANT, StepKind.DEFEND, StepKind.COLLECT, StepKind.MARK)

/** A marked place for one device. The heading points the device at whoever comes. */
data class Spot(val id: Long, val at: Vec2, val heading: Double)

/**
 * Men who come together. Ticks count from the start of the attack.
 * They wait at the first place until they advance, then go for the goal. A group that hides leaves that place when the light dies.
 */
data class Probe(val men: List<ScenarioFoe>, val enters: Int, val wait: Vec2, val advances: Int, val goal: Vec2, val hide: Vec2 = wait)

/** A hut with two floors in one outline. The stair is a gap in the walls that leads only to the roof, and its foot is outside. */
data class Hut(val walls: Shape.Box, val floor: Shape.Box, val stair: Shape.Box, val foot: Vec2)

/** One thing to do. The id is the key of its words. */
sealed interface Step {
    val id: String
    val kind: StepKind

    data class Reach(override val id: String, val at: Vec2) : Step {
        override val kind get() = StepKind.REACH
    }

    data class Plant(override val id: String, val spots: List<Spot>, val seconds: Int) : Step {
        override val kind get() = StepKind.PLANT
    }

    /**
     * The flare lights a part of the map when the attack begins. The fence falls when it burns out.
     * The marker leads to the middle of the trench first, and anywhere in it will do. This is advice, and nothing waits for him there. Null gives none.
     */
    data class Defend(
        override val id: String, val hut: Hut, val probes: List<Probe>, val seconds: Int, val flare: Shape.Circle, val fence: Long,
        val trench: Shape.Box? = null,
    ) : Step {
        override val kind get() = StepKind.DEFEND
    }

    /** The radio lies where the scout falls. */
    data class Collect(override val id: String, val radio: Long, val scout: Long) : Step {
        override val kind get() = StepKind.COLLECT
    }

    data class Mark(override val id: String, val fire: Long, val at: Vec2) : Step {
        override val kind get() = StepKind.MARK
    }

    /** A step of a later operation. It can be authored, but nothing plays it yet. */
    data class Planned(override val id: String, override val kind: StepKind) : Step {
        init {
            require(kind !in PLAYED) { "Step $id of kind ${kind.id} needs its own places and times" }
        }
    }
}

private fun Shape.Box.corners() = listOf(Vec2(x, y), Vec2(x + w, y + h))

private fun Step.digest(into: Digest) = with(into) {
    add(id)
    add(kind)
    when (val step = this@digest) {
        is Step.Reach -> add(step.at)
        is Step.Plant -> {
            addAll(step.spots) {
                add(it.id)
                add(it.at)
                add(it.heading)
            }
            add(step.seconds)
        }
        is Step.Defend -> {
            for (box in listOf(step.hut.walls, step.hut.floor, step.hut.stair, step.flare)) box.digest(this)
            add(step.hut.foot)
            addAll(step.probes) { it.digest(this) }
            add(step.seconds)
            add(step.fence)
            addOptional(step.trench) { it.digest(this) }
        }
        is Step.Collect -> {
            add(step.radio)
            add(step.scout)
        }
        is Step.Mark -> {
            add(step.fire)
            add(step.at)
        }
        is Step.Planned -> {}
    }
}

private fun Probe.digest(into: Digest) = with(into) {
    addAll(men) { man ->
        add(man.id)
        add(man.kind)
        add(man.pos)
        addOptional(man.routine as? Routine.Patrol) { beat -> addAll(beat.points) { add(it) } }
        add(man.always)
    }
    add(enters)
    add(wait)
    add(advances)
    add(goal)
    add(hide)
}

internal fun ticks(seconds: Int) = seconds * TICKS_PER_SECOND

private val LENGTHS = 3..6

/** What the guard of a half abandoned post has left: one rifle and 60 rounds. The bare scenario gives more. */
private fun dress(man: Soldier) {
    man[Slot.SIDE] = null
    for (calibre in Calibre.entries) man.ammo.take(calibre, man.ammo[calibre])
    man.ammo.add(Calibre.MM556, 40)
    addToBag(man, "bandage", 2)
}

/**
 * A map and the chain of steps to play on it. Men of a probe are not in the scenario, because they come later.
 * The cache is the hidden thing worth finding.
 */
data class Mission(val scenario: Scenario, val steps: List<Step>, val cache: Long? = null) {
    /** Everyone he can meet, from the first tick to the last. */
    val roster = scenario.foes + steps.filterIsInstance<Step.Defend>().flatMap { it.probes }.flatMap { it.men }

    /**
     * One number for all that the mission adds to its map. A save or a log with another number belongs to another edition of
     * the night. The words for the player do not count.
     */
    val content = Digest().apply {
        addAll(steps) { it.digest(this) }
        // The night looks for the hidden thing where the scenario puts it, and a save keeps it where it was.
        addOptional(cache) { id ->
            add(id)
            addOptional(scenario.items.find { it.id == id }) { add(it.pos) }
        }
    }.value

    /** The scenario with everyone and everything that comes later, so their ids are reserved from the start. */
    private val whole = scenario.copy(
        foes = roster,
        items = scenario.items + steps.filterIsInstance<Step.Collect>().map { ScenarioItem(it.radio, "radio", scenario.soldier) },
    )

    /** Everything that stops this mission from being played, in words an author can act on. */
    fun problems(): List<String> = whole.problems() + markerProblems() + buildList {
        if (steps.size !in LENGTHS) add("A mission has ${LENGTHS.first} to ${LENGTHS.last} steps, not ${steps.size}")
        if (cache != null && scenario.items.none { it.id == cache }) add("There is no hidden thing $cache")
        steps.groupingBy { it.id }.eachCount().filterValues { it > 1 }.keys.forEach { add("Step $it is there twice") }
        for (step in steps) when (step) {
            is Step.Reach -> if (step.at !in scenario.size) add("Step ${step.id} is outside the map")
            is Step.Plant -> if (step.spots.isEmpty()) add("Step ${step.id} has no spots")
            is Step.Defend -> {
                if (step.probes.any { it.men.isEmpty() }) add("Step ${step.id} has a group with no men")
                if (step.trench != null && step.trench.corners().any { it !in scenario.size }) add("The trench of step ${step.id} is outside the map")
                if (scenario.cover.none { it.id == step.fence }) add("Step ${step.id} has no fence ${step.fence}")
            }
            is Step.Collect -> if (roster.none { it.id == step.scout }) add("Nobody has the scout's id ${step.scout}")
            else if (scenario.foes.any { it.id == step.scout }) add("No group brings the scout ${step.scout}")
            else -> {}
        }
    }

    /** Markers are places and not things, but the take button names them by id like everything else. */
    private fun markerProblems(): List<String> {
        val markers = steps.flatMap { step ->
            when (step) {
                is Step.Plant -> step.spots.map { it.id to it.at }
                is Step.Mark -> listOf(step.fire to step.at)
                else -> emptyList()
            }
        }
        val placed = whole.cover.mapNotNull { it.id } + whole.items.map { it.id } + whole.foes.map { it.id }
        val ids = placed + markers.map { it.first }
        return markers.flatMap { (id, at) ->
            buildList {
                if (ids.count { it == id } > 1) add("Duplicate id $id")
                // The world numbers new things from above the highest placed id.
                if (id !in 1..<(placed.maxOrNull() ?: 0)) add("Marker $id is not below the highest placed id")
                if (at !in scenario.size) add("Marker $id is outside the map")
            }
        }.distinct()
    }

    /**
     * This night with as many men as the level asks for. Every group and the guards are counted for themselves, so none is left
     * out, and a copy joins the group and the squad of his original. Seed and level always give the same men.
     */
    fun atLevel(seed: Long, difficulty: Difficulty): Mission {
        // Everyone else counts as always there while one group is scaled. The ids of the copies go on from group to group.
        var all = whole
        fun scaled(group: List<ScenarioFoe>): List<ScenarioFoe> {
            val others = all.foes - group.toSet()
            val scaled = all.copy(foes = group + others.map { it.copy(always = true) }).atLevel(seed, difficulty)
            val men = scaled.foes.filter { man -> others.none { it.id == man.id } }
            all = all.copy(foes = others + men, setups = scaled.setups)
            return men
        }
        val guards = scaled(scenario.foes)
        val steps = steps.map { step -> if (step is Step.Defend) step.copy(probes = step.probes.map { it.copy(men = scaled(it.men)) }) else step }
        return copy(scenario = scenario.copy(foes = guards, setups = all.setups, level = difficulty), steps = steps)
    }

    /** The world on the first tick, with the men of its level. Everything that comes later keeps its id. */
    fun start(seed: Long, options: Options = Options()): World {
        // Before the men are copied, because that needs a map that can be played.
        requirePlayable()
        return atLevel(seed, options.difficulty).open(seed, options)
    }

    private fun requirePlayable() {
        val problems = problems()
        require(problems.isEmpty()) { "Invalid mission ${scenario.id}: ${problems.joinToString()}" }
    }

    private fun open(seed: Long, options: Options): World {
        requirePlayable()
        val world = whole.world(seed, options)
        world.foes.removeAll { man -> scenario.foes.none { it.id == man.id } }
        world.items.removeAll { thing -> scenario.items.none { it.id == thing.id } }
        // The setups have seen everyone. They begin again without the men who come later.
        for (setup in scenario.setups) world.parts[setup.name] = setup.make(world)
        world.parts[Night.NAME] = Night(this, seed)
        dress(world.soldier)
        return world
    }

    /** Plays a recorded run again from the right start. The rules come without the mission's own, as in an attempt. */
    fun replay(log: InputLog, rules: Rules): World {
        require(log.scenario == scenario.id) { "This log is for ${log.scenario}, not ${scenario.id}" }
        return log.play(start(log.seed, log.options), rules.withNight())
    }
}
