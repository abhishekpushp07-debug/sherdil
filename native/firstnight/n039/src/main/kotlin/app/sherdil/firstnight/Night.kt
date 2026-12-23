package app.sherdil.firstnight

import app.sherdil.ai.minds.mindOf
import app.sherdil.firstnight.loss.Post
import app.sherdil.firstnight.loss.withLossRecord
import app.sherdil.rules.Action
import app.sherdil.rules.Cause
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.Player
import app.sherdil.rules.REACH
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Stick
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import java.util.TreeMap

/** How close to the marker he must come. */
private const val ARRIVAL_METRES = 3.0
private const val PLACE_TICKS = 60
private const val LIGHT_TICKS = 90

/** The map is flat, so the mission remembers which floor of the hut he is on. */
enum class Floor { OUTSIDE, ROOM, ROOF }

/** A spent device still fills its spot. */
enum class SpotState { EMPTY, ARMED, SPENT }

sealed interface NightEvent : Event {
    data class StepDone(val step: String) : NightEvent

    data class DevicePlaced(val spot: Long) : NightEvent
    data class DeviceFired(val spot: Long) : NightEvent

    /** The attack begins. */
    data object FlareUp : NightEvent
    data class Entered(val foe: Long) : NightEvent

    /** The clock stands at zero, but a mark is still open and men still attack. It comes once, for a voice. */
    data object MarkOpen : NightEvent

    /** These men turn back, because the post is safe. The first of them calls "Peeche hato!", "पीछे हटो!" or "Fall back!". */
    data class BrokeOff(val men: List<Long>) : NightEvent

    /** These two of a group set off to burn the hut. */
    data class BurnersSent(val men: List<Long>) : NightEvent

    /** They are near, and one of them shouts. The warning begins. */
    data class HutThreatened(val men: List<Long>) : NightEvent

    /** The first harm to the hut since the last warning was over. */
    data class HutBurning(val men: List<Long>) : NightEvent

    /** The warning is over. */
    data object HutSafe : NightEvent

    /** The post is lost although the soldier still stands. */
    data object HutBurnt : NightEvent

    /** He saw the scout's radio before he could take it. */
    data object ClueSeen : NightEvent
}

/**
 * What has happened in the mission so far. These are facts only. The step, the clocks and the prompts follow from them.
 * The mission has the men of its level, and the seed says which men those are.
 */
class Night(val mission: Mission, internal val seed: Long = 0) : Part {
    init {
        require(mission.steps.map { it.kind } == PLAYED) { "Only a chain of ${PLAYED.joinToString { it.id }} can be played" }
    }

    val reach = mission.steps[0] as Step.Reach
    val plant = mission.steps[1] as Step.Plant
    val defend = mission.steps[2] as Step.Defend
    val collect = mission.steps[3] as Step.Collect
    val mark = mission.steps[4] as Step.Mark

    /** The hidden thing, when the map has one. */
    internal val cache = mission.scenario.items.find { it.id == mission.cache }

    /** The tick he reached the armoury, and the tick the attack began. */
    var arrived: Long? = null
        internal set
    var pressure: Long? = null
        internal set

    /** In the order of the spots in the plant step. */
    val spots: List<SpotState> get() = spotStates
    internal val spotStates = MutableList(plant.spots.size) { SpotState.EMPTY }
    val ready get() = SpotState.EMPTY !in spots

    /** Men beside the hut, summed over the ticks of the attack. */
    internal var hutLoss = 0

    /** The last tick on which a man was near to burn the hut or did it harm, as long as he is warned of it. */
    internal var warnedAt: Long? = null

    /** Where the first of them stood when the harm began. Null while they only come. */
    internal var burningAt: Vec2? = null

    /** Where each man who has come is sent. It says nothing about the soldier. A man who has fallen keeps his entry, so he never comes back. */
    val orders: Map<Long, Vec2> get() = givenOrders
    internal val givenOrders = TreeMap<Long, Vec2>()

    /** He has been in the trench since the game sent him there. From then on his place is his own choice. */
    internal var wasInTrench = false
    var postHeld = false
        internal set
    var radioAt: Vec2? = null
        internal set

    /** Where the radio would lie if the scout were gone now. A man who runs away drops it where he begins to run. */
    internal var scoutAt: Vec2? = null
    var clueSeen = false
        internal set
    var radioHeld = false
        internal set
    var lit = false
        internal set
    var floor = Floor.OUTSIDE
        internal set

    /** What he holds the button for, and for how many ticks he has held it. */
    var holding: Long? = null
        internal set
    var heldTicks = 0
        internal set

    /** His health at the end of the last tick, to notice a loss that no hit explains. */
    internal var health = Player.HP

    /** The optional goals, apart from his lowest health, which the soldier carries. A retry takes them back to what they were at the start of the step. */
    var cacheFound = false
        internal set
    var coverKills = 0
        internal set

