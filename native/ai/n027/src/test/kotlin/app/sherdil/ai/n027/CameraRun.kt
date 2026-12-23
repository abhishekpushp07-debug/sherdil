package app.sherdil.ai.n027

import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.lineOfSight
import java.io.File
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The planned camera against the rule for a fair entry. It looks over walls that hide a man from the soldier's own eyes. */
class CameraRun {
    /** A hundred random maps with the soldier anywhere in his lane, and the camp with a picture. */
    private val gaps by lazy {
        eachSeed(1L..100L) { seed ->
            val world = EntryRun().map(seed).world(seed)
            val rng = Rng(seed)
            world.soldier.pos = Vec2(rng.between(71.0, 89.0), rng.between(146.0, 184.0))
            Gap(world, step = 5.0)
        }
    }

    @Test
    fun `Run · what the camera sees of the fair entries`() {
        val camp = Gap(camp(6).world(1), step = 1.0)
        for ((name, each) in listOf("camp" to listOf(camp), "hundred maps" to gaps)) {
            val fair = each.sumOf { it.fair.size }
            for (camera in PlannedCamera.entries) {
                val seen = each.sumOf { it.seen.getValue(camera).size }
                println("$name, $camera: fair within 150 m=$fair in the picture=$seen (${(100.0 * seen / fair).roundToInt()} %)")
            }
            assertTrue(fair > 1_000)
        }
        for (camera in PlannedCamera.entries) camp.worst(camera)?.let { (at, pixels) -> println("camp, $camera: most of a man shows at $at, ${pixels.roundToInt()} px of 720") }
        // Seen from above: far walls in the camp, and near ones on the first of the maps.
        for ((name, gap) in mapOf("camp" to camp, "map-1" to Gap(gaps[0].world, step = 1.0))) {
            println("picture: ${File("build/camera/$name.png").also(gap::draw).absolutePath}")
        }
    }

    /** A wall 3 m high, 30 m long and 1 m thick lies between him and a man 40 m away. The heights are worked out by hand. */
    @Test
    fun `Director · the planned camera looks over a near wall and not over a far one`() {
        fun sees(metres: Double, look: Double): List<Boolean> {
            val wall = Cover(1, CoverKind.BRICK_WALL, Shape.Box(85.0, 100.0 - metres, 30.0, 1.0), 0.0)
            val world = World(seed = 1, Size(200.0, 200.0), Soldier(0, Vec2(100.0, 100.0), Player.HP), nextId = 9, cover = listOf(wall))
            assertFalse(lineOfSight(world, Vec2(100.0, 100.0), 1.6, Vec2(100.0, 60.0), 1.6), "The soldier himself never sees him")
            return PlannedCamera.entries.map { it.sees(world, look, Vec2(100.0, 60.0)) }
        }
        // The line falls 2.85 m over 50.1 m. It is 3.5 m high over the near wall and 2.4 m over the far one.
        assertEquals(listOf(true, true), sees(metres = 10.0, look = 0.0))
        assertEquals(listOf(false, false), sees(metres = 30.0, look = 0.0))
        assertEquals(listOf(false, false), sees(metres = 10.0, look = PI), "The camera looks away")
        // The phone shows 43 degrees to each side and the open Fold 31.
        assertEquals(listOf(true, false), sees(metres = 10.0, look = 40 * PI / 180))
    }

    /**
     * N025 owns the rule. It can only try some places for the camera, so a gap between two walls may still show a man
     * while the camera turns less than 2 degrees, which moves it 35 cm. Anything wider fails.
     */
    @Test
    @Ignore("Needs the camera in N025's fairPoint")
    fun `Director · nobody appears where the player could turn the camera to see him`() {
        val maps = gaps + Gap(camp(6).world(1), step = 1.0)
        assertTrue(maps.sumOf { it.fair.size } > 1_000)
        for (map in maps) for ((camera, seen) in map.seen) {
            val open = seen.filter { at ->
                val shows = PlannedCamera.LOOKS.map { camera.sees(map.world, it, at) }
                shows.indices.any { shows[it] && shows[(it + 1) % shows.size] && shows[(it + 2) % shows.size] }
            }
            assertEquals(emptyList(), open, "$camera, soldier at ${map.world.soldier.pos}")
        }
    }
}
