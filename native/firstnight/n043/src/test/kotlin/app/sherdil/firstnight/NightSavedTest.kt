package app.sherdil.firstnight

import app.sherdil.checkpoint.Found
import app.sherdil.checkpoint.Generation
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import app.sherdil.save.Captured
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The game is closed around the pickup and opened again from its real files. */
class NightSavedTest {
    @TempDir
    lateinit var folder: File
    private val phone by lazy { Phone(folder) }

    private companion object {
        const val BANDAGE = "bandage"

        /** The post is safe, he stands beside the radio and has just picked up a bandage there. */
        val start by lazy {
            collecting(RealEnemy().rules).also { night ->
                val lies = night.world.addItem(BANDAGE, night.man.pos)
                night.take(lies)
                check(night.world.items.none { it.id == lies })
            }
        }
        val press = Input(take = ChowkiId.RADIO)

        /** The touches of a man who goes from beside the radio to the roof and lights the fire. */
        val wayToTheFire by lazy {
            val touches = mutableListOf<Input>()
            val night = start.twin(RealEnemy().rules.recording(touches))
            night.take(ChowkiId.RADIO)
            touches.clear()
            night.toTheFire()
            night.hold(ChowkiId.FIRE, 90)
            check(night.world.status == Status.WON)
            touches.toList()
        }

        fun Rules.recording(touches: MutableList<Input>) = with(Stage.INPUT) { touches += it.controls }
    }

    /** The step collect has been saved, as it is on the tick the post is safe. */
    private fun atTheRadio(number: Long = ATTEMPT): Game {
        phone.begin(number)
        val night = start.twin(RealEnemy().rules)
        RadioMessage(night.attempt)
        phone.save(phone.records.capture(night.world, number, step = 4, night.attempt.sitting))
        return Game(phone, night.attempt, step = 4, number)
    }

    private fun Game.pickUp() {
        tick(press)
        tick()
        assertTrue(night.radioHeld)
    }

    /** He carries it, it is nowhere on the ground, and the way leads to the fire. */
    private fun Game.checkAtTheMark() {
        val world = attempt.world
        assertEquals(null to true, world.props().let { it.radioOnGround to it.radioCarried })
        assertNull(world.fragment())
        val view = attempt.view()
        assertEquals("chowki7_mark", view.step?.id)
        assertEquals(night.defend.hut.foot, view.target)
        assertFalse(view.button == ChowkiId.RADIO)
        val bag = start.man.bag.map { it.itemId to it.count }
        assertTrue(bag.any { it.first == BANDAGE })
        assertEquals(bag, world.soldier.bag.map { it.itemId to it.count })
        assertEquals(start.world.items.map { it.id }, world.items.map { it.id })
    }

    /** Both play the same touches to the win, and every tick is the same. */
    private fun playToTheWin(opened: Game, stayed: Game) {
        for (touch in wayToTheFire) {
            for (game in listOf(opened, stayed)) game.tick(touch)
            assertEquals(stayed.attempt.world.fingerprint(), opened.attempt.world.fingerprint(), "Tick ${stayed.attempt.world.tick}")
            assertEquals(stayed.attempt.world.events, opened.attempt.world.events)
        }
        assertEquals(Status.WON, opened.attempt.world.status)
        for (game in listOf(opened, stayed)) game.toTheResult()
        assertEquals(stayed.ending.result, opened.ending.result)
        assertEquals(1, opened.ignitions)
    }

    @Test
    fun `Saved · closed on the tick of the pickup, he carries the radio, goes to the fire and wins like a man who never stopped`() {
        val stayed = atTheRadio()
        stayed.pickUp()
        val opened = phone.open()
        opened.checkAtTheMark()
        assertEquals(stayed.attempt.world.fingerprint(), opened.attempt.world.fingerprint())
        playToTheWin(opened, stayed)
        assertEquals(Phrase.entries.toList(), opened.said)
        assertEquals(stayed.said, opened.said)
    }

    @Test
    fun `Saved · closed in the message, he is back at the pickup and hears it from the beginning`() {
        val game = atTheRadio()
        game.pickUp()
        repeat(100) { game.tick() }
        assertEquals(listOf(Phrase.POST, Phrase.MEN), game.said)
        val opened = phone.open()
        opened.checkAtTheMark()
        repeat(MESSAGE.sumOf { it.ticks } + 100) { opened.tick() }
        assertEquals(MESSAGE, opened.said)
    }

    @Test
    fun `Saved · after a loss and a retry a new start knows what he has heard`() {
        val game = atTheRadio()
        game.pickUp()
        repeat(100) { game.tick() }
        game.attempt.world.soldier.hp = 0.0
        game.tick()
        assertEquals(Status.LOST, game.attempt.world.status)
        game.retry()
        val opened = phone.open()
        opened.checkAtTheMark()
        assertEquals(1, opened.attempt.run)
        repeat(400) { opened.tick() }
        assertEquals(listOf(Phrase.MEN, Phrase.INSIDE), opened.said)
    }