    /** What he must do now, or null when the night is over. */
    val step: Step? get() = when {
        arrived == null -> reach
        pressure == null -> plant
        !postHeld -> defend
        !radioHeld -> collect
        !lit -> mark
        else -> null
    }

    override fun copy() = Night(mission, seed).also {
        it.arrived = arrived
        it.pressure = pressure
        it.spotStates.clear()
        it.spotStates += spots
        it.hutLoss = hutLoss
        it.warnedAt = warnedAt
        it.burningAt = burningAt
        it.givenOrders.putAll(orders)
        it.wasInTrench = wasInTrench
        it.postHeld = postHeld
        it.radioAt = radioAt
        it.scoutAt = scoutAt
        it.clueSeen = clueSeen
        it.radioHeld = radioHeld
        it.lit = lit
        it.floor = floor
        it.holding = holding
        it.heldTicks = heldTicks
        it.health = health
        it.cacheFound = cacheFound
        it.coverKills = coverKills
    }

    override fun digest(into: Digest) = with(into) {
        addOptional(arrived) { add(it) }
        addOptional(pressure) { add(it) }
        addAll(spots) { add(it) }
        add(hutLoss)
        addOptional(warnedAt) { add(it) }
        addOptional(burningAt) { add(it) }
        addAll(orders.entries) { (foe, goal) ->
            add(foe)
            add(goal)
        }
        add(wasInTrench)
        add(postHeld)
        addOptional(radioAt) { add(it) }
        addOptional(scoutAt) { add(it) }
        add(clueSeen)
        add(radioHeld)
        add(lit)
        add(floor)
        addOptional(holding) { add(it) }
        add(heldTicks)
        add(health)
        add(cacheFound)
        add(coverKills)
    }

    companion object {
        const val NAME = "n039"
        fun of(world: World) = world.parts.getValue(NAME) as Night
    }
}

/** The mission is judged last, when the health of the soldier and of everyone else is final for the tick. */
fun Rules.withMission(): Rules = with(Stage.MOVE, ::keepToFloor)
    .with(Stage.DAMAGE, ::fireDevices)
    .with(Stage.END, ::playMission)

/** The rules of a whole night. The cause of a loss is written down after everything that can end the run. */
fun Rules.withNight(hut: String = Word.HUT.hinglish) = withMission().withLossRecord { hutAsPost(it, hut) }

/** The name is for the loss screen, in the language of the player. The signal fire stands on the hut and gives it its id. */
private fun hutAsPost(world: World, name: String) = with(Night.of(world)) { Post(mark.fire, name, hutHealth, HUT_HEALTH.toDouble()) }

/*
 * When a finger counts. The button of everything here is Input.take on this tick and on the one before.
 *
 * A press: the thing is asked for now, and nothing at all was before. The hidden thing and the clue need one.
 * A hold: the same thing is asked for on both ticks. A device and the fire count the ticks of one hold, and any gap
 *   starts them at one again. A gap is letting go, another thing, a disturbance, loading or a retry. After the last two
 *   the host forgets the fingers, so what was down before does not count. The run log remembers when that was.
 * Letting go: nothing at all is asked for now, and the thing was before. The radio is his when he pressed it beside it,
 *   held it without leaving, and lets go there. Sliding to something else is not letting go.
 *
 * What he cannot reach is swapped for something that nobody can take. The finger is still down, but for nothing.
 */
private fun World.presses(id: Long) = controls.take == id && lastControls.take == null
private fun World.holds(id: Long) = controls.take == id && lastControls.take == id
private fun World.letsGoOf(id: Long) = controls.take == null && lastControls.take == id

private fun playMission(world: World) {
    val night = Night.of(world)
    night.noteGoals(world)
    // The rules have already ended a run in which he fell, so a loss always comes before a success.
    if (world.status != Status.PLAYING) return
    val before = night.step
    night.takeRadio(world)
    if (before !== night.collect) night.finishHold(world)
    if (before === night.reach && distance(world.soldier.pos, night.reach.at) <= ARRIVAL_METRES) night.arrived = world.tick
    if (night.step === night.plant && (night.ready || world.tick - night.arrived!! >= ticks(night.plant.seconds))) night.pressure = world.tick
    if (night.step === night.defend) night.attack(world)
    if (night.postHeld) night.callOff(world)
    if (night.sentTo(world) != null) night.wasInTrench = world.soldier.pos in checkNotNull(night.defend.trench)
    if (world.status != Status.PLAYING) return
    night.health = world.soldier.hp
    if (night.step === before) return
    world.events += NightEvent.StepDone(checkNotNull(before).id)
    if (night.step == null) world.status = Status.WON
}

/** The trench, from the moment the attack has begun and he has nothing left to place until he has been there. */
internal fun Night.sentTo(world: World) = defend.trench.takeIf { step === defend && !wasInTrench && (ready || world.soldier.devices == 0) }

