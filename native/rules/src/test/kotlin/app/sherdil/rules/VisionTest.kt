package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class VisionTest {
    @Test
    fun `Vision · three metres up gives fifteen percent`() {
        val from = Vec2(12.0, 11.0)
        val to = Vec2(22.0, 20.0)
        fun factor(shooter: Double, target: Double) = heightFactor(
            World(
                seed = 7, Size(60.0, 60.0), Soldier(0, from, 100.0), nextId = 1,
                zones = listOf(
                    Zone(Shape.Box(10.0, 10.0, 2.0, 2.0), Surface.GROUND, shooter),
                    Zone(Shape.Circle(20.0, 20.0, 2.0), Surface.GROUND, target),
                ),
            ),
            from, to,
        )
        // 4.1 less 1.1 falls a hair short of 3 in binary, yet the map says three metres.
        for ((shooter, target) in listOf(5.0 to 2.0, 5.25 to 2.0, 4.1 to 1.1, 1.0 to -2.0)) {
            assertEquals(1.15, factor(shooter, target), "$shooter over $target")
        }
        for ((shooter, target) in listOf(4.999 to 2.0, 2.0 to 7.0, 4.0 to 4.0)) assertEquals(1.0, factor(shooter, target), "$shooter over $target")
    }
}
