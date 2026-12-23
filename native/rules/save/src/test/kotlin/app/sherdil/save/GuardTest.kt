package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Moment
import app.sherdil.rules.Part
import app.sherdil.rules.Slot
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
        override fun digest(into: Digest) = Unit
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
}
