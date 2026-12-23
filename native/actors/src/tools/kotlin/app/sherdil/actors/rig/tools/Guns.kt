package app.sherdil.actors.rig.tools

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.lidEnds
import app.sherdil.actors.rig.*
import app.sherdil.rules.Weapon

/**
 * One weapon in its own frame: the middle of the shooting hand, +x right, +y up, -z where the muzzle points. The parts that a
 * hand moves are meshes of their own: the [box] begins at the feed socket, the [action] slides back by [travel] metres and the
 * [lid] turns on its front end. A gun without a box is fed with [loose] rounds, which lie round the middle of what he holds.
 * [whole] is all of it as it is carried.
 */
class GunModel(val body: Mesh, val box: Mesh?, val loose: Mesh?, val action: Mesh?, val travel: Double, val lid: Mesh?, val whole: Mesh)

/** The parts of a weapon as they are made, for the near mesh with every detail and for the far one without. */
private class Recipe(val well: Vec3 = Vec3.ZERO, val travel: Int = 0, val box: (Smith.() -> Unit)? = null, val loose: (Smith.() -> Unit)? = null, val action: (Smith.() -> Unit)? = null, val lid: (Smith.() -> Unit)? = null, val body: Smith.() -> Unit)

private fun Recipe.build(near: Boolean): GunModel {
    // A part that is too fine to be seen from afar is left out there.
    fun made(work: Smith.() -> Unit) = Smith(near).apply(work).build().takeIf { it.triangles > 0 }
    return GunModel(
        body = made(body)!!,
        box = box?.let { made { on(Frame(-well, Quat.IDENTITY), it) } },
        loose = loose?.let { made(it) },
        action = action?.let { made(it) },
        travel = travel / 1000.0,
        lid = lid?.let { made { on(Frame(-LID, Quat.IDENTITY), it) } },
        whole = made { body(); box?.invoke(this); action?.invoke(this); lid?.invoke(this) }!!,
    )
}

/** Where the feed cover turns. */
private val LID = lidEnds(SOCKETS.getValue(Weapon.LMG).feed!!, 0.0).first

private val STEEL = Finish(Surface.METAL, 0x4b4e50)
private val BRIGHT = Finish(Surface.METAL, 0x6b6e70)
private val POLYMER = Finish(Surface.RUBBER, 0x26282a)
private val PAD = Finish(Surface.RUBBER, 0x1b1c1c)
private val DRAB = Finish(Surface.RUBBER, 0x3b3f33)
private val WOOD = Finish(Surface.WOOD, 0x452c1c)
private val PALE = Finish(Surface.WOOD, 0x4e3724)
private val DARK = Finish(Surface.RUBBER, 0x0a0a0b)
private val BRASS = Finish(Surface.METAL, 0xa8843f)
private val COPPER = Finish(Surface.METAL, 0x9a5a34)
private val HULL = Finish(Surface.RUBBER, 0x8a2018)
private val CLOTH = Finish(Surface.CANVAS, 0x4a4a38)
private val LENS = Finish(Surface.GLASS, 0x1a2430)

private fun up(height: Int) = Vec3(0.0, height / 1000.0, 0.0)
private fun at(ahead: Int, up: Int, right: Int) = Vec3(right / 1000.0, up / 1000.0, -ahead / 1000.0)
private infix fun Int.r(radius: Double) = toDouble() to radius
private infix fun Int.r(radius: Int) = toDouble() to radius.toDouble()

/** A plain tube along the bore's direction. */
private fun Smith.pipe(finish: Finish, height: Int, from: Int, to: Int, radius: Double, sides: Int = 10) = turned(finish, up(height), from r radius, to r radius, sides = sides)

/** The hand's grip under the receiver, leaning back by [rake] degrees, with a trigger in its guard ahead of it. */
private fun Smith.trigger(finish: Finish, rake: Double, top: Int, guardTo: Int = 98) {
    on(Frame(Vec3.ZERO, turnX(-rake))) {
        plate(finish, mm(22, top - 6, 21, 20, 17, -8, 18, -58, -26, -62, -28, -30, -24, 2, -27, 24, -24, top - 6), 15.0, 6.0) { if (it.y > 0.03) 1.0 else 0.92 }
        fine { for (i in 0..3) mark(DARK, mm(-12, -14 - i * 10, 8, -14 - i * 10, 8, -16 - i * 10, -12, -16 - i * 10), 13.8) }
    }
    fine {
        strip(STEEL, mm(24, 12, 40, 6, 72, 6, guardTo - 6, 14, guardTo, top), 12.0, 2.5)
        plate(STEEL, mm(56, top, 62, top - 14, 60, 18, 66, 14, 69, 18, 68, top - 12, 70, top), 3.0, 0.8)
    }
}

