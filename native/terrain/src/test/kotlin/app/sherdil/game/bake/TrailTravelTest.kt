package app.sherdil.game.bake

import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.bulletPath
import app.sherdil.rules.fingerprint
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.slide
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class TrailTravelTest {
    @Test fun aChippedShoulderIsWalkableAndStoneCoverStillStopsTheSameLowRay() {
        val world = chowki7().withArmouryDoor().start(7)
        val before = world.fingerprint()
        val mesh = ByteBuffer.wrap(trailFragments(world).encode()).order(ByteOrder.LITTLE_ENDIAN)
        val count = mesh.int
        mesh.int
        // Pick a real exposed chip on the eastern verge, away from numbered cover.
        var selected: Vec2? = null
        repeat(count) {
            val x = mesh.float.toDouble()
            val y = mesh.float.toDouble()
            val z = mesh.float.toDouble()
            mesh.long
            if (x > 81.9 && z in 135.0..137.7 && y - nightLevel(z) > .035) selected = Vec2(x, z)
        }
        val chip = requireNotNull(selected)
        assertEquals(before, world.fingerprint())
        fun crosses(centre: Vec2, blocker: Long?) {
            val west = Vec2(centre.x - 2.0, centre.y)
            val east = Vec2(centre.x + 2.0, centre.y)
            val moved = slide(world, west, Vec2(4.0, 0.0))
            val round = bulletPath(world, west, .62, east, .62, 0)
            assertEquals(blocker, round.stoppedBy?.id)
            assertEquals(blocker != null, round.blocked)
            assertEquals(blocker == null, lineOfSight(world, west, .62, east, .62))
            assertEquals(blocker != null, moved.bumped)
            if (blocker != null) assertTrue(moved.end.x < centre.x - 1.2)
            else {
                assertEquals(4.0, moved.metres, 1e-7)
                assertEquals(east.x, moved.end.x, 1e-7)
                assertEquals(east.y, moved.end.y, 1e-7)
            }
        }
        crosses(chip, null)
        val rock = world.cover.single { it.id == 219L }
        assertEquals(CoverKind.BOULDER, rock.kind)
        val body = rock.shape as Shape.Circle
        val centre = Vec2(body.x, body.y)
        crosses(centre, rock.id)
        // A missing blocker must not leave a stale collision grid at the rendered site.
        world.removeCover(rock.id)
        crosses(centre, null)
    }
}
