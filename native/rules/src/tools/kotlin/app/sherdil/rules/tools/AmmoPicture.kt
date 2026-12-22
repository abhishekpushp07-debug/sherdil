package app.sherdil.rules.tools

import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Soldier
import app.sherdil.rules.scenarios.range
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.io.File

/** The red of a warning. Nothing else in a picture uses it. */
val WARNING = Color(0xff5a4f)

/** Writes the gun in his hand, its rounds and what is in reserve across the lower left, with a warning when the gun is low. */
fun Picture.ammo(soldier: Soldier) = apply {
    val gun = soldier.gun ?: return this
    val pen = image.createGraphics()
    pen.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    val top = image.height - 270
    pen.color = Color(0x1f2937)
    pen.fillRoundRect(30, top, 420, 190, 24, 24)
    fun line(text: String, size: Int, ink: Color, below: Int) {
        pen.font = Font(Font.SANS_SERIF, Font.BOLD, size)
        pen.color = ink
        pen.drawString(text, 56, top + below)
    }
    line(gun.weapon.id.uppercase(), 34, Color.WHITE, 46)
    line("${gun.rounds} / ${reserveFor(soldier, gun)}", 60, Color.WHITE, 112)
    if (gun.low) line("Goli kam", 44, WARNING, 168)
    pen.dispose()
}

private fun reserveFor(soldier: Soldier, gun: Gun) = gun.weapon.calibre?.let { soldier.ammo[it] } ?: 0

/** The range with this many rounds in the rifle, one tick into the run. */
fun ammoPicture(rounds: Int): Picture {
    val world = range().world(seed = 7)
    world.soldier.gun!!.rounds = rounds
    Rules.BASE.step(world, Input(holdFire = true))
    return Picture(world, Shape.Box(10.0, 90.0, 40.0, 28.0)).people().ammo(world.soldier)
}

/** Draws the rifle below the line and just above it. */
fun main() {
    for (rounds in listOf(4, 6)) println(ammoPicture(rounds).write(File("build/ammo-$rounds.png")))
}