    @Test
    fun `Saved · closed one tick before the pickup, the radio still lies there and he takes it once`() {
        val game = atTheRadio()
        game.tick(press)
        val opened = phone.open()
        assertEquals("chowki7_collect", opened.night.step?.id)
        assertEquals(opened.night.radioAt, opened.attempt.world.props().radioOnGround)
        repeat(20) { opened.tick() }
        assertEquals(emptyList(), opened.said)
        opened.pickUp()
        opened.checkAtTheMark()
        opened.toTheEndOfTheMessage()
    }

    private fun Game.toTheEndOfTheMessage() {
        repeat(MESSAGE.sumOf { it.ticks } + 100) { tick() }
        assertEquals(MESSAGE, said)
    }

    @Test
    fun `Saved · a finger that was on the radio when the game was saved, or lies there while it loads, does not take it`() {
        val game = atTheRadio()
        game.tick(press)
        phone.save(phone.records.capture(game.attempt.world, ATTEMPT, step = 4, game.attempt.sitting))
        val lifted = phone.open()
        repeat(10) { lifted.tick() }
        assertFalse(lifted.night.radioHeld, "The old press counted")
        lifted.pickUp()
        lifted.toTheEndOfTheMessage()
    }

    @Test
    fun `Saved · a finger that held the fire when the game was closed begins at one again`() {
        val game = atTheRadio()
        game.pickUp()
        for (touch in wayToTheFire.dropLast(1)) game.tick(touch)
        assertEquals(89, game.night.heldTicks)
        phone.save(phone.records.capture(game.attempt.world, ATTEMPT, step = 5, game.attempt.sitting))
        val opened = phone.open()
        val hold = wayToTheFire.last()
        repeat(89) { opened.tick(hold) }
        assertEquals(Status.PLAYING, opened.attempt.world.status, "The old hold counted")
        opened.tick(hold)
        assertEquals(Status.WON, opened.attempt.world.status)
        opened.toTheResult()
        assertEquals(Phrase.entries.toList(), (game.said.take(game.message.heard) + opened.said))
    }

    @Test
    fun `Saved · the same pickup saved twice opens as one`() {
        val game = atTheRadio()
        game.pickUp()
        phone.save(phone.records.capture(game.attempt.world, ATTEMPT, step = 5, game.attempt.sitting))
        val opened = phone.open()
        opened.checkAtTheMark()
        playToTheWin(opened, game)
    }

    @Test
    fun `Saved · when the newest file is torn, the one before it opens, and he takes the radio again and hears it all once`() {
        val game = atTheRadio()
        game.pickUp()
        val newest = File(folder, "checkpoint.save")
        val whole = newest.readBytes()
        for (length in listOf(0, 1, whole.size / 2, whole.size - 1)) {
            newest.writeBytes(whole.copyOf(length))
            val found = phone.find()
            assertEquals(Generation.PREVIOUS, found.from, "$length bytes are left")
            val opened = phone.open(found)
            assertEquals("chowki7_collect", opened.night.step?.id)
            assertFalse(opened.attempt.world.props().radioCarried)
        }
        val opened = phone.open()
        opened.pickUp()
        opened.checkAtTheMark()
        phone.open().checkAtTheMark()
        opened.toTheEndOfTheMessage()
    }

    @Test
    fun `Saved · a won night has no save, so a game closed in the ending is back at the pickup, and the whole story comes again`() {
        val game = atTheRadio()
        game.pickUp()
        for (touch in wayToTheFire) game.tick(touch)
        repeat(IGNITION_TICKS + 20) { game.tick() }
        assertEquals(Phrase.FIRE_SEEN, game.message.phrase)
        assertIs<Captured.Refused>(phone.records.capture(game.attempt.world, ATTEMPT, step = 6, game.attempt.sitting))
        val opened = phone.open()
        opened.checkAtTheMark()
        for (touch in wayToTheFire) opened.tick(touch)
        opened.toTheResult()
        assertEquals(1, opened.ignitions)
        assertEquals(Phrase.entries.toList(), opened.said)
    }

    @Test
    fun `Saved · a night he goes on with is his latest again, although he has begun another since`() {
        atTheRadio()
        phone.begin(ATTEMPT + 1)
        assertEquals(Generation.ANOTHER_RUN, phone.find().from)
        phone.open()
        assertEquals(Generation.LATEST, phone.find().from)
    }

    @Test
    fun `Saved · after a won night the next one is offered under a new number, and never under the old one`() {
        val game = atTheRadio()
        game.pickUp()
        for (touch in wayToTheFire) game.tick(touch)
        game.toTheResult()
        val again = start.twin(RealEnemy().rules)
        phone.save(phone.records.capture(again.world, ATTEMPT, step = 4, again.attempt.sitting))
        assertEquals(Found.Nothing, phone.offer())
        atTheRadio(ATTEMPT + 1)
        assertEquals(ATTEMPT + 1 to Generation.LATEST, phone.find().let { it.header.attempt to it.from })
    }

    @Test
    fun `Saved · a night that the profile was never told of is won and not paid`() {
        val night = start.twin(RealEnemy().rules)
        val game = Game(phone, night.attempt, step = 4)
        game.pickUp()
        for (touch in wayToTheFire) game.tick(touch)
        game.toTheResult()
        assertEquals(1, phone.told)
        assertEquals(emptyList(), phone.paid)
    }
}