private fun Night.noteGoals(world: World) {
    val soldier = world.soldier
    // A full bag leaves it where it is, but he has found it.
    if (cache != null && world.presses(cache.id) && distance(cache.pos, soldier.pos) <= REACH) cacheFound = true
    if (soldier.shelter != null) coverKills += world.events.count { it is Event.Kill && it.who == soldier.id && it.cause == Cause.BULLET }
}

/** On the roof only the fire is in reach. Everything else near him on the map lies below his feet. */
internal fun Night.inReach(id: Long) = floor != Floor.ROOF || id == mark.fire

/** The ticks the button must be held for this place, or null when nothing can be done there now. */
internal fun Night.holdNeeded(world: World, id: Long): Int? = when {
    id == mark.fire && step === mark && floor == Floor.ROOF && distance(world.soldier.pos, mark.at) <= REACH -> LIGHT_TICKS
    (step === plant || step === defend) && isOpenSpot(world, id) && world.soldier.devices > 0 -> PLACE_TICKS
    else -> null
}

private fun Night.isOpenSpot(world: World, id: Long): Boolean {
    val index = plant.spots.indexOfFirst { it.id == id }
    return index >= 0 && spots[index] == SpotState.EMPTY && distance(world.soldier.pos, plant.spots[index].at) <= REACH
}

private fun Night.finishHold(world: World) {
    val wanted = world.controls.take
    val needed = wanted?.let { holdNeeded(world, it) }
    if (needed == null || disturbed(world)) {
        holding = null
        heldTicks = 0
        return
    }
    if (holding != wanted || !world.holds(wanted)) heldTicks = 0
    holding = wanted
    if (++heldTicks < needed) return
    holding = null
    heldTicks = 0
    if (wanted == mark.fire) lit = true
    else {
        spotStates[plant.spots.indexOfFirst { it.id == wanted }] = SpotState.ARMED
        world.soldier.spendDevice()
        world.events += NightEvent.DevicePlaced(wanted)
    }
}

/** A push on the stick or a roll counts even when a wall stops him. Lying down does not disturb the work. */
private fun Night.disturbed(world: World): Boolean {
    val soldier = world.soldier
    return Vec2(world.controls.mx, world.controls.my).length >= Stick.WALK || soldier.velocity.length > 0.0 || soldier.action is Action.Roll ||
        soldier.hp < health || world.events.any { it is Event.Hit && it.target == soldier.id }
}

/**
 * The radio lies where the scout fell or was tied, or where he began to run if he got away. If none of this has happened
 * when the post is safe, it lies where he stands then.
 * He takes it by pressing the button beside it and letting go there. Before the post is safe the button only shows him the clue.
 */
private fun Night.takeRadio(world: World) {
    val scout = world.foe(collect.scout)
    if (scout != null && !(scout.hostile && mindOf(world, scout).out)) scoutAt = scout.pos
    // A man who was tied or has got away is not among the foes any more.
    val gone = scout == null || scout.hp <= 0.0
    if (radioAt == null && gone) radioAt = scoutAt
    if (radioAt == null && step === collect) radioAt = scoutAt ?: mission.roster.first { it.id == collect.scout }.pos
    val at = radioAt ?: return
    val near = inReach(collect.radio) && distance(world.soldier.pos, at) <= REACH
    if (step === defend && near && !clueSeen && world.presses(collect.radio)) {
        clueSeen = true
        world.events += NightEvent.ClueSeen
    }
    if (step !== collect) return
    if (near && holding == collect.radio && world.letsGoOf(collect.radio)) radioHeld = true
    val begun = world.presses(collect.radio) || holding == collect.radio && world.holds(collect.radio)
    holding = if (near && begun) collect.radio else null
}

/** The roof of the signal hut above the ground. */
private const val ROOF_METRES = 3.0

/**
 * Room and roof share one place on the map. From outside the stair leads to the roof and the door to the room.
 * Inside, he can leave each floor only the way he came.
 */
private fun keepToFloor(world: World) {
    val night = Night.of(world)
    val hut = night.defend.hut
    val soldier = world.soldier
    val at = soldier.pos
    val way = when {
        at !in hut.walls -> Floor.OUTSIDE
        at in hut.floor -> if (night.floor == Floor.ROOF) Floor.ROOF else Floor.ROOM
        at in hut.stair -> Floor.ROOF
        else -> Floor.ROOM
    }
    if (way == Floor.OUTSIDE || night.floor == Floor.OUTSIDE) night.floor = way
    soldier.raised = if (night.floor == Floor.ROOF) ROOF_METRES else 0.0
    // Nothing reads the button before this. Nobody can take the soldier himself.
    if (world.controls.take?.let(night::inReach) == false) world.controls = world.controls.copy(take = soldier.id)
    if (way == night.floor) return
    val floor = hut.floor
    soldier.pos = Vec2(at.x.coerceIn(floor.x, floor.x + floor.w), at.y.coerceIn(floor.y, floor.y + floor.h))
    soldier.velocity += (soldier.pos - at) * TICKS_PER_SECOND.toDouble()
}