/** A row of short upright marks, for slots, ribs and teeth. */
private fun Smith.row(count: Int, from: Int, step: Int, bottom: Int, top: Int, wide: Int, half: Double, finish: Finish = DARK) {
    for (i in 0 until count) (from + i * step).let { mark(finish, mm(it, bottom, it + wide, bottom, it + wide, top, it, top), half) }
}

private val RECIPES: Map<Weapon, Recipe> = mapOf(
    Weapon.KHUKRI to Recipe {
        // The back of the blade runs straight and then drops at the elbow. The belly is deepest beyond it.
        plate(BRIGHT, mm(62, -15, 66, 14, 120, 21, 175, 20, 215, 11, 262, -8, 310, -30, 285, -42, 245, -50, 205, -46, 170, -31, 130, -17, 95, -12), 3.5, 3.0)
        fine { mark(DARK, mm(74, -9, 80, -9, 80, -4, 74, -4), 3.5) }
        plate(BRASS, mm(56, -17, 63, -18, 63, 17, 56, 16), 9.0)
        plate(WOOD, mm(57, -14, 57, 14, 20, 12, 0, 16, -20, 13, -60, 14, -82, 21, -88, 0, -80, -22, -60, -16, -25, -13, 0, -17, 20, -13), 12.0, 6.0)
        fine { for (a in listOf(-18, 2, 22)) plate(BRASS, mm(a, -15, a + 3, -15, a + 3, 15, a, 15), 12.4, 1.0) }
    },
    Weapon.PISTOL to Recipe(
        well = at(-10, -60, 0), travel = 38,
        box = {
            on(Frame(at(-13, -60, 0), turnX(-12.0))) {
                plate(STEEL, mm(-14, -2, 14, -2, 14, 92, -14, 98), 9.0)
                plate(PAD, mm(-24, -9, 23, -9, 24, 0, -24, 0), 14.0, 2.0)
            }
        },
        action = {
            plate(STEEL, mm(-42, 56, 142, 56, 146, 62, 145, 80, -40, 80, -44, 70), 13.0, 3.0)
            fine {
                row(6, -36, 5, 58, 77, 2, 12.8)
                mark(DARK, mm(24, 68, 56, 68, 56, 78, 24, 78), 12.9, listOf(1.0))
            }
            plate(STEEL, mm(-40, 79, -31, 79, -33, 86, -39, 86), 9.0, 1.0)
            plate(STEEL, mm(134, 79, 143, 79, 141, 86, 137, 85), 1.8, 0.5)
        },
    ) {
        turned(STEEL, up(69), 100 r 6, 148 r 6, 148 r 4.5, 120 r 4.5)
        plate(STEEL, mm(-46, 58, 138, 58, 138, 42, 80, 40, 20, 36, -34, 40, -40, 50), 12.0, 2.0)
        on(Frame(Vec3.ZERO, turnX(-12.0))) { plate(POLYMER, mm(26, 46, 24, 10, 25, -56, -24, -60, -25, -30, -20, 0, -23, 24, -34, 44), 15.5, 6.0) }
        fine { on(Frame(Vec3.ZERO, turnX(-12.0))) { row(6, -16, 6, -44, 16, 2, 15.0) } }
        strip(STEEL, mm(26, 8, 40, 4, 62, 6, 74, 18, 76, 40), 11.0, 3.0)
        plate(STEEL, mm(44, 40, 46, 22, 42, 12, 48, 12, 54, 26, 54, 40), 3.5, 0.8)
        fine { plate(STEEL, mm(-47, 62, -41, 62, -41, 77, -49, 75), 3.0, 0.8) }
    },
    Weapon.SMG to Recipe(
        well = at(120, 85, -35), travel = 80,
        box = {
            on(Frame(at(120, 85, -30), turnZ(-90.0))) {
                plate(STEEL, curved(Vec3.ZERO, 34, 185, 22.0), 11.0, 2.0)
                plate(STEEL, curved(mm(38, -181)[0], 40, 5, 0.0, 22.0), 13.0, 1.0)
            }
        },
        action = {
            fine { rod(BRIGHT, at(10, 90, 12), at(10, 91, 44), 5.0, 8) }
        },
    ) {
        turned(STEEL, up(85), -72 r 15, -66 r 20, 128 r 20)
        turned(STEEL, up(85), 126 r 18, 318 r 18, 318 r 8, 329 r 8, 329 r 5, 300 r 5)
        fine {
            for (k in 0..6) for (tall in listOf(-8, 0, 8)) {
                val a = 146 + k * 25 + if (tall == 0) 12 else 0
                val half = if (tall == 0) 17.8 else 15.9
                mark(DARK, mm(a - 5, 85 + tall, a - 3, 82 + tall, a + 3, 82 + tall, a + 5, 85 + tall, a + 3, 88 + tall, a - 3, 88 + tall), half)
            }
            mark(DARK, mm(-20, 87, 100, 87, 100, 93, -20, 93), 18.6, listOf(1.0))
        }
        // The magazine goes in from the left.
        on(Frame(at(120, 85, -14), turnZ(-90.0))) { plate(STEEL, mm(-23, 0, 23, 0, 23, -26, -23, -26), 15.0, 2.0) }
        plate(STEEL, mm(-38, 40, 88, 40, 96, 72, -46, 72), 14.0, 2.0)
        trigger(POLYMER, 10.0, 46, 92)
        for (x in listOf(-1, 1)) {
            rod(STEEL, at(-60, 78, 15 * x), at(-344, 46, 13 * x), 4.5, 6)
            rod(STEEL, at(-140, 69, 15 * x), at(-344, -48, 13 * x), 4.5, 6)
        }
        plate(STEEL, mm(-341, 56, -350, 56, -352, -58, -343, -58), 19.0, 2.0)
        plate(STEEL, mm(-60, 100, -42, 100, -46, 134, -54, 134), 7.0, 1.0)
        plate(STEEL, mm(288, 98, 312, 98, 304, 134, 296, 134), 5.0, 1.0)
    },
    Weapon.SHOTGUN to Recipe(
        travel = 60,
        loose = {
            turned(BRASS, at(-35, 0, 0), 0 r 11, 3 r 11, 3 r 10.2, 16 r 10.2)
            turned(HULL, at(-19, 0, 0), 0 r 10, 51 r 10, 54 r 8.5, 52 r 7)
        },
        action = {
            plate(WOOD, mm(236, 14, 246, 6, 396, 6, 404, 14, 404, 46, 396, 52, 246, 52, 236, 46), 23.0, 9.0)
            fine { row(9, 254, 15, 12, 46, 4, 22.8) }
        },
    ) {
        turned(STEEL, up(60), 210 r 11, 678 r 11, 678 r 9, 600 r 9)
        pipe(STEEL, 32, 210, 628, 13.0, 12)
        turned(STEEL, up(32), 626 r 15, 644 r 15, 650 r 9)
        fine { plate(STEEL, mm(560, 20, 572, 20, 572, 72, 560, 72), 6.0) }
        plate(STEEL, mm(22, 12, 60, 6, 170, 10, 226, 14, 226, 70, 210, 76, 34, 76, 18, 60), 19.0, 5.0)
        fine {
            mark(DARK, mm(128, 46, 186, 46, 186, 66, 128, 66), 19.0, listOf(1.0))
            for (a in listOf(56, 84)) mark(BRIGHT, mm(a, 16, a + 6, 16, a + 6, 22, a, 22), 19.0)
        }
        plate(
            WOOD, mm(40, 64, 20, 50, 0, 32, -40, 22, -90, 22, -318, 16, -322, -104, -300, -106, -130, -50, -60, -30, -10, -22, 20, -8, 40, 8), 21.0, 9.0,
        ) { if (it.z < 0.06) 0.85 else 1.0 }
        plate(PAD, mm(-316, 17, -332, 14, -335, -104, -320, -107), 21.0, 4.0)
        fine {
            strip(STEEL, mm(26, 6, 36, -20, 62, -26, 84, -20, 92, 10), 12.0, 3.0)
            plate(STEEL, mm(54, 10, 52, -14, 58, -14, 64, 10), 3.5, 0.8)
        }
        turned(BRASS, at(658, 70, 0), 0.0 to 2.5, 15.0 to 2.5, axis = Vec3.UP, sides = 6)
        plate(STEEL, mm(24, 74, 38, 74, 34, 87, 28, 87), 6.0, 1.0)
    },
    Weapon.INSAS to Recipe(
        well = at(120, 45, 0), travel = 80,
        box = { plate(POLYMER, curved(at(120, 66, 0), 60, 132, 14.0), 12.5, 3.0); fine { row(3, 104, 13, -30, 36, 4, 12.3) } },
        action = { fine { rod(STEEL, at(210, 101, -14), at(210, 100, -44), 5.0, 8) } },
    ) {
        plate(STEEL, mm(-46, 56, -46, 106, -30, 117, 172, 117, 180, 108, 180, 58, 158, 44, 82, 44, 76, 56), 17.0, 5.0)
        fine {
            mark(DARK, mm(70, 88, 130, 88, 130, 104, 70, 104), 16.9, listOf(1.0))
            mark(DARK, mm(-20, 82, 178, 82, 178, 84, -20, 84), 16.9)
        }
        trigger(POLYMER, 18.0, 58)
        plate(POLYMER, mm(-42, 109, -270, 84, -272, -38, -250, -42, -70, 50, -42, 58), 18.0, 7.0)
        fine { mark(DARK, mm(-210, 56, -120, 66, -120, 60, -210, 30), 17.9) }
        plate(PAD, mm(-268, 85, -285, 82, -288, -40, -270, -42), 18.5, 4.0)
        plate(POLYMER, mm(178, 50, 186, 44, 448, 50, 456, 58, 456, 98, 446, 104, 178, 106), 22.0, 8.0)
        fine { row(8, 212, 28, 62, 92, 12, 21.9) }
        pipe(STEEL, 112, 176, 520, 8.0, 8)
        turned(STEEL, up(90), 440 r 9, 606 r 9, 606 r 11, 669 r 11, 669 r 6, 620 r 6)
        fine { row(3, 616, 15, 86, 96, 8, 10.9) }
        // The tall front sight is his mark.
        plate(STEEL, mm(505, 80, 540, 80, 592, 84, 588, 152, 574, 152, 566, 112, 520, 122, 505, 120), 8.0, 1.5)
        plate(STEEL, mm(-40, 114, -16, 114, -22, 153, -34, 153), 9.0, 1.5)
        strip(POLYMER, mm(196, 116, 204, 138, 292, 138, 300, 104), 14.0, 9.0)
    },
    Weapon.AK to Recipe(
        well = at(120, 45, 0), travel = 90,
        box = {
            plate(STEEL, curved(at(118, 62, 0), 58, 232, 48.0, 2.0), 13.0, 3.0)
            fine { for (shift in listOf(-0.012, 0.004)) mark(DARK, curved(at(118, 40, 0) + Vec3(0.0, 0.0, shift), 3, 190, 46.0, 4.0), 12.9) }
        },
        action = { fine { rod(BRIGHT, at(90, 95, 13), at(90, 95, 42), 5.0, 8) } },
    ) {
        plate(STEEL, mm(-48, 52, -48, 100, -40, 114, 160, 116, 178, 106, 178, 48, 74, 46), 16.5, 6.0)
        fine {
            mark(DARK, mm(60, 90, 150, 90, 150, 99, 60, 99), 16.5, listOf(1.0))
            mark(BRIGHT, mm(-20, 84, 40, 84, 100, 80, 100, 84, 40, 90, -20, 90), 16.8, listOf(1.0))
            for (a in listOf(-30, 20, 160)) mark(BRIGHT, mm(a, 58, a + 6, 58, a + 6, 64, a, 64), 16.5)
        }
        trigger(WOOD, 20.0, 54)
        plate(WOOD, mm(-44, 100, -120, 90, -262, 76, -268, -46, -250, -52, -120, 24, -44, 56), 18.0, 7.0)
        plate(STEEL, mm(-260, 78, -273, 74, -277, -46, -266, -52), 18.5, 2.0)
        plate(STEEL, mm(176, 56, 216, 56, 216, 126, 206, 142, 196, 146, 180, 126), 13.0, 2.0)
        plate(WOOD, mm(214, 56, 226, 46, 330, 50, 344, 58, 344, 88, 214, 90), 22.0, 8.0)
        turned(WOOD, up(113), 214 r 13, 226 r 15, 334 r 14, 342 r 11)
        fine { row(2, 250, 40, 80, 88, 24, 22.0) }
        fine { pipe(STEEL, 113, 340, 432, 8.5, 8) }
        turned(STEEL, up(90), 214 r 8, 572 r 8, 572 r 11, 609 r 11, 609 r 6, 580 r 6)
        plate(STEEL, mm(418, 78, 446, 78, 440, 124, 424, 124), 11.0, 2.0)
        fine { rod(STEEL, mm(340, 74)[0], mm(560, 74)[0], 2.5, 6) }
        plate(STEEL, mm(532, 72, 562, 72, 562, 104, 556, 147, 546, 147, 538, 104), 7.0, 1.5)
    },
    Weapon.CARBINE to Recipe(
        well = at(100, 30, 0), travel = 60,
        box = { plate(STEEL, curved(at(101, 62, 0), 60, 176, 22.0, 2.0), 11.5, 2.5); fine { row(2, 98, 14, -40, 20, 3, 11.4) } },
        action = { plate(STEEL, mm(-74, 100, -50, 100, -50, 111, -72, 111), 19.0, 2.0) },
    ) {
        plate(STEEL, mm(-58, 66, -58, 106, -50, 113, 172, 113, 172, 66), 16.0, 4.0)
        plate(STEEL, mm(-52, 50, -52, 68, 172, 68, 172, 58, 134, 52, 132, 24, 68, 22, 66, 46), 14.0, 2.0)
        fine {
            mark(DARK, mm(64, 78, 118, 78, 118, 96, 64, 96), 15.9, listOf(1.0))
            for (a in listOf(-36, 60, 148)) mark(BRIGHT, mm(a, 58, a + 6, 58, a + 6, 64, a, 64), 14.0)
        }
        // A flat toothed rail along the whole top.
        plate(STEEL, mm(-50, 112, 356, 112, 356, 120, -50, 120), 9.0, 1.0)
        fine { row(20, -44, 20, 114, 119, 8, 9.0) }
        trigger(POLYMER, 20.0, 50)
        pipe(STEEL, 88, -262, -56, 14.0, 10)
        plate(POLYMER, mm(-150, 106, -262, 106, -268, -36, -250, -40, -168, 60, -150, 68), 17.0, 6.0)
        plate(PAD, mm(-260, 107, -273, 104, -277, -36, -264, -40), 17.5, 4.0)
        plate(POLYMER, mm(172, 52, 180, 44, 348, 44, 356, 52, 356, 104, 348, 112, 172, 112), 25.0, 9.0)
        fine { row(7, 192, 23, 60, 74, 12, 24.8); row(7, 192, 23, 84, 98, 12, 24.8) }
        turned(STEEL, up(85), 350 r 9, 478 r 9, 478 r 12, 529 r 12, 529 r 6, 490 r 6)
        fine { row(3, 488, 13, 81, 91, 7, 11.9) }
        plate(STEEL, mm(350, 118, 372, 118, 366, 152, 356, 152), 6.0, 1.0)
        plate(STEEL, mm(-34, 118, -8, 118, -14, 153, -26, 153), 9.0, 1.0)
    },
    Weapon.LMG to Recipe(
        travel = 110,
        loose = {
            // The end of a fresh belt lies across his palm and hangs down from it.
            for (k in 0..17) {
                val down = (k * 12 - 80).coerceAtLeast(0) / 141.0
                val round = if (down > 0) mix(at(0, 0, -60), at(0, -140, -80), down) else at(0, 0, 20 - k * 12)
                turned(BRASS, round + Vec3(0.0, 0.0, 0.035), 0 r 5.6, 48 r 5.6, 52 r 3.8, 70 r 0.8, sides = 6)
                fine { turned(STEEL, round + Vec3(0.0, 0.0, 0.020), 0 r 6.4, 12 r 6.4, sides = 6) }
            }
        },
        lid = {
            plate(STEEL, mm(60, 126, 70, 150, 226, 152, 252, 156, 256, 146, 238, 126), 27.0, 4.0)
            fine { row(5, 84, 26, 132, 146, 8, 26.9) }
        },
        action = { fine { rod(STEEL, at(100, 80, 20), at(100, 80, 58), 6.0, 8) } },
    ) {
        plate(STEEL, mm(-68, 40, -70, 118, -60, 128, 238, 128, 238, 40), 23.0, 3.0)
        // The tray that the cover hides, and the hinge ahead of it.
        plate(STEEL, mm(236, 122, 266, 122, 256, 158, 244, 158), 17.0, 2.0)
        fine { plate(DARK, mm(84, 126, 226, 126, 226, 131, 84, 131), 20.0, 1.0) }
        fine {
            for (a in listOf(-50, 20, 90, 210)) mark(BRIGHT, mm(a, 50, a + 7, 50, a + 7, 57, a, 57), 23.0)
            mark(DARK, mm(110, 100, 200, 100, 200, 120, 110, 120), 23.0, listOf(1.0))
        }
        trigger(POLYMER, 15.0, 42)
        plate(WOOD, mm(-64, 124, -150, 104, -310, 100, -314, -24, -296, -30, -130, 22, -64, 42), 20.0, 8.0)
        fine { plate(PAD, mm(-308, 101, -324, 98, -328, -24, -312, -30), 21.0, 4.0) }
        // A hundred rounds in a soft box, which feeds up over its edge into the left side.
        plate(CLOTH, mm(96, -88, 244, -88, 248, 24, 92, 24), 44.0, 8.0, x = -46.0)
        plate(CLOTH, mm(92, 20, 250, 20, 250, 42, 92, 42), 46.0, 4.0, x = -46.0)
        fine {
            for (k in 0..8) {
                // The belt climbs in a bow, round beside round.
                val t = k / 8.0
                turned(BRASS, mix(at(128, 34, -58), at(128, 122, -26), t) + Vec3(-0.018 * 4 * t * (1 - t), 0.0, 0.0), 0 r 5.5, 48 r 5.5, 70 r 1, sides = 5)
            }
        }
        plate(POLYMER, mm(236, 44, 244, 32, 404, 38, 412, 46, 412, 74, 236, 78), 25.0, 8.0)
        fine { row(6, 258, 24, 46, 68, 10, 24.9) }
        fine { pipe(STEEL, 62, 236, 650, 10.0, 8) }
        turned(STEEL, up(90), 236 r 16, 420 r 15, 420 r 12, 850 r 11, 858 r 11, 919 r 16, 919 r 9, 860 r 9)
        fine { for (k in 0..3) turned(STEEL, up(90), (272 + k * 34) r 19, (280 + k * 34) r 19, sides = 6) }
        plate(STEEL, mm(630, 50, 664, 50, 664, 104, 630, 104), 14.0, 3.0)
        // The handle by which the hot barrel is changed leans over to the right.
        on(Frame(at(430, 100, 6), turnZ(-28.0))) { strip(POLYMER, mm(0, 0, 8, 42, 96, 46, 102, 36, 20, 30, 14, 0), 14.0, 9.0) }
        for (x in listOf(-1, 1)) {
            rod(STEEL, at(652, 58, 14 * x), at(436, 14, 24 * x), 6.0, 6)
            fine { turned(STEEL, at(436, 14, 24 * x), 0.0 to 9.0, 8.0 to 9.0, axis = Vec3(0.0, -0.2, 1.0).unit(), sides = 6) }
        }
        plate(STEEL, mm(826, 98, 854, 98, 846, 172, 834, 172), 7.0, 1.5)
        plate(STEEL, mm(34, 126, 58, 126, 58, 150, 66, 150, 64, 174, 54, 174, 48, 150), 11.0, 1.5)
    },
    Weapon.DMR to Recipe(
        well = at(120, 45, 0), travel = 90,
        box = { plate(STEEL, curved(at(120, 62, 0), 72, 104, 8.0), 13.0, 3.0); fine { row(3, 100, 15, -24, 34, 4, 12.9) } },
        action = { fine { rod(BRIGHT, at(90, 95, 13), at(90, 95, 42), 5.0, 8) } },
    ) {
        plate(STEEL, mm(-46, 54, -46, 104, -36, 116, 164, 118, 182, 106, 182, 50, 76, 48), 17.0, 6.0)
        fine {
            mark(DARK, mm(60, 90, 160, 90, 160, 100, 60, 100), 17.0, listOf(1.0))
            for (a in listOf(-30, 30, 165)) mark(BRIGHT, mm(a, 60, a + 6, 60, a + 6, 66, a, 66), 17.0)
        }
        trigger(PALE, 22.0, 56)
        // A stock cut out like a frame, with daylight through it.
        plate(PALE, mm(-40, 106, -330, 106, -330, 78, -150, 78, -44, 62), 15.0, 6.0)
        plate(PALE, mm(-298, 82, -332, 82, -334, -30, -302, -26), 15.0, 6.0)
        plate(PALE, mm(-302, 8, -302, -26, -80, 36, -40, 58, -44, 70, -110, 56), 13.0, 5.0)
        fine { plate(PAD, mm(-328, 108, -343, 104, -346, -30, -330, -34), 16.0, 4.0) }
        fine { plate(PALE, mm(-150, 104, -160, 116, -260, 116, -270, 104), 13.0, 5.0) }
        plate(PALE, mm(180, 58, 192, 48, 382, 56, 396, 64, 396, 96, 180, 98), 20.0, 8.0)
        fine { row(6, 214, 28, 70, 80, 16, 20.0) }
        pipe(STEEL, 113, 180, 470, 8.0, 8)
        turned(STEEL, up(90), 180 r 9, 480 r 8, 790 r 7.5, 790 r 10, 859 r 10, 859 r 5, 800 r 5)
        plate(STEEL, mm(458, 80, 484, 80, 480, 124, 462, 124), 10.0, 2.0)
        plate(STEEL, mm(738, 80, 764, 80, 758, 134, 746, 134), 6.0, 1.5)
        scope(up(170), -52, 276, tube = 14.0, eye = 20.0, objective = 19.0, turret = 120)
        plate(STEEL, mm(50, 114, 170, 114, 150, 158, 70, 158), 7.0, 2.0)
    },
    Weapon.SNIPER to Recipe(
        travel = 100,
        loose = {
            turned(BRASS, at(-45, 0, 0), 0 r 7.4, 2 r 7.4, 3 r 6.4, 5 r 7.4, 60 r 6.9, 67 r 4.7, 73 r 4.7)
            turned(COPPER, at(28, 0, 0), 0 r 4.3, 6 r 4.2, 13 r 2.6, 18 r 0.6)
        },
        action = {
            fine {
                rod(BRIGHT, at(34, 80, 12), at(30, 65, 54), 5.0, 8)
                turned(BRIGHT, at(30, 65, 50), 0.0 to 7.0, 6.0 to 10.0, 14.0 to 10.0, 20.0 to 6.0, axis = Vec3(1.0, -0.3, 0.0).unit(), sides = 8)
            }
        },
    ) {
        // One deep stock from the shoulder to far under the barrel.
        plate(DRAB, mm(-40, 62, 200, 66, 470, 68, 482, 60, 478, 42, 440, 30, 196, 22, 186, 10, 78, 10, 40, 30, -40, 34), 22.0, 6.0)
        plate(DRAB, mm(-36, 64, -100, 70, -326, 74, -328, -42, -300, -48, -210, -36, -130, 4, -36, 32), 19.0, 7.0)
        plate(DRAB, mm(-120, 70, -126, 100, -262, 102, -270, 72), 15.0, 6.0)
        fine { plate(PAD, mm(-324, 76, -343, 72, -346, -42, -326, -50), 20.0, 4.0) }
        trigger(DRAB, 22.0, 36)
        plate(STEEL, mm(92, 14, 184, 14, 182, -28, 94, -34), 16.0, 3.0)
        turned(STEEL, up(80), -52 r 13, -40 r 18, 206 r 18, 210 r 16)
        fine { mark(DARK, mm(80, 82, 180, 82, 180, 94, 80, 94), 17.6, listOf(1.0)) }
        turned(STEEL, up(80), 206 r 15, 300 r 14, 786 r 12, 786 r 18, 859 r 18, 859 r 7, 800 r 7)
        fine { row(3, 798, 20, 70, 90, 9, 17.9); mark(DARK, mm(230, 44, 440, 48, 440, 52, 230, 50), 21.9) }
        scope(up(150), -42, 322, tube = 17.0, eye = 22.0, objective = 30.0, turret = 130)
        fine { plate(STEEL, mm(-10, 94, 190, 94, 190, 102, -10, 102), 10.0, 1.0) }
        for (a in listOf(40, 160)) plate(STEEL, mm(a, 100, a + 26, 100, a + 26, 140, a, 140), 12.0, 2.0)
        fine { plate(STEEL, mm(440, 20, 474, 20, 474, 36, 440, 36), 18.0, 3.0) }
        for (x in listOf(-1, 1)) {
            rod(STEEL, at(456, 26, 20 * x), at(690, 12, 26 * x), 6.0, 6)
            fine { turned(PAD, at(684, 12, 26 * x), 0.0 to 9.0, 14.0 to 9.0, sides = 6) }
        }
    },
    Weapon.UBGL to Recipe(
        travel = 70,
        loose = {
            turned(STEEL, at(-50, 0, 0), 0 r 21.5, 3 r 21.5, 4 r 20, 46 r 20, sides = 16)
            turned(BRASS, at(-4, 0, 0), 0 r 19.3, 20 r 19.3, 34 r 16, 45 r 10, 50 r 4, sides = 16)
        },
        action = {
            turned(STEEL, up(50), 78 r 25, 279 r 25, 279 r 20.5, 100 r 20.5, sides = 16)
            fine { for (k in 0..7) turned(POLYMER, up(50), (118 + k * 13) r 28, (126 + k * 13) r 28, sides = 12) }
        },
    ) {
        plate(STEEL, mm(-44, 24, -44, 70, -30, 80, 82, 80, 82, 22, 30, 22), 20.0, 5.0)
        plate(STEEL, mm(-30, 78, 210, 78, 210, 88, -30, 88), 8.0, 1.5)
        trigger(POLYMER, 15.0, 30, 84)
        // The ladder sight stands out to the left, clear of the rifle's barrel.
        plate(STEEL, mm(4, 76, 30, 76, 26, 126, 14, 126), 3.0, 1.0, x = -50.0)
        rod(STEEL, at(18, 80, -50), at(18, 80, -6), 4.0)
        plate(STEEL, mm(154, 76, 168, 76, 164, 124, 158, 124), 3.0, 1.0, x = -50.0)
        rod(STEEL, at(160, 80, -50), at(160, 80, -6), 4.0)
    },
    Weapon.ROCKET to Recipe {
        turned(DRAB, up(120), -500 r 50, 405 r 50, 405 r 56, 419 r 56, 419 r 43, -300 r 43, sides = 20)
        // The flared throat behind.
        turned(STEEL, up(120), -622 r 62, -622 r 72, -596 r 72, -520 r 52, -478 r 54, sides = 20)
        fine {
            for (a in listOf(-300, -60, 250)) turned(PAD, up(120), a r 53, (a + 22) r 53, sides = 20)
            turned(DARK, up(120), -624 r 60, -622 r 60, sides = 20)
        }
        trigger(POLYMER, 5.0, 76)
        plate(STEEL, mm(-40, 64, 190, 64, 190, 78, -40, 78), 14.0, 2.0)
        plate(POLYMER, mm(158, 66, 156, -46, 122, -48, 124, 66), 15.0, 6.0)
        plate(PAD, mm(-330, 54, -180, 54, -170, 76, -340, 76), 34.0, 6.0)
        plate(POLYMER, mm(-24, 160, 122, 162, 122, 198, -24, 198), 17.0, 4.0, x = -110.0)
        turned(LENS, at(118, 180, -110), 0.0 to 13.0, 5.0 to 13.0)
        turned(PAD, at(-20, 180, -110), 0.0 to 15.0, 14.0 to 13.0, axis = -Vec3.FORWARD)
        rod(STEEL, at(50, 166, -100), at(50, 146, -40), 9.0, 8)
        fine { rod(STEEL, at(30, 100, 40), at(30, 100, 68), 6.0, 8) }
        fine { strip(PAD, mm(-180, 180, -120, 204, 0, 204, 60, 176), 22.0, 6.0) }
    },
)

