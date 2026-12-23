package app.sherdil.save

import app.sherdil.rules.Calibre
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.scenarios.range
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What he did to the map stays done, although the scenario still shows it as it was. */
class ChangedSceneTest {
    /** A crate of rounds beside him, and a fence across the whole field between him and one man. */
    private val yard = range().copy(
        cover = listOf(ScenarioCover(CoverKind.FENCE, Shape.Box(0.0, 105.0, 60.0, 0.4), id = 1)),
        items = listOf(ScenarioItem(3, "ammo_${Calibre.MM556.id}_ball", Vec2(31.5, 110.0), count = 30)),
        foes = listOf(ScenarioFoe(5, FoeKind.BHAARI, Vec2(30.0, 100.0))),
    )
    private val records = records(scenario = yard)

    @Test
    fun `Scene · a taken crate stays empty and a broken fence stays open`() {
        val live = yard.world(seed = 7)
        live.soldier.ammo.take(Calibre.MM556, 60)
        Rules.BASE.step(live, Input(take = 3))
        assertEquals(emptyList(), live.items)
        // Both lie down, so every round to the man behind the fence goes through it.
        val foe = live.foes[0]
        for (body in listOf(live.soldier, foe)) body.stance = Stance.PRONE
        repeat(4) { if (live.cover.isNotEmpty()) shootAt(live, live.soldier, Weapon.INSAS, foe, chance = 1.0) }
        assertTrue(Event.CoverBroken(1) in live.events)

        val loaded = records.opened(records.save(live)).world
        loaded.foes.clear()
        val rounds = loaded.soldier.ammo[Calibre.MM556]
        repeat(50) { tick -> Rules.BASE.step(loaded, Input(mx = 1.0, stance = Stance.STAND, take = 3L.takeIf { tick % 2 == 0 })) }
        assertTrue(loaded.soldier.pos.x > 31.5)
        assertEquals(rounds, loaded.soldier.ammo[Calibre.MM556])
        repeat(90) { Rules.BASE.step(loaded, Input(my = -1.0)) }
        assertTrue(loaded.soldier.pos.y < 104.0, "Something stopped him at ${loaded.soldier.pos}")
        assertEquals(emptyList(), loaded.cover)
    }
}
