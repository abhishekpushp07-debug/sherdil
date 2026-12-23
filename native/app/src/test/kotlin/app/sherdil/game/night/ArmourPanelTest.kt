package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class ArmourPanelTest {
    private val vest = ArmourPanel(ArmourPiece.VEST)
    private val helmet = ArmourPanel(ArmourPiece.HELMET)

    @Test fun vestAndHelmetShowTheirOwnLevelAndDurability() {
        val world = NightSession().world
        val man = world.soldier
        assertFalse(vest.read(man))
        assertFalse(helmet.read(man))
        man.vest = Armour(ArmourLevel.TWO, 85.0)
        val before = world.fingerprint()
        assertTrue(vest.read(man))
        assertEquals(2, vest.level)
        assertEquals(.5f, vest.share, 0f)
        assertFalse(helmet.read(man))
        assertEquals(before, world.fingerprint())
        man.helmet = Armour(ArmourLevel.THREE, 57.5)
        assertTrue(helmet.read(man))
        assertEquals(3, helmet.level)
        assertEquals(.25f, helmet.share, 0f)
    }

    @Test fun armouryPickupAndBulletDamageUpdateOnlyTheWornPiece() {
        val post = chowki7().withArmouryDoor()
        val placed = post.copy(scenario = post.scenario.copy(soldier = Vec2(51.0, 94.0)))
        val game = NightSession(Attempt(placed, NIGHT_RULES.withArmouryDoor().withSignalStair(), 7L))
        val world = game.world
        val man = world.soldier
        game.frame(0L)
        assertEquals(301L, game.view.button)
        game.use(true)
        game.use(false)
        game.frame(66_666_668L)
        assertTrue(vest.read(man))
        assertEquals(1, vest.level)
        assertEquals(1f, vest.share, 0f)
        assertFalse(helmet.read(man))
        man.helmet = Armour(ArmourLevel.ONE, 1.0)
        assertTrue(helmet.read(man))
        val hit = Hit(man.id, 10.0, Cause.BULLET, world.foes.first().pos, world.foes.first().id)
        applyHit(world, hit)
        assertTrue(vest.read(man))
        val scratched = vest.share
        assertTrue(scratched > 0f && scratched < 1f)
        applyHit(world, hit.copy(head = true))
        assertNull(man.helmet)
        assertFalse(helmet.read(man))
        assertTrue(vest.read(man))
        assertEquals(scratched, vest.share, 0f)
    }

    @Test fun neitherBadgeCoversTheCreaseCompassHealthWeaponSwitchOrEdgeWarnings() {
        for (width in listOf(720f, 864f, 979f, 980f, 1149f, 1150f, 1280f, 1440f, 1600f)) {
            val swap = ammoPanel(width, 720f)
            for (badge in listOf(helmet, vest)) {
                badge.place(width)
                val right = badge.left + badge.width
                val bottom = badge.top + badge.height
                assertTrue("crease $width", badge.left > width / 2 + 24f)
                assertTrue("health $width", right < width - 235f)
                assertTrue("switch $width", right < swap.swapX || bottom < swap.swapY)
                assertTrue("warning $width", badge.top >= 0 && bottom < 124f)
                if (width >= 980f) {
                    assertTrue("compass $width", badge.top > 50f)
                    assertTrue("arrow $width", badge.left > width / 2 + 53f)
                }
            }
            assertTrue("overlap $width", helmet.top + helmet.height < vest.top ||
                helmet.left + helmet.width < vest.left)
        }
    }
}
