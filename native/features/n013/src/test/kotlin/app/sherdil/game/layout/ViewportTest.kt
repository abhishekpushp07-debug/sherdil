package app.sherdil.game.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import app.sherdil.game.layout.LayoutClass.*

class ViewportTest {
    @Test fun aspectPicksLandscapeSquareOrUpright() {
        assertEquals(LANDSCAPE, layoutClass(2400, 1080))
        assertEquals(SQUARE, layoutClass(2176, 1812))
        assertEquals(SQUARE, layoutClass(1812, 2176))
        assertEquals(UPRIGHT, layoutClass(1080, 2400))
        assertEquals(SQUARE, layoutClass(27, 20))
        assertEquals(LANDSCAPE, layoutClass(2701, 2000))
        assertEquals(SQUARE, layoutClass(3, 4))
        assertEquals(UPRIGHT, layoutClass(1499, 2000))
        for (bad in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(UPRIGHT, layoutClass(bad, 720.0))
            assertEquals(UPRIGHT, layoutClass(720.0, bad))
        }
    }

    @Test fun shortSideIs720AndUprightMenusKeepTheirPortraitView() {
        assertEquals(LogicalView(1600f, 720f, LANDSCAPE), logicalView(2400, 1080))
        assertEquals(LogicalView(1728f, 720f, LANDSCAPE), logicalView(3000, 1000))
        assertEquals(LogicalView(720f, 960f, SQUARE), logicalView(3, 4))
        assertEquals(LogicalView(720f, 1280f, UPRIGHT), logicalView(1080, 2400))
        val fold = logicalView(2176, 1812)
        val rotated = logicalView(1812, 2176)
        assertEquals(865f, fold.width, 0.5f)
        assertEquals(720f, fold.height, 0f)
        assertEquals(fold.height, rotated.width, 0f)
        assertEquals(fold.width, rotated.height, 0f)
    }

    @Test fun everyAspectFrom075To24FillsAndMapsAllCornersAfterInsets() {
        val insets = SafeInsets(left = 89, top = 7, right = 16, bottom = 34)
        fun check(width: Int, height: Int) {
            val placed = placeView(width + 105, height + 41, insets)
            assertEquals(89f, placed.x, 0.01f)
            assertEquals(7f, placed.y, 0.01f)
            assertEquals(width.toFloat(), placed.scale * placed.view.width, 0.01f)
            assertEquals(height.toFloat(), placed.scale * placed.view.height, 0.01f)
            assertEquals(0f, placed.logicalX(89f), 0.01f)
            assertEquals(0f, placed.logicalY(7f), 0.01f)
            assertEquals(placed.view.width, placed.logicalX(89f + width), 0.01f)
            assertEquals(placed.view.height, placed.logicalY(7f + height), 0.01f)
        }
        for (width in 750..2400 step 50) check(width, 1000)
        check(2177, 1813)
        check(1813, 2177)
        check(2243, 1001)
    }

    @Test fun cutoutsCanChangeTheLayoutClass() {
        assertEquals(SQUARE, placeView(1400, 1000, SafeInsets(left = 50)).view.layout)
        assertEquals(UPRIGHT, placeView(750, 1000, SafeInsets(right = 1)).view.layout)
        assertEquals(LANDSCAPE, placeView(1350, 1000, SafeInsets(bottom = 1)).view.layout)
    }

    @Test fun clampCentresTheViewAndInvalidAreasDisableInput() {
        val wide = placeView(3000, 1000)
        assertEquals(300f, wide.x, 0.01f)
        assertEquals(0f, wide.y, 0.01f)
        assertTrue(wide.logicalX(0f) < 0f) // Captured drags may leave the view.
        assertEquals(240f, placeView(1080, 2400).y, 0.01f)
        assertEquals(placeView(1440, 720), placeView(1440, 720, SafeInsets(top = -12)))
        for (empty in listOf(
            placeView(0, 1080), placeView(720, -1),
            placeView(1080, 720, SafeInsets(left = 900, right = 180)),
            placeView(1080, 720, SafeInsets(top = Int.MAX_VALUE, bottom = Int.MAX_VALUE)),
        )) {
            assertEquals(0f, empty.scale, 0f)
            assertTrue(empty.logicalX(1f).isNaN())
            assertTrue(empty.logicalY(1f).isNaN())
        }
    }
}
