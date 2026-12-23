package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon

/** A short ribbed slide above the palm, a separate tube, and a gate open underneath. */
internal fun patrolShotgun(): List<Item> = buildList {
    val s = SOCKETS.getValue(Weapon.SHOTGUN)
    val heel = checkNotNull(s.butt)
    val support = checkNotNull(s.support).at
    val feed = checkNotNull(s.feed)
    val sight = checkNotNull(s.sight)
    val end = -s.muzzle.z
    val bore = s.muzzle.y
    val blued = 0x394147
    val edge = 0x586268
    val dark = 0x252A2F
    val walnut = 0x78462C
    fun tube(a: Double, b: Double, y: Double, d: Double, tint: Int) {
        add(shell(tint, Ring(a,y,d,d), Ring(b,y,d,d), cut = .414))
    }
    fun plate(p: Vec3, size: Vec3, tint: Int) {
        add(block(p, size, colour(tint), Surface.METAL).at(Frame(Vec3.ZERO)))
    }
    val butt = -heel.z
    add(shell(dark, Ring(butt,heel.y,.045,.11), Ring(butt+.018,heel.y,.047,.114)))
    add(shell(walnut, Ring(butt+.016,heel.y,.044,.108), Ring(-.230,-.015,.044,.083),
        Ring(-.143,.017,.043,.052), Ring(-.067,.027,.037,.043), Ring(-.032,.046,.046,.054)))
    add(block(Vec3.ZERO, Vec3(.031,.098,.041), colour(walnut), Surface.WOOD).at(s.grip))
    add(shell(blued, Ring(-.046,.048,.042,.059), Ring(.015,.051,.05,.060),
        Ring(.076,.056,.050,.05), Ring(.19,.058,.046,.046)))
    for (side in listOf(-1,1)) {
        plate(feed + Vec3(.018*side,.006,.0), Vec3(.010,.034,.093), blued)
        plate(feed + Vec3(.023*side,.013,.002), Vec3(.002,.005,.084), edge)
        plate(Vec3(.025*side,.054,-.09), Vec3(.003,.023,.088), dark)
        plate(Vec3(.027*side,.061,-.084), Vec3(.002,.005,.074), edge)
    }
    plate(Vec3(.0,.007,-.046), Vec3(.012,.008,.061), dark)
    plate(Vec3(.0,.022,-.073), Vec3(.012,.031,.009), dark)
    tube(.185,end,bore,.025,blued)
    tube(end-.026,end-.002,bore,.028,edge)
    tube(.179,.515,support.y,.024,dark)
    tube(.501,.527,support.y,.029,blued)
    val mid = -support.z
    add(shell(walnut, Ring(mid-.094,.033,.036,.035), Ring(mid-.081,.031,.048,.046),
        Ring(mid+.079,.031,.048,.046), Ring(mid+.091,.033,.036,.035), cut = .5))
    for (i in -4..4) {
        val a = mid + i * .016
        add(shell(0x4E3326, Ring(a-.002,.031,.049,.047), Ring(a+.002,.031,.049,.047), cut = .5))
    }
    plate(sight.rear - Vec3.UP*.003, Vec3(.018,.010,.014), dark)
    plate(sight.front - Vec3.UP*.007, Vec3(.007,.016,.009), blued)
    plate(sight.front, Vec3(.005,.004,.005), 0xCEA459)
}
