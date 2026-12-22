package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val STAND = 1.6
private const val CROUCH = 1.0
private const val PRONE = 0.3

class SightTest {
    private fun piece(kind: CoverKind, shape: Shape, id: Long = 1) = Cover(id, kind, shape, kind.hp)

    private fun field(vararg cover: Cover, zones: List<Zone> = emptyList()) =
        World(seed = 7, Size(60.0, 120.0), Soldier(0, Vec2(1.0, 1.0), 100.0), nextId = 1000, cover = cover.toList(), zones = zones)

    /** What the first man sees of the second, then the second of the first. */
    private fun bothWays(world: World, a: Vec2, heightA: Double, b: Vec2, heightB: Double) =
        lineOfSight(world, a, heightA, b, heightB) to lineOfSight(world, b, heightB, a, heightA)

    private data class Trace(val stoppedAt: Double?, val scale: Double, val crossed: List<Long>)

    private fun trace(path: BulletPath) = Trace(path.stoppedAt, path.scale, path.crossed.map { it.id })

    @Test
    fun `Los · heights are as designed`() {
        assertEquals(listOf(1.0, 2.2, 3.0), listOf(CoverHeight.LOW, CoverHeight.HIGH, CoverHeight.WALL).map { it.metres })
        val soldier = Soldier(0, Vec2(1.0, 1.0), 100.0)
        val foe = Foe(1, FoeKind.BANDOOKCHI, Vec2(2.0, 1.0), 100.0, Routine.Stand)
        for ((stance, eyes) in listOf(Stance.STAND to STAND, Stance.CROUCH to CROUCH, Stance.PRONE to PRONE)) {
            for (body in listOf(soldier, foe)) {
                body.stance = stance
                assertEquals(eyes, body.eyes, "$stance")
            }
        }
    }
}
