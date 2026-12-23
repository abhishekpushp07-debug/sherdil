package app.sherdil.firstnight

import app.sherdil.rules.REACH
import app.sherdil.rules.Shape
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.offeredItem
import kotlin.math.max

/** What the screen shows of the mission. It is made from the world after a tick, and making it changes nothing. */
data class NightView(
    /** Null when the night is over. */
    val step: Step?,
    /** What the screen tells him to do now. */
    val word: Word?,
    /** The next place to go, and how far away it is. */
    val target: Vec2?, val metres: Double?,
    /** Only while he prepares or defends. */
    val secondsLeft: Int?,
    /** From 0 to 100, and only during the defence. */
    val hutHealth: Double?,
    /** In the order of the spots in the plant step. */
    val spots: List<SpotState>,
    /** The devices he carries. */
    val devices: Int,
    /** What the Uthao button sends as Input.take while a finger holds it. Null hides the button. */
    val button: Long?,
    /** How much of the hold is done, from 0 to 1. */
    val progress: Double,
    /** How long the light still burns, or 0. */
    val flareTicks: Int,
    /** The armed men in that light, for the map. */
    val shown: List<Long>,
    /** Who is sent to burn the hut, or does it now. Each of them carries what he needs for it. */
    val burners: List<Long>,
    val goals: Goals,
)

/** The optional goals of the night as they stand now. */
data class Goals(val lowestHealth: Double, val cacheFound: Boolean, val coverKills: Int) {
    val healthKept get() = lowestHealth >= 40.0
    val coverKillsDone get() = coverKills >= 5
}

fun World.nightView(): NightView {
    val night = Night.of(this)
    val step = night.step
    val (target, word) = night.advice(this)
    return NightView(
        step = step,
        word = word,
        target = target,
        metres = target?.let { distance(soldier.pos, it) },
        secondsLeft = when (step) {
            is Step.Plant -> secondsLeft(night.arrived, step.seconds)
            is Step.Defend -> secondsLeft(night.pressure, step.seconds)
            else -> null
        },
        hutHealth = if (step is Step.Defend) night.hutHealth else null,
        spots = night.spots.toList(),
        devices = soldier.devices,
        button = night.button(this),
        progress = night.holding?.let { night.holdNeeded(this, it) }?.let { night.heldTicks.toDouble() / it } ?: 0.0,
        flareTicks = night.flareTicks(this),
        shown = shownByFlare(this),
        burners = night.sentToBurn(this),
        goals = Goals(soldier.lowestHp, night.cacheFound, night.coverKills),
    )
}

/** The world already counts the tick that comes next. */
internal fun World.ticksLeft(since: Long?, length: Int) = max(0, checkNotNull(since) + length + 1 - tick).toInt()

private fun World.secondsLeft(since: Long?, seconds: Int) = (ticksLeft(since, ticks(seconds)) + ticks(1) - 1) / ticks(1)

private val Shape.Box.middle get() = Vec2(x + w / 2, y + h / 2)

/**
 * Where the marker leads and what the text says. They are chosen together, so they never tell him two things.
 * Only a hut that burns calls him out of the trench or away from a mark. Men who come for it are a warning and no more.
 */
private fun Night.advice(world: World): Pair<Vec2?, Word?> = when (step) {
    reach -> reach.at to reach.word
    plant -> openSpot(world) to if (world.soldier.devices == 0) Word.NO_DEVICE else plant.word
    defend -> when {
        burningAt != null -> burningAt to Word.HUT_BURNS
        sentTo(world) != null -> defend.trench?.middle to Word.TRENCH
        warnedAt != null -> openSpot(world) to Word.HUT_THREAT
        ready -> null to defend.word
        world.soldier.devices == 0 -> openSpot(world) to Word.NO_DEVICE
        world.secondsLeft(pressure, defend.seconds) > 0 -> openSpot(world) to Word.OPEN_SPOT
        else -> openSpot(world) to Word.CLOCK_WAITS
    }
    collect -> radioAt to collect.word
    mark -> (if (floor == Floor.ROOF) mark.at else defend.hut.foot) to mark.word
    else -> null to null
}

/** Where the next device goes. When he carries none he must fetch one first. None is ever lost, so there is always one to fetch. */
private fun Night.openSpot(world: World): Vec2? {
    val open = plant.spots.filterIndexed { index, _ -> spots[index] == SpotState.EMPTY }.map { it.at }
    if (open.isEmpty()) return null
    val lying = world.items.filter { it.itemId == DEVICE }.map { it.pos }
    return (if (world.soldier.devices > 0) open else lying.ifEmpty { open }).minByOrNull { distance(world.soldier.pos, it) }
}

/** The nearest thing he can use now. What he already holds the button for keeps it until he lets go. */
private fun Night.button(world: World): Long? {
    if (world.status != Status.PLAYING) return null
    if (holding != null) return holding
    val places = plant.spots.map { it.id to it.at } + (mark.fire to mark.at)
    val usable = places.filter { (id) -> holdNeeded(world, id) != null } +
        listOfNotNull(radioAt?.takeIf { step === collect || step === defend && !clueSeen }?.let { collect.radio to it }) +
        listOfNotNull(offeredItem(world)?.let { it.id to it.pos })
    return usable.map { (id, at) -> id to distance(world.soldier.pos, at) }
        .filter { (id, metres) -> metres <= REACH && inReach(id) }
        .minWithOrNull(compareBy({ it.second }, { it.first }))?.first
}
