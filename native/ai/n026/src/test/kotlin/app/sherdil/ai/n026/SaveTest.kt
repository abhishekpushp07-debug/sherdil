package app.sherdil.ai.n026

import app.sherdil.ai.pressure.Exploded
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Envelope
import app.sherdil.save.Language
import app.sherdil.save.Place
import app.sherdil.save.Profile
import app.sherdil.save.Records
import app.sherdil.save.SaveWriter
import app.sherdil.save.assertPartIsSaved
import app.sherdil.save.forgetFingers
import app.sherdil.save.saveAndOpen
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class SaveTest {
    /** Every field holds something, and every list two different things. */
    private fun full(): Morale {
        val world = field()
        val (sardar, second) = world.bringIn(FoeKind.SARDAR to Vec2(40.0, 30.0), FoeKind.SARDAR to Vec2(42.0, 30.0))
        world.bringIn(FoeKind.BANDOOKCHI to Vec2(60.0, 30.0))
        return Morale.of(world).apply {
            enrol(world)
            for (squad in 1L..2L) with(get(squad)!!) {
                morale = 40.0 + squad
                remember()
                morale = 20.0 + squad
                shock(tick = 6 + squad)
                crossfire(tick = 3, from = Vec2(40.0, 10.0), centre = Vec2(40.0, 30.0))
                crossfire(tick = 4 + squad, from = Vec2(60.0, 30.0), centre = Vec2(40.0, 30.0))
            }
            for (man in listOf(sardar, second)) {
                val at = Vec2(man.toDouble(), 1.0)
                fleeing[man] = Flight(listOf(at, Vec2(2.0, 2.0), Vec2(3.0, 3.0))).also {
                    it.turnBack(tick = man)
                    if (man == sardar) it.place = Vec2(4.0, man.toDouble())
                }
                prisoners[man] = Prisoner(since = 5 + man, dropped = (6 + man).takeIf { man == sardar }, alone = 7 + man.toInt())
                tied[man] = TiedMan(at, heading = 1.0 + man)
                freed[80 + man] = Errand(at, corners = listOf(at, Vec2(7.0, 7.0)), nextTry = 9 + man, wait = 10 + man)
                intel[man] = "bridge $man"
            }
            tying = Tying(sardar, ticks = 8)
            record(Deed(sardar, DeedKind.HARM))
            record(Deed(second, DeedKind.TIE))
        }
    }

    @Test
    fun `Morale · a save keeps everything it remembers`() {
        assertEquals("n026" to 1, MoraleCodec.name to MoraleCodec.version)
        assertPartIsSaved(MoraleCodec, full())
    }

    /** Saves this world and opens it again. RealSaveTest saves them with the phases below. Here their memories are left out. */
    private fun checkpoint(world: World): World {
        val alone = world.copy().also { it.parts.keys.retainAll(setOf(Morale.NAME)) }
        val scenario = Scenario("field", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0))
        val opened = Records(rules = 1, { Place(scenario) }, listOf(MoraleCodec)).saveAndOpen(alone)
        assertEquals(alone.fingerprint(), opened.fingerprint())
        return opened
    }

    @Test
    fun `Izzat · the save keeps the number`() {
        var blast: Long? = null
        val rules = Rules.BASE.with(Stage.DAMAGE) { world ->
            blast?.let { world.events += Exploded(world.soldier.id, world.foe(it)!!.pos, radius = 1.0, thrownTick = world.tick) }
        }.withMorale()
        fun hurt(world: World, man: Long?) {
            blast = man
            rules.step(world, Input())
        }
        // No save takes the long life that the field gives him.
        val world = field().also { it.soldier.hp = Player.HP }
        val (first, second) = listOf(20.0, 80.0).map { x -> world.addFoe(FoeKind.BANDOOKCHI, Vec2(x, 20.0)).also { world.foe(it)!!.surrendered = true } }
        hurt(world, first)
        assertEquals(75, izzatAfter(Izzat.START, Morale.of(world).deeds))

        val opened = checkpoint(world)
        assertEquals(75, izzatAfter(Izzat.START, Morale.of(opened).deeds), "A checkpoint does not wash it away")
        hurt(opened, first)
        assertEquals(75, izzatAfter(Izzat.START, Morale.of(opened).deeds), "The same man still counts once")
        hurt(opened, second)
        assertEquals(50, izzatAfter(Izzat.START, Morale.of(opened).deeds))
        assertEquals(75, izzatAfter(Izzat.START, Morale.of(world).deeds), "The first run is a run of its own")
    }

    /** His profile, written to a file and opened again. A mission that was counted already changes nothing, as in ProfileStore. */
    private fun File.complete(attempt: Long, mission: World): Int {
        val before = Profile.read(readBytes()) ?: Profile()
        if (attempt !in before.counted) {
            val izzat = izzatAfter(before.izzat, Morale.of(mission).deeds)
            writeBytes(before.copy(izzat = izzat, counted = before.counted + attempt).write())
        }
        return Profile.read(readBytes())!!.izzat
    }

    @Test
    fun `Izzat · the number goes from mission to mission, and an old profile starts with 100`(@TempDir folder: File) {
        var blast = true
        val rules = Rules.BASE.with(Stage.DAMAGE) { world ->
            if (blast) world.events += Exploded(world.soldier.id, world.foes.single().pos, radius = 1.0, thrownTick = world.tick)
        }.withMorale()
        fun mission(ticks: Int, input: Input) = field().also { world ->
            world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 49.0)))!!.surrendered = true
            repeat(ticks) { rules.step(world, input) }
        }
        val harmed = mission(ticks = 1, Input())
        blast = false
        val tied = mission(ticks = 60, Input(tie = true))

        // Language, claimed results and attempts are all that a profile held before it had izzat.
        val profile = File(folder, "profile")
        profile.writeBytes(Envelope(1, ByteArray(0), with(SaveWriter()) { choice(Language.HINDI); int(0); int(0); done() }).seal(0x53485052))
        assertEquals(Izzat.START, (Profile.read(profile.readBytes()) ?: Profile()).izzat)

        assertEquals(75, profile.complete(attempt = 1, harmed))
        assertEquals(77, profile.complete(attempt = 2, tied), "The second mission goes on from the first")
        assertEquals(77, profile.complete(attempt = 1, harmed), "The same attempt counts once")
        assertEquals(77, profile.complete(attempt = 2, tied))
    }

    @Test
    fun `Morale · a new press ties from the beginning, also after loading`() {
        val rules = Rules.BASE.withMorale()
        val world = field().also { it.soldier.hp = Player.HP }
        val man = world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 49.0))
        world.foe(man)!!.surrendered = true
        fun World.hold(ticks: Int) = repeat(ticks) { rules.step(this, Input(tie = true)) }
        world.hold(59)

        val pressed = checkpoint(world).also { it.forgetFingers() }
        assertEquals(0.0, tiePrompt(pressed)?.progress, "The ring is empty before the first tick")
        pressed.hold(59)
        assertEquals(1, pressed.foes.size, "The old press does not count")
        pressed.hold(1)
        assertEquals(0, pressed.foes.size)

        val held = checkpoint(world).also { it.hold(1) }
        assertEquals(0, held.foes.size, "A finger that never left the button goes on")
    }
}
