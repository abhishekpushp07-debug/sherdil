package app.sherdil.ai.squads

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

enum class Mood { CALM, ENGAGED, SEARCHING }

/** Where the soldier was, the tick he was noticed there, and the message that carried the news. */
data class Contact(val place: Vec2, val seen: Long, val message: Long) {
    internal fun digest(into: Digest) = with(into) {
        add(place)
        add(seen)
        add(message)
    }
}

class Member internal constructor(val id: Long, job: SquadRole?) {
    /** Null while he is dead, surrendered or far from the fight. */
    var job = job
        internal set

    /** What this man was told or called out himself. He acts on this and on his own senses, never on the squad's contact. */
    var contact: Contact? = null
        internal set
    internal var voice = Voice.QUIET

    internal fun copy() = Member(id, job).also {
        it.contact = contact
        it.voice = voice
    }

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(job)
        addOptional(contact) { it.digest(this) }
        add(voice)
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

    /** Only a shout or a radio report comes through here. Older news never replaces newer news. */
    internal fun learn(contact: Contact) {
        if (contact.seen > (lastKnown?.seen ?: -1)) lastKnown = contact
    }

    /** The most alarmed man near the fight sets the mood. The squad forgets only when every man is back at his routine. */
    internal fun settleMood(highest: Alarm, forget: Boolean) {
        val now = when {
            highest >= Alarm.COMBAT -> Mood.ENGAGED
            highest == Alarm.ALERT -> Mood.SEARCHING
            else -> Mood.CALM
        }
        if (now == Mood.ENGAGED && state == Mood.ENGAGED) combatTicks++
        state = now
        if (forget) {
            lastKnown = null
            combatTicks = 0
            for (member in members) member.contact = null
        }
    }

    internal fun copy() = Squad(id, members.map { it.copy() }).also {
        it.state = state
        it.lastKnown = lastKnown
        it.combatTicks = combatTicks
    }

    internal fun digest(into: Digest) = with(into) {
        add(id)
        addAll(members) { it.digest(this) }
        add(state)
        addOptional(lastKnown) { it.digest(this) }
        add(combatTicks)
    }
}

/** Every squad in the world, and what its men tell each other. */
class Squads private constructor(private val plan: SquadPlan) : Part {
    private val byId = sortedMapOf<Long, Squad>()
    private val byFoe = hashMapOf<Long, Squad>()

    /** One counter for everything that is said, so an id is never used twice. */
    internal var nextMessage = 1L

    /** Radio reports that have not arrived yet, oldest first. */
    internal val messages = mutableListOf<Message>()

    /** When the newest contact that went out by radio was seen. Everyone with a radio has it, so nobody sends it again. */
    internal var aired = -1L

    /** In id order. */
    val all: Collection<Squad> get() = byId.values

    /** The squad of this foe. A man who appeared after this tick's AI stage has none until the next tick. */
    operator fun get(foe: Foe): Squad? = byFoe[foe.id]

    /** Squads whose time has come and who are not in the world yet, in the order they should arrive. */
    val due: List<DueSquad> get() = waiting.map { it.due }
    internal val waiting = mutableListOf<Waiting>()

    /** The next id for a squad. The ids of squads that are still on their way are taken too. */
    internal fun freeId() = maxOf(if (byId.isEmpty()) 0 else byId.lastKey(), waiting.maxOfOrNull { it.due.id } ?: 0) + 1

    internal fun add(squad: Squad) {
        byId[squad.id] = squad
        for (member in squad.members) byFoe[member.id] = squad
    }

    /** A man nobody planned for forms his own squad. */
    internal fun enlist(world: World) {
        for (foe in world.foes.filter { it.id !in byFoe }.sortedBy { it.id }) {
            add(Squad(freeId(), listOf(Member(foe.id, foe.kind.squad))))
        }
    }

    override fun copy() = Squads(plan).also { copy ->
        all.forEach { copy.add(it.copy()) }
        copy.nextMessage = nextMessage
        copy.messages += messages
        copy.waiting += waiting
        copy.aired = aired
    }

    override fun digest(into: Digest) = with(into) {
        plan.digest(this)
        addAll(all) { it.digest(this) }
        add(nextMessage)
        addAll(messages) { it.digest(this) }
        addAll(waiting) { it.digest(this) }
        add(aired)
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

/** The foes who can take part, by id: alive, not surrendered, and near enough to be played in full. */
internal fun activeFoes(world: World): Map<Long, Foe> {
    val senses = Senses.of(world)
    return world.foes.filter { it.hostile && !senses[it].far }.associateBy { it.id }
}

/** Squads that talk and act together. Add this after the rules for senses, minds and fighting. */
fun Rules.withSquads(minds: FoeMinds = NoMinds): Rules = this
    .with(Stage.AI) { world ->
        val squads = Squads.own(world)
        squads.enlist(world)
        squads.giveJobs(world)
    }
    .with(Stage.DAMAGE) { world -> Squads.of(world).talk(world, minds) }
