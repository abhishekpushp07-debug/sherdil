package app.sherdil.game.campaign

import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.joint
import app.sherdil.game.night.PatrolStart
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import org.junit.Assert.*
import org.junit.Test

class ChapterCastTest {
    private class Scene : Chapter by Gaon() {
        override var x = 1.0
        override var y = 2.0
        var features: (SceneSink) -> Unit = {}
        override fun scene(out: SceneSink) = features(out)
    }

    private fun ChapterCast.socket(id: Long, socket: Socket): Vec3 {
        val palette = patrol.pose(id).matrices(world)
        val joint = socket.bone.joint * JOINT_FLOATS
        val at = socket.rest.at
        fun axis(i: Int) = at.x * palette[joint + i] + at.y * palette[joint + i + 4] +
            at.z * palette[joint + i + 8] + palette[joint + i + 12]
        return Vec3(axis(0), axis(1), axis(2))
    }

    @Test fun aChapterTickDrivesTheRealHeroAndGuardPalettes() {
        val cast = ChapterCast(PatrolStart())
        val chapter = Scene()
        var guardX = -2.0
        chapter.features = { it.put(Feature.GUARD, guardX, 6.0) }
        val hero = cast.world.soldier
        cast.sync(chapter, Orders())
        val guardId = cast.world.visible.single()
        val stand = cast.socket(hero.id, Socket.HEAD)
        for (i in 1..20) {
            chapter.x += .06
            guardX += .03
            cast.sync(chapter, Orders(east = 1.0, low = true))
        }

        assertEquals(21L, cast.world.tick)
        assertEquals(81.0 + 20 * .06, hero.pos.x, .00001)
        assertEquals(428.0, hero.pos.y, .00001)
        assertEquals(1.8, hero.velocity.x, .00001)
        assertEquals(Math.PI / 2.0, hero.heading, .00001)
        assertEquals(Stance.CROUCH, hero.stance)
        assertEquals(Gait.WALK, hero.gait)
        assertEquals(guardId, cast.world.visible.single())
        assertEquals(.9, requireNotNull(cast.world.foe(guardId)).velocity.x, .00001)
        val crouch = cast.socket(hero.id, Socket.HEAD)
        assertTrue("head remained upright at $crouch", crouch.y < stand.y - .18)
        for ((id, at) in listOf(hero.id to hero.pos, guardId to Vec2(78.0 + 20 * .03, 424.0))) {
            val heel = cast.socket(id, Socket.HEEL_L)
            assertEquals(at.x, heel.x, .55)
            assertEquals(at.y, heel.z, .55)
            assertEquals(.0, heel.y, .35)
        }
        assertTrue(cast.world.events.isEmpty())
    }

    @Test fun nearestSixIgnoreFalseGlintsAndConcealTheSniperAfterTheTell() {
        val cast = ChapterCast(PatrolStart())
        val chapter = Scene()
        var reveal = false
        chapter.features = {
            for (i in 9 downTo 1) it.put(Feature.GUARD, 1.0, 3.0 + i)
            it.put(Feature.NEST, 2.0, 3.0)
            it.put(Feature.SNIPER, 2.0, 3.0)
            it.put(Feature.GLINT, -2.0, 3.0)
            if (reveal) it.put(Feature.GLINT, 2.0, 3.0)
        }
        fun visible() = cast.world.visible.map { requireNotNull(cast.world.foe(it)) }
        cast.sync(chapter, Orders())
        assertEquals((421..426).map(Int::toDouble), visible().map { it.pos.y }.sorted())
        assertTrue(visible().none { it.kind == FoeKind.NISHANCHI })
        val roster = cast.world.foes.map { it.id }

        reveal = true
        cast.sync(chapter, Orders())
        assertEquals(6, visible().size)
        val sniper = visible().single { it.kind == FoeKind.NISHANCHI }
        assertEquals(Vec2(82.0, 427.0), sniper.pos)
        assertEquals(Stance.CROUCH, sniper.stance)
        reveal = false
        cast.sync(chapter, Orders())
        assertTrue(visible().none { it.id == sniper.id })
        assertEquals(roster, cast.world.foes.map { it.id })
    }
}
