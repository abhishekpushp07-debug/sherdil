package app.sherdil.ai.squads

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.pressure.withPressure
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.SquadRole
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.hostile

/** From the quietest to the most alarmed. */
enum class Mood { CALM, SEARCHING, ENGAGED }

/**
 * Where the soldier was, the tick he was noticed there, and the message that carried the news. The blur is how many
 * metres the place may be off when he was only heard.
 */
data class Contact(val place: Vec2, val seen: Long, val message: Long, val blur: Double = 0.0) {
    /** Newer news replaces older news, and a clear place always replaces a vague one. */
    internal fun beats(held: Contact?) = held == null || beats(held.seen, held.blur)
    internal fun beats(tick: Long, vague: Double) = seen > tick || blur == 0.0 && vague > 0.0

    internal fun digest(into: Digest) = with(into) {
        add(place)
        add(seen)
        add(message)
        add(blur)
    }
}

/** The two halves of the line, as its men see the soldier in front of them. */
enum class Half { LEFT, RIGHT }

/** What a man on the line does now: he shoots from where he is, or he goes forward. */
enum class Order { FIRE, MOVE }

class Member internal constructor(val id: Long, job: SquadRole?) {
    /** Null while he is dead, surrendered or far from the fight. */
    var job = job
        internal set

    /** Null unless he stands on the line of a squad that fights, and knows where the soldier is. */
    var half: Half? = null
        internal set
    var order: Order? = null
        internal set

    /** What this man was told or called out himself. He acts on this and on his own senses, never on the squad's contact. */
    var contact: Contact? = null
        internal set
    internal var voice = Voice.QUIET

    /** What tell() last put into his senses. Anything else there he heard himself. */
    internal var words: Heard? = null

    /** The last cover his squad sent him to. If he left it, it was no good for him. */
    internal var sent: Spot? = null

    /** For so many ticks he has stood on his way because a mate is ahead of him. */
    internal var waited = 0

    internal fun copy() = Member(id, job).also {
        it.half = half
        it.order = order
        it.contact = contact
        it.voice = voice
        it.words = words
        it.sent = sent
        it.waited = waited
    }

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(job)
        add(half)
        add(order)
        addOptional(contact) { it.digest(this) }
        add(voice)
        addOptional(words) {
            add(it.at)
            add(it.tick)
            add(it.radius)
            add(it.blur)
        }
        addOptional(sent) {
            add(it.cover)
            add(it.at)
            add(it.peek)
        }
        add(waited)
    }
}

/** Men who fight together. The members are in id order, and the fallen stay on the list. */
class Squad internal constructor(val id: Long, val members: List<Member>) {
    var state = Mood.CALM
        internal set

    /** The newest contact that a shout or a radio gave this squad. A man who missed it does not know it. */
    var lastKnown: Contact? = null
        internal set

    /** How long the squad has fought since it was last calm. A search between two fights does not count. */
    var combatTicks = 0
        internal set

    /** The call for help that is on the air. */
    internal var call: Call? = null

    /** It has called, and does not call again. */
    internal var called = false

    /** Only a shout or a radio report comes through here. */
    internal fun learn(contact: Contact) {
        if (contact.beats(lastKnown)) lastKnown = contact
    }

    /** The most alarmed man near the fight sets the mood. The squad forgets when it is over for every man. */
    internal fun settle(mood: Mood, over: Boolean) {
        if (mood == Mood.ENGAGED && state == Mood.ENGAGED) combatTicks++
        state = mood
        // A call that nobody made while they fought or searched is not due any more. It takes another fight.
        if (mood == Mood.CALM) combatTicks = minOf(combatTicks, SquadTable.CALL_TICKS - 1)
        if (over) {
            lastKnown = null
            combatTicks = 0
        }
    }

    internal fun copy() = Squad(id, members.map { it.copy() }).also {
        it.state = state
        it.lastKnown = lastKnown
        it.combatTicks = combatTicks
        it.call = call
        it.called = called
    }

    internal fun digest(into: Digest) = with(into) {
        add(id)
        addAll(members) { it.digest(this) }
        add(state)
        addOptional(lastKnown) { it.digest(this) }
        add(combatTicks)
        addOptional(call) { it.digest(this) }
        add(called)
    }
}

/** Every squad in the world, and what its men tell each other. */
class Squads internal constructor(internal val plan: SquadPlan) : Part {
    private val inOrder = mutableListOf<Squad>()
    private val byFoe = hashMapOf<Long, Squad>()

    /** One counter for everything that is said, so an id is never used twice. */
    internal var nextMessage = 1L

    /** Radio reports that have not arrived yet, oldest first. */
    internal val messages = mutableListOf<Message>()

    /** When the newest contact that went out by radio was seen. Every radio man has had it since, so nobody sends it again. */
    internal var aired = -1L

    /** The places the author chose where men may join the fight. */
    val entries: List<EntryPoint> get() = plan.entries

