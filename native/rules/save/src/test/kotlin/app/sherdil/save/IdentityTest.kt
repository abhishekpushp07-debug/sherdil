package app.sherdil.save

import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals

class IdentityTest {
    @Test
    fun `Identity · after loading, the next two things get the numbers they would have had`() {
        val live = range().world(seed = 7) // The highest id is 9.
        live.addFoe(FoeKind.DHAAVA, Vec2(20.0, 20.0)) // 10
        live.addItem("ak", Vec2(20.0, 30.0), gun = live.newGun(Weapon.AK)) // the gun is 11 and the item 12
        live.addCover(CoverKind.CRATE, Shape.Box(5.0, 5.0, 1.0, 1.0)) // 13
        live.addFoe(FoeKind.PEHREDAR, Vec2(25.0, 20.0)) // 14
        // The newest and one from the middle go, so neither a count nor the highest id left gives the next number.
        live.foes.removeLast()
        live.items.removeFirst()
        live.foes.reverse()

        val loaded = records().opened(records().save(live)).world
        for (world in listOf(live, loaded)) {
            assertEquals(listOf(10L, 7L, 6L, 5L), world.foes.map { it.id })
            assertEquals(listOf(4L, 12L), world.items.map { it.id })
            assertEquals(listOf(1L, 2L, 13L), world.cover.map { it.id })
            assertEquals(15, world.addFoe(FoeKind.DHAAVA, Vec2(1.0, 1.0)))
            assertEquals(16, world.newGun(Weapon.AK).serial)
        }
        assertSameWorld(live, loaded)
    }
}