/** A sight with glass at both ends, a swelling at each end and two turrets. */
private fun Smith.scope(axis: Vec3, from: Int, to: Int, tube: Double, eye: Double, objective: Double, turret: Int) {
    turned(STEEL, axis, from r eye, (from + 52) r eye, (from + 66) r tube, (to - 100) r tube, (to - 74) r objective, to r objective, to r objective - 3, (to - 12) r objective - 3)
    fine {
        turned(LENS, axis, (to - 14) r objective - 3, (to - 9) r objective - 3)
        turned(LENS, axis, (from - 1) r eye - 4, from r eye - 4)
        for (out in listOf(Vec3.UP, Vec3.RIGHT)) turned(STEEL, axis + at(turret, 0, 0), 0.0 to 9.0, tube + 13 to 9.0, axis = out, sides = 8)
    }
}

/** Every weapon of the game as a mesh. */
val GUNS: Map<Weapon, GunModel> by lazy { RECIPES.mapValues { it.value.build(near = true) } }

/** The same with a fifth of the triangles, for men beyond [FAR] metres. */
val FAR_GUNS: Map<Weapon, GunModel> by lazy { RECIPES.mapValues { it.value.build(near = false) } }

/** From here on a man is less than 60 pixels tall in the film, and a pixel is wider than anything the far mesh leaves out. */
const val FAR = 15.0
