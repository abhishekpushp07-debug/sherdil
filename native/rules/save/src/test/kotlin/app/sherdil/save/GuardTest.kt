package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Moment
import app.sherdil.rules.Part
import app.sherdil.rules.Routine
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class GuardTest {
    @Test
    fun `Guard · nothing in the world is lost by a copy or a save`() = assertEveryFieldIsSaved(fullWorld(), records()::saveAndOpen)

    @Test
    fun `Guard · an empty pocket is no obstacle, and whatever is captured opens again`() {
        val world = fullWorld().also { for (calibre in Calibre.entries) it.soldier.ammo.take(calibre, 150) }
        assertEveryFieldIsSaved(world, records()::saveAndOpen)
    }

    private fun assertCaught(by: String, check: () -> Unit) {
        assertContains(assertFailsWith<AssertionError>("Nobody noticed $by", check).message.orEmpty(), by)
    }

    @Test
    fun `Guard · a save that forgets one thing is caught by its name`() {
        val forgetful = listOf<Pair<String, (World) -> Unit>>(
            "visible" to { it.visible.clear() },
            "guns[1]" to { it.soldier[Slot.LONG1] = null },
            "rounds[2]" to { it.soldier.ammo.take(Calibre.MM762, 1) },
            "rng.state" to { it.resumeAt(Moment(it.tick, 0, it.moment.lastControls)) },
            // These two are right in the sample world itself, so only a change can show them.
            "Body.hp" to { it.soldier.hp = 61.5 },
            "Soldier.action" to { if (it.soldier.action is Action.Roll) it.soldier.action = null },
        )
        for ((name, forget) in forgetful) assertCaught(name) {
            assertEveryFieldIsSaved(fullWorld()) { records().saveAndOpen(it).also(forget) }
        }
    }

    // What another module can get wrong in its own part.

    sealed interface Mood {
        data object Calm : Mood
        data class Angry(val level: Int) : Mood
    }

    class Mind(var mood: Mood = Mood.Angry(2), var route: List<Long> = listOf(3, 4), var tired: Long? = 5) : Part {
        override fun copy() = Mind(mood, route, tired)
        override fun digest(into: Digest) = with(into) {
            add((mood as? Mood.Angry)?.level ?: -1)
            addAll(route) { add(it) }
            addOptional(tired) { add(it) }
        }
    }

    /** It was written before anybody could be calm. */
    private object MindCodec : PartCodec<Mind> {
        override val name = "mind"
        override val version = 1
        override fun write(part: Mind, to: SaveWriter) {
            to.int((part.mood as Mood.Angry).level)
            to.list(part.route) { long(it) }
            to.optional(part.tired) { long(it) }
        }

        override fun read(from: SaveReader, version: Int) = Mind(Mood.Angry(from.int()), from.list { long() }, from.optional { long() })
    }

    @Test
    fun `Guard · a new kind of a sealed type that the codec does not know is caught`() = assertCaught("Mind.mood") {
        assertPartIsSaved(MindCodec, Mind())
    }

    /** Loses nothing, because only what the guard says about the part matters here. */
    private class Perfect : PartCodec<Part> {
        override val name = "part"
        override val version = 1
        private val written = ArrayList<Part>()
        override fun write(part: Part, to: SaveWriter) = to.int(written.size).also { written += part.copy() }
        override fun read(from: SaveReader, version: Int) = written[from.int()].copy()
    }

    private fun guard(part: Part) = assertPartIsSaved(Perfect(), part)

    @Test
    fun `Guard · a list with one entry proves nothing about its order`() {
        guard(Mind())
        assertCaught("the order of Mind.route") { guard(Mind(route = listOf(3))) }
        assertCaught("two different values of it into the Mind you passed") { guard(Mind(route = listOf(3))) }
    }

    @Test
    fun `Guard · a part that points at a foe is caught, because the foe comes back as somebody else`() {
        class Hunter(val foe: Foe) : Part {
            override fun copy() = Hunter(foe.copy())
            override fun digest(into: Digest) = Unit
        }
        val world = sampleWorld()
        world.parts["hunter"] = Hunter(world.foes[0])
        assertCaught("foe is the same as world.foes[0]") { assertEveryFieldIsSaved(world) { it.copy() } }
    }

    @Test
    fun `Guard · a part whose copy shares its list with the live part is caught`() {
        class Shallow(val seen: MutableList<Long> = mutableListOf(1, 2)) : Part {
            override fun copy() = Shallow(seen)
            override fun digest(into: Digest) = Unit
        }
        assertCaught("seen") { guard(Shallow()) }
    }

    @Test
    fun `Guard · an open type that is always empty in the sample proves nothing`() {
        class Leader(var body: Foe? = null) : Part {
            override fun copy() = Leader(body?.copy())
            override fun digest(into: Digest) = Unit
        }
        assertCaught("Leader.body") { guard(Leader()) }
    }

    @Test
    fun `Guard · a part that its codec loses is caught, and the message says where to look`() {
        val forgetful = object : MemoryCodec() {
            override fun read(from: SaveReader, version: Int) = super.read(from, version).also { it.lastSeen.replaceAll { _, _ -> 1.5 } }
        }
        val memory = Memory(sortedMapOf(5L to 1.5))
        assertPartIsSaved(MemoryCodec(), memory)
        assertCaught("Memory.lastSeen is not saved, so write and read it in the part's codec") { assertPartIsSaved(forgetful, memory) }
    }

    private class Codec<P : Part>(private val put: SaveWriter.(P) -> Unit, private val get: SaveReader.() -> P) : PartCodec<P> {
        override val name = "part"
        override val version = 1
        override fun write(part: P, to: SaveWriter) = to.put(part)
        override fun read(from: SaveReader, version: Int) = from.get()
    }

    private fun <P : Part> guard(part: P, codec: Codec<P>, samples: List<Any> = emptyList()) = assertPartIsSaved(codec, part, samples = samples)

    private fun with(part: Part) = sampleWorld().also { it.parts["part"] = part }

    class Private(private val counts: IntArray = intArrayOf(1, 2, 3)) : Part {
        val all get() = counts.toList()
        override fun copy() = Private(counts.copyOf())
        override fun digest(into: Digest) = Unit
    }

    class Ordered(val spots: MutableMap<Long, Int> = linkedMapOf(1L to 5, 2L to 6), val seen: MutableSet<Long> = linkedSetOf(1, 2)) : Part {
        override fun copy() = Ordered(LinkedHashMap(spots), LinkedHashSet(seen))
        override fun digest(into: Digest) = with(into) {
            addAll(spots.entries) { add(it.key); add(it.value) }
            addAll(seen) { add(it) }
        }
    }

    private fun ordered(spots: (Ordered) -> Collection<Map.Entry<Long, Int>>, seen: (Ordered) -> Collection<Long>) = Codec<Ordered>(
        { part ->
            list(spots(part)) { long(it.key); int(it.value) }
            list(seen(part)) { long(it) }
        },
        { Ordered(list { long() to int() }.toMap(LinkedHashMap()), list { long() }.toCollection(LinkedHashSet())) },
    )

    @Test
    fun `Guard · one entry of a private array is missed by name`() = assertCaught("Private.counts") {
        guard(Private(), Codec({ part -> list(part.all.take(2)) { int(it) } }, { Private((list { int() } + 3).toIntArray()) }))
    }

    @Test
    fun `Guard · a map and a set pass when their order is kept and are caught when it is not`() {
        guard(Ordered(), ordered({ it.spots.entries }, { it.seen }))
        assertCaught("Ordered.spots") { guard(Ordered(), ordered({ part -> part.spots.entries.sortedBy { it.key } }, { it.seen })) }
        assertCaught("Ordered.seen") { guard(Ordered(), ordered({ it.spots.entries }, { it.seen.sorted() })) }
    }

    @Test
    fun `Guard · a grid copied only at its outside is caught`() {
        class Grid(val rows: Array<IntArray> = arrayOf(intArrayOf(1, 2), intArrayOf(3, 4))) : Part {
            override fun copy() = Grid(rows.copyOf())
            override fun digest(into: Digest) = Unit
        }
        assertCaught("rows") { assertEveryFieldIsSaved(with(Grid())) { it.copy() } }
    }

    class Numbers(var id: Long = 5, var at: Double = 1.5, var count: Int = 9) : Part {
        override fun copy() = Numbers(id, at, count)
        override fun digest(into: Digest) = Unit
    }

    @Test
    fun `Guard · a codec that keeps only small or rough numbers is caught`() {
        assertCaught("Numbers.id") { guard(Numbers(), Codec({ int(it.id.toInt()); double(it.at); int(it.count) }, { Numbers(int().toLong(), double(), int()) })) }
        assertCaught("Numbers.at") { guard(Numbers(), Codec({ long(it.id); double(it.at.toFloat().toDouble()); int(it.count) }, { Numbers(long(), double(), int()) })) }
        assertCaught("Numbers.count") { guard(Numbers(), Codec({ long(it.id); double(it.at); int(it.count.toShort().toInt()) }, { Numbers(long(), double(), int()) })) }
    }

    /** The other kinds prove the field, and nobody hears that this one was never tried. */
    @Test
    fun `Guard · a kind that could not be tried is named and not passed over`() = assertCaught("Calm") {
        val world = with(Mind())
        assertEveryFieldIsSaved(world) {
            if ((it.parts["part"] as? Mind)?.mood == Mood.Calm) throw NotPlayable("Nobody is calm here")
            it.copy()
        }
    }

    interface Plan
    data class Go(val to: Int) : Plan
    data class Stay(val ticks: Int) : Plan
    class Planner(var plan: Plan = Go(2)) : Part {
        override fun copy() = Planner(plan)
        override fun digest(into: Digest) = Unit
    }

    @Test
    fun `Guard · every sample of an open type is tried, not only the first`() {
        val onlyGo = Codec<Planner>({ int((it.plan as? Go)?.to ?: 0) }, { Planner(Go(int())) })
        for (samples in listOf(listOf(Stay(1), Go(5)), listOf(Go(5), Stay(1)))) assertCaught("Planner.plan") { guard(Planner(), onlyGo, samples) }
    }

    object First {
        class Mind(var body: Foe? = null) : Part {
            override fun copy() = Mind(body?.copy())
            override fun digest(into: Digest) = Unit
        }
    }

    object Second {
        class Mind(var body: Foe? = Foe(4, FoeKind.DHAAVA, Vec2(1.0, 1.0), 5.0, Routine.Stand)) : Part {
            override fun copy() = Mind(body?.copy())
            override fun digest(into: Digest) = Unit
        }
    }

    @Test
    fun `Guard · a class of the same name in another module proves nothing about this one`() = assertCaught("Mind.body") {
        assertEveryFieldIsSaved(with(First.Mind()).also { it.parts["other"] = Second.Mind() }) { it.copy() }
    }

    class Watcher(var seen: List<Long>) : Part {
        override fun copy() = Watcher(seen)
        override fun digest(into: Digest) = Unit
    }

    /** A read-only type in the source can still hold the live list. The capture would change while it is written. */
    @Test
    fun `Guard · a part that holds the world's own list under a read-only type is caught`() = assertCaught("shares") {
        val world: World = fullWorld()
        world.parts["part"] = Watcher(world.visible)
        assertEveryFieldIsSaved(world) { it.copy() }
    }

    class Fixed(private val level: Int = 3) : Part {
        val doubled get() = level * 2
        override fun copy() = this
        override fun digest(into: Digest) = into.add(level)
    }

    @Test
    fun `Guard · a part with only fixed values needs no sample, and a lost one is still caught`() {
        guard(Fixed(), Codec({ int(it.doubled / 2) }, { Fixed(int()) }))
        assertCaught("Fixed.level is not saved") { guard(Fixed(), Codec({}, { Fixed() })) }
    }

    class Watch(var seen: Long = 5, var mood: Mood? = null) : Part {
        override fun copy() = Watch(seen, mood)
        override fun digest(into: Digest) = into.add((mood as? Mood.Angry)?.level ?: if (mood == null) -2 else -1)
    }

    private val watch = Codec<Watch>(
        { part -> long(part.seen); optional(part.mood) { mood -> optional((mood as? Mood.Angry)?.level) { int(it) } } },
        { Watch(long(), optional { optional { int() }?.let(Mood::Angry) ?: Mood.Calm }) },
    )

    @Test
    fun `Guard · a field that the fingerprint does not know is caught, because a replay would not see it go wrong`() =
        assertCaught("Watch.seen does not change the fingerprint") { guard(Watch(), watch) }

    @Test
    fun `Guard · a field left out of the fingerprint on purpose is named with its reason, and must still be saved`() {
        val reasons = mapOf("Watch.seen" to "only the screen shows it")
        assertPartIsSaved(watch, Watch(), notInDigest = reasons)
        val forgetful = Codec<Watch>({ part -> optional(part.mood) { mood -> optional((mood as? Mood.Angry)?.level) { int(it) } } }, { Watch(5, optional { optional { int() }?.let(Mood::Angry) ?: Mood.Calm }) })
        assertCaught("Watch.seen is not saved") { assertPartIsSaved(forgetful, Watch(), notInDigest = reasons) }
    }

    @Test
    fun `Guard · every kind is tried in a place that is empty in the sample`() = assertCaught("Watch.mood as Calm is not saved") {
        // It keeps an angry man and forgets that somebody was calm.
        guard(Watch(), Codec({ part -> long(part.seen); optional((part.mood as? Mood.Angry)?.level) { int(it) } }, { Watch(long(), optional { Mood.Angry(int()) }) }))
    }

    /** Nobody can tell from outside what its constructor wants. */
    class Seal(seed: Int) { val code = seed * 2 }
    class Letter(var seal: Seal = Seal(2)) : Part {
        override fun copy() = Letter(seal)
        override fun digest(into: Digest) = into.add(seal.code)
    }

    @Test
    fun `Guard · a type it cannot build is asked for by name, and an example of it is enough`() {
        val codec = Codec<Letter>({ int(it.seal.code) }, { Letter(Seal(int() / 2)) })
        assertCaught("Add another Seal to samples") { guard(Letter(), codec) }
        guard(Letter(), codec, samples = listOf(Seal(9)))
        assertCaught("Letter.seal is not saved") { guard(Letter(), Codec({}, { Letter() }), samples = listOf(Seal(9))) }
    }
}
