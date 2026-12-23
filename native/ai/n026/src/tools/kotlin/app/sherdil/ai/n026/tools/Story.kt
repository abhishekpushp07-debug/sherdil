package app.sherdil.ai.n026.tools

import app.sherdil.ai.n026.Escaped
import app.sherdil.ai.n026.Morale
import app.sherdil.ai.n026.NerveLevel
import app.sherdil.ai.n026.NerveLost
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.Mood
import app.sherdil.ai.squads.Squads
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Pilot
import app.sherdil.rules.Posture
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight

/** The fight lasts two minutes at most, and fifteen seconds after the break everything is settled. */
private const val MOST_TICKS = 120L * 30
private const val AFTERMATH = 15L * 30

/** He leaves within a metre of the door, and his last tick at four metres a second takes him there. */
private const val LAST_STEP = 1.0 + 4.0 / 30 + 1e-6

/** The man by the door took 243 ticks at most, search and turn included. At half his speed he needs 376 or more. */
private const val LONGEST_RUN = 300L

/** The breaking scene played to its end on one seed, and what happened in it. The player reacts like a person unless told otherwise. */
class Story(val seed: Long, rules: Rules = Rules.BASE.withMorale(), player: Pilot = steadyPlayer(reaction = humanReaction(seed))) {
    private val world = breakingScene().world(seed)
    private val me = world.soldier.id
    private val log = mutableListOf<Event>()

    /** What our rules must never do, on any seed. */
    val faults = mutableListOf<String>()

    var brokenAt: Long? = null
        private set

    /** Ticks from the break until the man near the soldier gave up. */
    var gaveUpAfter: Long? = null
        private set

    /** Ticks from the break until the man by the door was gone. */
    var lastRun: Long? = null
        private set

    /** Ticks in which they fought him before they broke. */
    var engagedTicks = 0
        private set

    /** The man near him could have given up at the end of the last tick. Someone who has only just stood up has one tick more. */
    private var cornered = false

    init {
        while (world.status == Status.PLAYING && world.tick < (brokenAt?.plus(AFTERMATH) ?: MOST_TICKS)) {
            val before = world.foes.associate { it.id to it.pos }
            val prisoners = world.foes.filter { it.surrendered }.map { it.id }
            val morale = Morale.of(world)[1]?.morale
            rules.step(world, player(world))
            log += world.events
            judge(before)
            fault("The soldier hit a prisoner", world.events.any { it is Event.Hit && it.who == me && it.target in prisoners })
            if (!breaks && Squads.of(world).all.single().state == Mood.ENGAGED) {
                engagedTicks++
                fault("They found their nerve in the middle of the fight", morale != null && Morale.of(world)[1]!!.morale > morale)
            }
        }
        val levels = log.filterIsInstance<NerveLost>().map { it.level }
        fault("They broke in the order $levels", levels != listOf(NerveLevel.SHAKEN, NerveLevel.BROKEN).take(levels.size))
        fault("Someone was killed twice: $killed", killed.toSet().size != killed.size)
        fault("Somebody neither got away nor gave up", lives && breaks && world.foes.any { it.hostile && it.hp > 0.0 })
        fault("Deeds were recorded: ${Morale.of(world).deeds}", Morale.of(world).deeds.isNotEmpty())
    }

    private fun fault(what: String, wrong: Boolean) {
        if (wrong) faults += "seed $seed: $what"
    }

    private fun judge(before: Map<Long, Vec2>) {
        if (NerveLost(1, NerveLevel.BROKEN) in world.events) brokenAt = world.tick
        for ((who) in world.events.filterIsInstance<Surrendered>()) {
            val metres = world.foe(who)?.let { distance(it.pos, world.soldier.pos) }
            fault("Man $who gave up without a break", !breaks)
            fault("Man $who gave up $metres m from the soldier", metres == null || metres > 20.0)
        }
        val man = world.foe(NEAR)
        if (Surrendered(NEAR) in world.events) {
            gaveUpAfter = brokenAt?.let { world.tick - it }
            fault("He did not lay down his one rifle", world.items.filter { man != null && distance(it.pos, man.pos) < 0.01 }.map { it.itemId } != listOf("ak"))
        }
        val still = breaks && man != null && man.hostile && isCornered(man)
        fault("He is cornered and sees the soldier, and does not give up", cornered && still)
        cornered = still
        for ((who) in world.events.filterIsInstance<Escaped>()) {
            val metres = distance(before.getValue(who), DOOR)
            fault("Man $who left $metres m from the door", metres > LAST_STEP)
            if (who == AT_DOOR) lastRun = brokenAt?.let { world.tick - it }
            fault("The man by the door took $lastRun ticks", (lastRun ?: 0) > LONGEST_RUN)
        }
    }

    /** What a broken man near the soldier needs to give up, said here in its own words. */
    private fun isCornered(man: Foe) = man.hp > 0.0 && man.posture == Posture.OPEN && distance(man.pos, world.soldier.pos) <= 20.0 &&
        Senses.of(world)[man].seesNow && lineOfSight(world, world.soldier, man)

    private val killed get() = log.filterIsInstance<Event.Kill>().map { it.target }.filter { it != me }
    private val escaped get() = log.filterIsInstance<Escaped>().map { it.who }
    val shotsAtHim get() = log.count { it is Event.Shot && it.who != me }
    val hitsOnHim get() = log.count { it is Event.Hit && it.target == me }
    val lives get() = world.status == Status.PLAYING
    val breaks get() = brokenAt != null

    /** He lives through a real fight, every marked man is killed or gone, the man near him gives up and the one by the door gets away. */
    val complete get() = lives && breaks && engagedTicks > 30 && hitsOnHim > 0 && gaveUpAfter != null && lastRun != null && (killed + escaped - AT_DOOR).sorted() == MARKED.toList()

    override fun toString() = "seed $seed: ${if (lives) "lives" else "falls"}, break at $brokenAt, killed $killed, got away $escaped, " +
        "gave up ${log.filterIsInstance<Surrendered>().map { it.who }} after $gaveUpAfter, last run $lastRun, shots at him $shotsAtHim, hits $hitsOnHim${if (complete) ", complete" else ""}"
}
