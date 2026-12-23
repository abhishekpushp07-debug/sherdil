package app.sherdil.ai.squads

import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.Mind
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Why
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.applyHit
import app.sherdil.rules.hostile

/** The states of N022, in the order of alarm, for tests that place one by hand. */
enum class Alarm { ROUTINE, SUSPICIOUS, ALERT, COMBAT, LOST }

private val HERE = Vec2(0.0, 0.0)

/** N022 lets nobody outside it write a state, so the test writes past it. */
private fun place(world: World, foe: Foe, state: State) =
    Mind::class.java.getDeclaredField("state").apply { isAccessible = true }.set(mindOf(world, foe), state)

/** Turns a man alert when he next thinks after he was told, as the real minds do. */
private fun think(world: World) {
    for (foe in world.foes) {
        val from = mindOf(world, foe).state
        val sense = Senses.of(world)[foe]
        if (sense.far || !foe.hostile || sense.aware < Notice.ALERT.aware || from != State.Routine && from !is State.Suspicious) continue
        val to = State.Alert(sense.heard?.at ?: HERE)
        place(world, foe, to)
        world.events += Changed(foe.id, from, to, Why.HEARD)
    }
}

fun man(id: Long, x: Double, y: Double, kind: FoeKind = FoeKind.BANDOOKCHI) = ScenarioFoe(id, kind, Vec2(x, y))

/** A field with the soldier far to the south. */
fun field(vararg men: ScenarioFoe, zones: List<Zone> = emptyList()) =
    Scenario("field", Size(300.0, 300.0), Vec2(150.0, 290.0), foes = men.toList(), zones = zones)

/** Plays a world with real squads, senses and states the test sets by hand, and the shots the test asks for. */
class Trial(val world: World) {
    constructor(scenario: Scenario, vararg squads: List<Long>) :
        this(scenario.with(SquadPlan(squads.mapIndexed { index, men -> PlannedSquad(index + 1L, men) })).world(1))

    /** The soldier hits these foes on these ticks, in the stage where he always fires. */
    val shots = mutableListOf<Pair<Long, Long>>()

    /** Events that other rules raise while the shots fall. */
    val others = mutableListOf<Pair<Long, Event>>()
    private val changes = mutableListOf<Changed>()

    /** How all men stand when they shout, whatever the fight wants. */
    var stance: Stance? = null
    val log = mutableListOf<Pair<Long, Event>>()
    val squads get() = Squads.of(world)
    private val rules = Rules.EMPTY
        .with(Stage.AI) { world ->
            world.events += changes
            changes.clear()
            think(world)
        }
        .withSquads()
        .with(Stage.FIRE) { world ->
            for ((tick, foe) in shots) if (tick == world.tick) applyHit(world, Hit(foe, damage = 20.0, Cause.BULLET, world.soldier.pos, by = 0, Weapon.INSAS))
            stance?.let { for (foe in world.foes) foe.stance = it }
            for ((tick, event) in others) if (tick == world.tick) world.events += event
        }

    fun member(foe: Long) = squads.all.firstNotNullOf { squad -> squad.members.find { it.id == foe } }

    fun alarm(foe: Long) = when (mindOf(world, world.foe(foe)!!).state) {
        State.Routine -> Alarm.ROUTINE
        is State.Suspicious -> Alarm.SUSPICIOUS
        is State.Alert -> Alarm.ALERT
        is State.Combat -> Alarm.COMBAT
        is State.Lost -> Alarm.LOST
    }

    /** The senses keep this to themselves, so the test writes past them. */
    fun saw(foe: Long, tick: Long) = Sense::class.java.getDeclaredField("lastSeenTick").apply { isAccessible = true }.set(sense(foe), tick)

    fun heard(foe: Long, x: Double, y: Double, tick: Long) {
        sense(foe).heard = Heard(Vec2(x, y), tick, radius = 60.0, blur = 15.0)
    }

    fun sense(foe: Long): Sense = Senses.of(world)[foe]

    fun think(foe: Long, alarm: Alarm, about: Vec2 = HERE) {
        val state = when (alarm) {
            Alarm.ROUTINE -> State.Routine
            Alarm.SUSPICIOUS -> State.Suspicious(about)
            Alarm.ALERT -> State.Alert(about)
            Alarm.COMBAT -> State.Combat(about)
            Alarm.LOST -> State.Lost(about)
        }
        val from = mindOf(world, world.foe(foe)!!).state
        if (alarm == Alarm.ROUTINE && from != State.Routine) changes += Changed(foe, from, state, Why.GAVE_UP)
        place(world, world.foe(foe)!!, state)
        if (alarm < Alarm.ALERT) sense(foe).aware = 0.0
    }

    /** On the next tick his own senses put the soldier at this place. */
    fun notices(foe: Long, x: Double, y: Double, level: Notice = Notice.SEEN, why: Why = Why.SAW) {
        val from = mindOf(world, world.foe(foe)!!).state
        think(foe, when (level) { Notice.SUSPICIOUS -> Alarm.SUSPICIOUS; Notice.ALERT -> Alarm.ALERT; Notice.SEEN -> Alarm.COMBAT }, Vec2(x, y))
        changes += Changed(foe, from, mindOf(world, world.foe(foe)!!).state, why)
        sense(foe).aware = level.aware
        if (why == Why.HEARD) heard(foe, x, y, world.tick) else saw(foe, world.tick)
    }

    fun step(ticks: Int = 1) = repeat(ticks) {
        val tick = world.tick
        rules.step(world, Input())
        world.events.mapTo(log) { tick to it }
    }

    inline fun <reified T : Event> all() = log.mapNotNull { (tick, event) -> if (event is T) tick to event else null }

    fun copy() = Trial(world.copy()).also { it.shots += shots }
}
