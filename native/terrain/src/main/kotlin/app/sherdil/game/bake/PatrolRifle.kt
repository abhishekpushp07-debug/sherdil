package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.MeshBuilder
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon

// A purely exterior prop. Each ring is a silhouette key in the artist's grip frame.
// Clip the four corners so that even a 2-pixel highlight follows the shoulder roll.
internal data class Ring(val ahead: Double, val y: Double, val width: Double, val height: Double)

internal fun shell(rgb: Int, vararg rings: Ring, hanging: Boolean = false, cut: Double = .68): Item {
    val tint = colour(rgb)
    val mesh = MeshBuilder()
    val u = listOf(1.0, cut, -cut, -1.0, -1.0, -cut, cut, 1.0)
    val profiles = rings.map { r ->
        List(8) { i ->
            val x = .5 * u[i] * r.width
            val v = .5 * u[(i + 6) % 8] * r.height
            if (hanging) Vec3(x, r.y, -r.ahead - v) else Vec3(x, r.y + v, -r.ahead)
        }
    }
    fun facet(points: List<Vec3>) {
        val n = ((points[1] - points[0]) cross (points.last() - points[0])).unit()
        val ids = points.map { mesh.vertex(it, n, it.z, it.y, tint) }
        for (i in 2 until ids.size) mesh.triangle(Surface.METAL, ids[0], ids[i - 1], ids[i])
    }
    facet(profiles.first())
    profiles.zipWithNext().forEach { (a, b) ->
        for (i in 0..7) {
            val j = (i + 1) % 8
            facet(listOf(a[i], b[i], b[j], a[j]))
        }
    }
    facet(profiles.last().reversed())
    return mesh.build().at(Frame(Vec3.ZERO))
}

/** A single draw with one detachable magazine in the original grip frame. */
internal fun patrolRifle(magazine: MutableList<Item>): List<Item> = buildList {
    val s = SOCKETS.getValue(Weapon.INSAS)
    val butt = s.butt!!
    val end = -s.muzzle.z
    val bore = s.muzzle.y
    val walnut = 0x935633
    val dark = 0x282D33
    val blued = 0x424953
    val worn = 0x626666
    fun detail(at: Vec3, w: Double, h: Double, depth: Double, rgb: Int) {
        add(block(at, Vec3(w,h,depth), colour(rgb), Surface.METAL).at(Frame(Vec3.ZERO)))
    }
    fun band(a: Double, b: Double, d: Double, rgb: Int) {
        add(shell(rgb, Ring(a, bore, d, d), Ring(b, bore, d, d), cut = .414))
    }
    // Padded heel, raised comb and a dark ferrule. The shoulder masks most
    // of the heel, but the comb is directly under the player's cheek.
    val heel = -butt.z
    add(shell(dark, Ring(heel, butt.y, .044,.112), Ring(heel+.016, butt.y, .048,.118)))
    add(shell(walnut, Ring(heel+.015, butt.y,.044,.108), Ring(-.212,.036,.046,.093),
        Ring(-.139,.056,.042,.057), Ring(-.053,.068,.036,.042)))
    add(shell(dark, Ring(-.074,.066,.041,.053), Ring(-.048,.068,.045,.054)))
    add(block(Vec3.ZERO, Vec3(.031,.102,.043), colour(0x754532), Surface.WOOD).at(s.grip))
    // Faceted upper, side plate, ejection recess and top rib.
    add(shell(blued, Ring(-.058,.072,.043,.068), Ring(-.034,.076,.049,.083),
        Ring(.164,.076,.049,.078), Ring(.192,.079,.044,.054)))
    add(shell(worn, Ring(-.045,.111,.028,.023), Ring(-.016,.112,.032,.029),
        Ring(.151,.110,.032,.024), Ring(.186,.105,.019,.015), cut=.45))
    detail(Vec3(.025,.084,-.076),.005,.028,.128,dark)
    detail(Vec3(.028,.091,-.071),.003,.009,.086,worn)
    detail(Vec3(.032,.080,-.026),.018,.015,.020,blued)
    for (x in listOf(-.026,.026)) for (z in listOf(.023,-.062,-.149)) {
        detail(Vec3(x,.056,z),.004,.007,.007,worn)
    }
    val well = -s.feed!!.z
    magazine.add(shell(0x3C403E, Ring(well,.053,.037,.074), Ring(well,.012,.036,.074),
        Ring(well+.006,-.049,.036,.072), Ring(well+.027,-.106,.036,.071), hanging=true))
    magazine.add(shell(dark, Ring(well+.023,-.096,.040,.076), Ring(well+.029,-.112,.040,.076), hanging=true))
    // Narrow light breaks separate the fore-end from the steel at dusk.
    val fore = -s.support!!.at.z + .084
    add(shell(walnut, Ring(.181,.083,.048,.065), Ring(.227,.081,.053,.071),
        Ring(fore-.035,.084,.043,.058), Ring(fore,.084,.039,.049), cut=.51))
    for (i in 0..5) {
        val front = .204 + .019*i
        detail(Vec3(.0,.099,-front),.049,.011,.010,dark)
    }
    band(.176,.195,.066,dark)
    band(fore-.012,fore+.011,.056,dark)
    band(fore,end-.032,.021,blued)
    band(end-.065,end-.045,.030,blued)
    band(end-.040,end-.012,.033,dark)
    band(end-.012,end,.027,worn)
    val (rear, front) = s.sight!!
    for (sight in listOf(rear,front)) {
        val h = sight.y - bore
        detail(Vec3(.0,bore+h*.36,sight.z),.019,h*.72,.021,blued)
        for (side in listOf(-1,1)) {
            detail(sight+Vec3(.010*side,-.008,.0),.006,.036,.012,dark)
        }
    }
    // Keep the painted tip level with the eye line and seat its base in the post.
    detail(front - Vec3.UP * .006,.005,.024,.006,0xD3AD62)
    detail(rear+Vec3(.0,.009,.0),.024,.005,.010,worn)
}
