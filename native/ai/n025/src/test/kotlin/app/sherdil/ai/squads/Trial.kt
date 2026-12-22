package app.sherdil.ai.squads

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Noticed
import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.shootAt

/** The state of mind of each foe. The test sets it by hand, in place of the minds of N022. */
class Heads : Part {
    private val alarms = sortedMapOf<Long, Alarm>()

    /** The place each man was last told to look at. */
    val places = sortedMapOf<Long, Vec2>()

    operator fun get(foe: Long) = alarms[foe] ?: Alarm.ROUTINE
    operator fun set(foe: Long, alarm: Alarm) {
        alarms[foe] = alarm
    }

    override fun copy() = Heads().also {
        it.alarms += alarms
        it.places += places
    }

    override fun digest(into: Digest) = into.addAll(alarms.entries) { (id, alarm) ->
        add(id)
        add(alarm)
    }
}

/** Like the real minds, these turn alert only when they next think, not at the moment they are told. */
object FakeMinds : FoeMinds {
    fun heads(world: World) = world.parts.getOrPut("fake") { Heads() } as Heads

    override fun alarm(world: World, foe: Foe) = heads(world)[foe.id]

    override fun raise(world: World, foe: Foe, at: Vec2) {
        heads(world).places[foe.id] = at
        Senses.of(world)[foe].let { it.aware = maxOf(it.aware, Notice.ALERT.aware) }
    }

    fun think(world: World) {
        for (foe in world.foes) {
            if (Senses.of(world)[foe].aware >= Notice.ALERT.aware && alarm(world, foe) < Alarm.ALERT) heads(world)[foe.id] = Alarm.ALERT
        }
    }
}

fun man(id: Long, x: Double, y: Double, kind: FoeKind = FoeKind.BANDOOKCHI) = ScenarioFoe(id, kind, Vec2(x, y))

/** A field with the soldier far to the south. */
fun field(vararg men: ScenarioFoe, zones: List<Zone> = emptyList()) =
    Scenario("field", Size(300.0, 300.0), Vec2(150.0, 290.0), foes = men.toList(), zones = zones)

/** Plays a world with real squads, senses and minds the test sets by hand, and the shots the test asks for. */
class Trial(val world: World) {
    constructor(scenario: Scenario, vararg squads: List<Long>) :
        this(scenario.world(1, SquadPlan(squads.mapIndexed { index, men -> PlannedSquad(index + 1L, men) })))

    /** The soldier hits these foes on these ticks, in the stage where he always fires. */
    val shots = mutableListOf<Pair<Long, Long>>()

    /** Events that other rules raise while the shots fall. */
    val others = mutableListOf<Pair<Long, Event>>()
    private val noticed = mutableListOf<Noticed>()
    val log = mutableListOf<Pair<Long, Event>>()
    val squads get() = Squads.of(world)
    private val rules = Rules.EMPTY
        .with(Stage.SENSES) { world ->
            world.events += noticed
            noticed.clear()
        }
        .with(Stage.AI, FakeMinds::think)
        .withSquads(FakeMinds)
        .with(Stage.FIRE) { world ->
            for ((tick, foe) in shots) if (tick == world.tick) shootAt(world, world.soldier, Weapon.INSAS, world.foe(foe)!!, chance = 1.0)
            for ((tick, event) in others) if (tick == world.tick) world.events += event
        }

    fun member(foe: Long) = squads.all.firstNotNullOf { squad -> squad.members.find { it.id == foe } }

    fun alarm(foe: Long) = FakeMinds.heads(world)[foe]

    /** The senses keep these two to themselves, so the test writes past them. */
    fun saw(foe: Long, tick: Long) = remember(foe, "lastSeenTick", tick)
    fun heard(foe: Long, x: Double, y: Double, tick: Long) = remember(foe, "heard", Heard(Vec2(x, y), tick, radius = 60.0, blur = 15.0))

    private fun remember(foe: Long, field: String, value: Any) =
        Sense::class.java.getDeclaredField(field).apply { isAccessible = true }.set(sense(foe), value)

    fun sense(foe: Long): Sense = Senses.of(world)[foe]

    fun think(foe: Long, alarm: Alarm) {
        FakeMinds.heads(world)[foe] = alarm
        if (alarm < Alarm.ALERT) sense(foe).aware = 0.0
    }

    /** On the next tick his own senses put the soldier at this place. */
    fun notices(foe: Long, x: Double, y: Double, level: Notice = Notice.SEEN) {
        noticed += Noticed(foe, level, Vec2(x, y))
        think(foe, when (level) { Notice.SUSPICIOUS -> Alarm.SUSPICIOUS; Notice.ALERT -> Alarm.ALERT; Notice.SEEN -> Alarm.COMBAT })
        sense(foe).aware = level.aware
    }

    fun step(ticks: Int = 1) = repeat(ticks) {
        val tick = world.tick
        rules.step(world, Input())
        world.events.mapTo(log) { tick to it }
    }

    inline fun <reified T : Event> all() = log.mapNotNull { (tick, event) -> if (event is T) tick to event else null }

    fun copy() = Trial(world.copy()).also { it.shots += shots }
}
