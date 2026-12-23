package app.sherdil.game.night

import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.withSenses
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class InsasFireTest {
    private val rifle = Weapon.INSAS

    private fun sixSeconds(mode: FireMode): List<Int> {
        val lane = InsasLane()
        val ticks = mutableListOf<Int>()
        repeat(6 * TICKS_PER_SECOND) { tick ->
            val events = lane.step(Input(mode = if (tick == 0) mode else null))
            assertEquals(mode, lane.gun.mode)
            for (event in events) if (event is Event.Shot) {
                assertEquals(rifle, event.weapon)
                assertEquals(lane.foe.id, event.target)
                ticks += tick
            }
            assertEquals(20 - ticks.size, lane.gun.rounds)
        }
        return ticks
    }

    @Test fun `Insas · firing rhythm`() {
        val rounds = sixSeconds(FireMode.BURST)
        assertEquals(20, rounds.size)
        assertEquals(3, rifle.burstRounds)
        assertEquals(.35, rifle.burstPause, .0)
        // Fractional cooldown carries into the next fixed tick. Compare to the
        // continuous clock so a rounded-up delay per round cannot quietly drift.
        val interval = 60.0 / 650
        val cycle = 2 * interval + .35
        for ((index, tick) in rounds.withIndex()) {
            val due = (index / 3) * cycle + (index % 3) * interval
            assertEquals("round ${index + 1}", 10 + (due * TICKS_PER_SECOND).toInt(), tick)
        }
    }

    @Test fun `Insas · fire modes`() {
        assertEquals(setOf(FireMode.BURST, FireMode.SINGLE), rifle.modes.toSet())
        assertEquals(FireMode.BURST, InsasLane().gun.mode)
        val single = sixSeconds(FireMode.SINGLE)
        assertEquals(17, single.size)
        assertTrue(single.zipWithNext().all { (a, b) -> b - a in 10..11 })
        assertTrue(single.size < sixSeconds(FireMode.BURST).size)
        val lane = InsasLane()
        lane.step(Input(mode = FireMode.AUTO))
        assertEquals(FireMode.BURST, lane.gun.mode)
    }

    @Test fun twoRoundBurstMakesTwoFlashOnsetsAndOneDryEventEvenOnRedraw() {
        val lane = InsasLane(rounds = 2)
        val effects = NightBursts()
        val audio = mutableListOf<SoundStart>()
        val mix = FieldMix { audio.add(it) }.apply { prepare(); enable(true) }
        val pcm = ShortArray(2 * FieldMix.RATE / TICKS_PER_SECOND)
        val shots = mutableListOf<Long>()
        val flashes = mutableListOf<Long>()
        val dry = mutableListOf<Long>()
        repeat(2 * TICKS_PER_SECOND) {
            val events = lane.step()
            for (event in events) when (event) {
                is Event.Shot -> shots += lane.world.tick - 1
                is Event.Dry -> {
                    assertEquals(rifle, event.weapon)
                    assertEquals(0, lane.gun.rounds)
                    dry += lane.world.tick - 1
                }
                else -> Unit
            }
            repeat(3) {
                effects.observe(lane.world)
                mix.observe(lane.world, .0, emptySet())
            }
            mix.render(pcm)
            for (effect in effects.effects)
                if (effect.kind == BurstKind.FLASH && effect.age == 0) flashes += effect.tick
        }
        assertEquals(listOf(10L, 12L), shots)
        assertEquals(shots, flashes)
        assertEquals(listOf(shots.last()), dry)
        val reports = audio.filter { !it.echo && it.id == CombatCue.INSAS }
        assertEquals(2, reports.size)
        assertEquals(3_200L, reports.last().frame - reports.first().frame)
        val click = audio.single { it.id == CombatCue.DRY }
        assertEquals(reports.last().tick, click.tick)
        assertEquals(reports.last().frame, click.frame)
        assertEquals(0, lane.gun.rounds)
        assertTrue(effects.effects.isEmpty())
    }

    @Test fun `Insas · noise`() {
        val lane = InsasLane()
        val world = lane.world
        val rules = Rules.BASE.withSenses()
        fun observer(metres: Double) = checkNotNull(world.foe(world.addFoe(
            FoeKind.PEHREDAR, Vec2(lane.man.pos.x + metres, lane.man.pos.y))))
        val inside = observer(77.0)
        val outside = observer(83.0)
        val senses = Senses.of(world)
        for (guard in listOf(inside, outside)) senses[guard].far = true
        repeat(12) { rules.step(world, Input(holdFire = true)) }
        assertNull(senses[inside].heard)
        assertNull(senses[outside].heard)
        rules.step(world, Input())
        val shot = world.events.filterIsInstance<Event.Shot>().single()
        assertEquals(rifle, shot.weapon)
        assertEquals(lane.foe.id, shot.target)
        val heard = checkNotNull(senses[inside].heard)
        assertEquals(world.tick - 1, heard.tick)
        assertEquals(80.0, heard.radius, .0)
        assertEquals(lane.man.pos, heard.at)
        assertNull(senses[outside].heard)
    }
}
