package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class EdgeControlClearanceTest {
    @Test fun everyPartOfSixRearWarningsStaysTappableBesideRollReloadSwitchAndHeal() {
        val game = NightSession()
        val man = game.world.soldier
        man.hp = 47.0
        man[Slot.SIDE] = Gun(500L, Weapon.PISTOL)
        assertTrue(game.showHeal)
        assertNotNull(game.nextWeapon)
        val origin = Vec2(.0, .0)
        val edges = EdgeWarnings()
        for (id in 1L..8L) edges.offer(
            Foe(id, FoeKind.BANDOOKCHI, Vec2(1.0, id * 10.0), 80.0, Routine.Stand), origin,
            EdgeWarnings.halfWidth(133f, 68f),
        )
        assertEquals(6, edges.size)
        for (width in listOf(1280f, 720f, 864f, 930f, 1149f, 1150f, 1600f)) {
            val controls = FieldControls(width, 720f)
            edges.place(origin, .0, width, 720f)
            for (i in 0 until edges.size) {
                val mark = edges[i]
                val textSpan = mark.rangeX(false) - mark.nameX(false)
                if (mark.stacked) {
                    assertTrue(mark.halfHeight >= 22f)
                    assertTrue(textSpan >= 133f)
                } else assertTrue(textSpan >= 133f + 10f + 68f)
                for (dx in listOf(.0f, -.96f, .96f, .5f)) for (dy in listOf(.0f, -.96f, .96f)) {
                    val x = mark.x + dx * mark.halfWidth
                    val y = mark.y + dy * mark.halfHeight
                    assertEquals(mark.foe.id, edges.idAt(x, y))
                    assertEquals("guard ${mark.foe.id} at $x, $y on $width", Control.LOOK, controls.controlAt(x, y, game))
                }
                assertTrue("reticle at $width", mark.x - mark.halfWidth >= width / 2 + 18f)
            }
        }
    }
}