    /** The calls that have brought help, by the ids of their contacts. They stay here after that help has arrived. */
    internal val answered = mutableListOf<Long>()
    internal val helpLeft get() = (plan.reinforcements?.cap ?: 0) - answered.size

    /** Help on its way, oldest first. Each may come in from its tick on, and is due from then. */
    internal val coming = mutableListOf<Waiting>()

    /** In id order. */
    val all: List<Squad> get() = inOrder

    /** The squad of this foe. A man who appeared after this tick's AI stage has none until the next tick. */
    operator fun get(foe: Foe): Squad? = byFoe[foe.id]

    /** Squads whose time has come and who are not in the world yet, in the order they should arrive. */
    val due: List<DueSquad> get() = waiting.map { it.due }
    internal val waiting = mutableListOf<Waiting>()

    /** The next id for a squad. The ids of squads that are still on their way are taken too. */
    internal fun freeId() = maxOf(inOrder.lastOrNull()?.id ?: 0, (waiting + coming).maxOfOrNull { it.id } ?: 0) + 1

    internal fun add(squad: Squad) {
        inOrder.add(inOrder.count { it.id < squad.id }, squad)
        remember(squad)
    }

    /** Takes over these squads in the order they stand in. */
    internal fun restore(squads: List<Squad>) {
        inOrder += squads
        squads.forEach(::remember)
    }

    private fun remember(squad: Squad) {
        for (member in squad.members) byFoe[member.id] = squad
    }

    /** A man nobody planned for forms his own squad. */
    internal fun enlist(world: World) {
        for (foe in world.foes.filter { it.id !in byFoe }.sortedBy { it.id }) {
            add(Squad(freeId(), listOf(Member(foe.id, foe.kind.squad))))
        }
    }

    override fun copy() = Squads(plan).also { copy ->
        copy.restore(all.map { it.copy() })
        copy.nextMessage = nextMessage
        copy.messages += messages
        copy.waiting += waiting
        copy.aired = aired
        copy.answered += answered
        copy.coming += coming
    }

    override fun digest(into: Digest) = with(into) {
        plan.digest(this)
        addAll(all) { it.digest(this) }
        add(nextMessage)
        addAll(messages) { it.digest(this) }
        addAll(waiting) { it.digest(this) }
        add(aired)
        addAll(answered) { add(it) }
        addAll(coming) { it.digest(this) }
    }

    companion object {
        internal const val NAME = "n025"

        /** The squads the rules keep. Before the first tick of a world without a plan this only shows what they will be. */
        fun of(world: World): Squads = world.parts[NAME] as Squads? ?: build(world, SquadPlan())

        /** The squads a rule changes. They are kept from here on. */
        internal fun own(world: World) = of(world).also { world.parts[NAME] = it }

        internal fun build(world: World, plan: SquadPlan) = Squads(plan).also { squads ->
            for (squad in plan.squads) {
                squads.add(Squad(squad.id, squad.members.sorted().map { Member(it, world.foe(it)?.kind?.squad) }))
            }
            squads.enlist(world)
        }
    }
}

/** The foes who are still in this, by id: alive, not surrendered, and not running for an exit. */
internal fun presentFoes(world: World): Map<Long, Foe> {
    val minds = Minds.of(world)
    return world.foes.filter { it.hostile && !minds[it].out }.associateBy { it.id }
}

/** Those of them who are near enough to act. */
internal fun activeFoes(world: World): Map<Long, Foe> {
    val senses = Senses.of(world)
    return presentFoes(world).filterValues { !senses[it].far }
}

/** Squads that talk and act together, on top of pressure. */
fun Rules.withSquads(): Rules = withPressure()
    .with(Stage.AI) { world ->
        val squads = Squads.own(world)
        squads.enlist(world)
        squads.walkOn(world)
        squads.giveJobs(world)
        squads.splitLines(world)
        squads.spread(world)
        squads.keepBehind(world)
        squads.kneel(world)
    }
    .with(Stage.DAMAGE) { world ->
        val squads = Squads.of(world)
        squads.talk(world)
        squads.callForHelp(world)
    }

/**
 * A man keeps going to a place he was told of, however far it is. His own search would give up after half a minute, before
 * he got there. Once he is there, or cannot get closer, he searches like anybody else. This tells him nothing new.
 */
private fun Squads.walkOn(world: World) {
    for (squad in all) for (member in squad.members) {
        val words = member.words ?: continue
        val foe = world.foe(member.id)?.takeIf { it.hostile } ?: continue
        val state = mindOf(world, foe).state as? State.Alert ?: continue
        val sense = Senses.of(world)[foe]
        // He may have met the soldier on the way, or heard something newer. Then he is not going there any more.
        if (sense.heard != words || state.lastKnown != words.at || state.points.isNotEmpty()) continue
        if (world.tick - words.tick < SquadTable.REMIND_TICKS) continue
        sense.heard = words.copy(tick = world.tick).also { member.words = it }
    }
}
