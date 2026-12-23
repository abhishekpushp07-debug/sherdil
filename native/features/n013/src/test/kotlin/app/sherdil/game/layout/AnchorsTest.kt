package app.sherdil.game.layout

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnchorsTest {
    private val buttons = setOf(
        "aad", "lot", "reload", "stance", "grenade", "swap", "heal", "loot", "khukri", "hold", "pause",
    )
    private val panels = setOf("map", "health", "objective", "eye", "weapons")
    private val views = listOf(
        972 to 720, 1600 to 720, 1728 to 720, 720 to 720, 720 to 865, 865 to 720, 720 to 960,
        2177 to 1813, 1813 to 2177, 2701 to 2000, 1155 to 720, 1156 to 720, 1157 to 720,
    ).map { (width, height) -> logicalView(width, height) }

    @Test fun anchorsStayInsideEveryScreen() {
        for (view in views) {
            val boxes = resolveAnchors(view)
            assertEquals(17, boxes.size)
            assertEquals(buttons, boxes.filter { it.kind == AnchorKind.BUTTON }.map { it.id }.toSet())
            assertEquals(panels, boxes.filter { it.kind == AnchorKind.PANEL }.map { it.id }.toSet())
            assertEquals("stick", boxes.single { it.kind == AnchorKind.STICK }.id)
            for (box in boxes) {
                assertTrue("$box outside $view", box.left >= 0 && box.top >= 0 &&
                    box.right <= view.width && box.bottom <= view.height)
            }
        }
        assertTrue(resolveAnchors(logicalView(1080, 2400)).isEmpty())
    }

    @Test fun noTwoControlsOverlap() {
        for (view in views) {
            val boxes = resolveAnchors(view).filter { it.kind != AnchorKind.STICK }
            assertEquals(16, boxes.size)
            for (i in boxes.indices) for (j in i + 1 until boxes.size) {
                val a = boxes[i]
                val b = boxes[j]
                val separate = if (a.kind == AnchorKind.BUTTON && b.kind == AnchorKind.BUTTON) {
                    hypot(a.x - b.x, a.y - b.y) >= (a.width + b.width) / 2
                } else {
                    a.right <= b.left || b.right <= a.left || a.bottom <= b.top || b.bottom <= a.top
                }
                assertTrue("${a.id} overlaps ${b.id} in $view", separate)
            }
        }
    }

    @Test fun nothingSitsOnTheFoldCrease() {
        for (view in views.filter { it.layout == LayoutClass.SQUARE }) {
            val centre = view.width / 2
            for (box in resolveAnchors(view)) {
                assertTrue("$box on crease of $view", box.right <= centre - 24 || box.left >= centre + 24)
                if (box.id == "stick") assertTrue(box.x <= centre - 24)
            }
        }
    }

    @Test fun buttonsAreBigAndInThumbReach() {
        for (view in views) {
            val reach = if (view.layout == LayoutClass.SQUARE) 480f else 560f
            for (button in resolveAnchors(view).filter { it.id in buttons }) {
                assertTrue(button.width >= 100 && button.height == button.width)
                if (button.id != "pause") {
                    assertTrue("$button too far in $view", hypot(view.width - button.x, view.height - button.y) <= reach)
                }
            }
        }
    }

    @Test fun weaponsMoveLeftOnlyWhenTheClusterNeedsSpace() {
        for (view in views.filter { it.layout == LayoutClass.LANDSCAPE }) {
            val boxes = resolveAnchors(view)
            val weapons = boxes.single { it.id == "weapons" }
            val grenade = boxes.single { it.id == "grenade" }
            assertEquals(minOf(view.width / 2 + 130f, grenade.left - 16f), weapons.right, 0.01f)
        }
    }
}
