package app.sherdil.firstnight

import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.Tied
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.plus
import app.sherdil.rules.shootAt
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class CountsTest {
    private val won by lazy {
        val night = collecting()
        night.take(ChowkiId.RADIO)
        night.toTheFire()
        night.hold(ChowkiId.FIRE, 90)
        checkNotNull(night.attempt.result())
    }

    private fun NightResult.numbers() = counts().map { it.number }
    private fun time(ticks: Int) = won.copy(ticks = ticks).numbers()[0]
    private fun health(left: Double) = won.copy(health = left).numbers()[2]

    @Test
    fun `Result · the three numbers have a label each in all three languages`() {
        assertEquals(
            listOf(Line("Samay", "समय", "Time"), Line("Dher", "ढेर", "Kills"), Line("Bachi jaan", "बची जान", "Health left")),
            won.counts().map { it.label },
        )
    }

    @Test
    fun `Result · the numbers are those of the whole sitting, with a retry in it, and a man he tied is not one he defeated`() {
        var now: (World) -> Unit = {}
        var ticks = 0
        val night = collecting(Rules.BASE.with(Stage.DAMAGE) { world ->
            ticks++
            now(world)
            now = {}
        })
        fun shoot() {
            val foe = night.world.addFoe(FoeKind.BANDOOKCHI, night.man.pos + Vec2(0.0, 5.0)).let { night.world.foe(it)!! }
            foe.hp = 1.0
            now = { shootAt(it, it.soldier, Weapon.INSAS, foe, chance = 1.0) }
            night.step()
            assertEquals(0.0, foe.hp)
        }
        shoot()
        night.take(ChowkiId.RADIO)
        shoot()
        night.man.hp = 0.0
        night.step()
        assertEquals(Status.LOST, night.world.status)
        night.attempt.retry()
        shoot()
        now = { it.events += Tied(ChowkiId.SCOUT) }
        night.step()
        night.toTheFire()
        night.man.hp = 62.5
        night.hold(null, 1)
        night.hold(ChowkiId.FIRE, 90)
        assertEquals(Status.WON, night.world.status)

        assertEquals(listOf(DeedKind.TIE), night.attempt.result()?.deeds?.map { it.kind })
        val seconds = ticks / TICKS_PER_SECOND
        val kills = night.log.count { (_, event) -> event is Event.Kill && event.who == night.man.id && event.target != night.man.id }
        assertEquals(3, kills)
        assertEquals(62.5, night.man.hp)
        assertEquals(listOf("${seconds / 60}:${"${seconds % 60}".padStart(2, '0')}", "3", "62"), night.attempt.result()?.numbers())
    }

    @Test
    fun `Result · every defeated man counts, by whatever weapon he fell`() {
        assertEquals("5", won.copy(kills = mapOf(Weapon.INSAS to 2, null to 3)).numbers()[1])
    }

    @Test
    fun `Result · the time is in minutes and whole seconds`() {
        assertEquals(listOf("0:00", "0:00", "0:01", "0:59", "1:00", "9:05", "61:01"), listOf(0, 29, 30, 1799, 1800, 16350, 109_830).map(::time))
    }

    @Test
    fun `Result · a man who lives never has 0 health, and a scratch is not hidden`() {
        assertEquals(listOf("0", "1", "1", "1", "39", "62", "99", "100"), listOf(0.0, 0.01, 0.4, 1.9, 39.9, 62.5, 99.6, 100.0).map(::health))
    }

    @Test
    fun `Result · a phone set to Hindi writes the same digits`() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("hi-IN-u-nu-deva"))
            assertEquals("9:05", time(16350))
            assertEquals("62", health(62.5))
        } finally {
            Locale.setDefault(before)
        }
    }
}
